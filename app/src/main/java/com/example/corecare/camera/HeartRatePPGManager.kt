package com.example.corecare.camera

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.*
import kotlin.math.*

/**
 * Enhanced PPG (Photoplethysmography) Heart Rate Manager
 *
 * Implements a robust, research-backed mobile PPG pipeline:
 *
 * 1. **Signal Acquisition**: Uses the RED channel (not green) when flash is on,
 *    since finger + flash produces a signal dominated by red light transmitted
 *    through tissue. Green channel is better for reflectance-mode (e.g., wrist).
 *
 * 2. **Pre-processing**:
 *    - Sliding window buffer (circular) for memory efficiency
 *    - Linear detrending to remove baseline wander
 *    - Hamming-windowed FIR bandpass filter (0.67–3.33 Hz = 40–200 BPM)
 *    - Savitzky-Golay smoothing for noise reduction
 *
 * 3. **Heart Rate Estimation** (three independent methods):
 *    - **Adaptive Peak Detection** with prominence filtering and IQR-based outlier removal
 *    - **Autocorrelation** with parabolic interpolation for sub-sample accuracy
 *    - **FFT Power Spectral Density** with zero-padding for frequency resolution
 *
 * 4. **Consensus**: Median-based fusion of valid estimates. If two or more methods
 *    agree within ±8 BPM, their weighted average is used. Otherwise, the FFT result
 *    (most noise-resilient) is preferred.
 *
 * 5. **Real-time feedback**: Live BPM estimates every 5 seconds during measurement,
 *    signal quality (AC/DC ratio + SNR), and finger detection with multi-frame hysteresis.
 *
 * References:
 *  - Poh, M. et al. "Advancements in Non-contact, PPG-Based Physiological Measurements"
 *  - Scully et al. "Physiological Parameter Monitoring from Optical Recordings with a Mobile Phone"
 *  - de Haan & Jeanne, "Robust Pulse Rate from Chrominance-Based rPPG"
 */
class HeartRatePPGManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner
) {
    private var camera: Camera? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val mainScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // ── Measurement state ───────────────────────────────────────────────
    private var isMeasuring = false
    private val redChannelValues = mutableListOf<Double>()
    private val greenChannelValues = mutableListOf<Double>()
    private val sampleTimestamps = mutableListOf<Long>()
    private var measurementStartTime = 0L
    private val measurementDurationMs = 25_000L  // 25 seconds for more data
    private var totalActiveTimeMs = 0L
    private var lastFrameTime = 0L
    private val minSamplesForResult = 200
    private val settlingTimeSamples = 30  // Skip first 30 frames (auto-exposure settling)

    // ── Callbacks ────────────────────────────────────────────────────────
    private var onBPMResult: ((Int) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null
    private var onFingerDetected: ((Boolean) -> Unit)? = null
    private var onProgress: ((Float) -> Unit)? = null
    private var onLiveBPM: ((Int) -> Unit)? = null
    private var onStatusUpdate: ((String) -> Unit)? = null

    // ── Finger detection ─────────────────────────────────────────────────
    private var fingerDetected = false
    private var consecutiveFingerFrames = 0
    private var consecutiveNoFingerFrames = 0
    private val requiredFingerFrames = 5     // Need 5 consecutive frames
    private val requiredNoFingerFrames = 15  // Need 15 consecutive no-finger before declaring removed
    private val fingerBrightnessMin = 60f
    private val fingerBrightnessMax = 255f
    private val fingerRedDominanceMin = 0.75f  // Red must significantly dominate (finger + flash)
    private val fingerGreenMax = 100f         // Green should be low (absorbed by tissue)
    private val fingerBlueMax = 80f           // Blue should be very low

    // ── Live BPM ─────────────────────────────────────────────────────────
    private var lastLiveBPMTime = 0L
    private val liveBPMIntervalMs = 4_000L

    companion object {
        private const val TAG = "HeartRatePPG"
        private const val MIN_SIGNAL_QUALITY = 0.005  // Minimum AC/DC ratio
        private const val MIN_SKEWNESS = 0.15        // Minimum skewness for valid signal
        private const val MIN_SNR_DB = 3.0           // Minimum signal-to-noise ratio
    }

    /**
     * Set callback for live BPM updates during measurement
     */
    fun setLiveBPMCallback(callback: (Int) -> Unit) {
        this.onLiveBPM = callback
    }

    /**
     * Set callback for status updates (e.g., "Keep still", "Press lightly")
     */
    fun setStatusUpdateCallback(callback: (String) -> Unit) {
        this.onStatusUpdate = callback
    }

    /**
     * Start heart rate measurement
     */
    fun startMeasurement(
        previewView: PreviewView,
        onResult: (Int) -> Unit,
        onError: (String) -> Unit
    ) {
        this.onBPMResult = onResult
        this.onError = onError

        if (isMeasuring) {
            Log.w(TAG, "Measurement already in progress")
            return
        }

        isMeasuring = true
        redChannelValues.clear()
        greenChannelValues.clear()
        sampleTimestamps.clear()
        fingerDetected = false
        consecutiveFingerFrames = 0
        consecutiveNoFingerFrames = 0
        measurementStartTime = System.currentTimeMillis()
        totalActiveTimeMs = 0L
        lastFrameTime = 0L
        lastLiveBPMTime = 0L

        startCamera(previewView)
    }

    /**
     * Stop ongoing measurement and cleanup
     */
    fun stopMeasurement() {
        isMeasuring = false
        try { scope.cancel() } catch (_: Exception) {}
        try { mainScope.cancel() } catch (_: Exception) {}
        turnOffFlashlight()
        cameraProvider?.unbindAll()
        camera = null
        redChannelValues.clear()
        greenChannelValues.clear()
        sampleTimestamps.clear()

        onBPMResult = null
        onError = null
        onFingerDetected = null
        onProgress = null
        onLiveBPM = null

        Log.d(TAG, "Measurement stopped and resources cleaned up")
    }

    fun setFingerDetectionCallback(callback: (Boolean) -> Unit) {
        this.onFingerDetected = callback
    }

    fun setProgressCallback(callback: (Float) -> Unit) {
        this.onProgress = callback
    }

    // ═══════════════════════════════════════════════════════════════════════
    // CAMERA SETUP
    // ═══════════════════════════════════════════════════════════════════════

    @SuppressLint("UnsafeOptInUsageError")
    private fun startCamera(previewView: PreviewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder()
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(context)) { imageProxy ->
                    processFrame(imageProxy)
                    imageProxy.close()
                }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider?.unbindAll()

                camera = cameraProvider?.bindToLifecycle(
                    lifecycleOwner, cameraSelector, preview, imageAnalysis
                )

                // Turn on flashlight after brief auto-exposure settling
                mainScope.launch {
                    delay(800)
                    turnOnFlashlight()
                }

                Log.d(TAG, "Camera started successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Camera initialization failed", e)
                onError?.invoke("Failed to start camera: ${e.message}")
                stopMeasurement()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // ═══════════════════════════════════════════════════════════════════════
    // FRAME PROCESSING
    // ═══════════════════════════════════════════════════════════════════════

    @SuppressLint("UnsafeOptInUsageError")
    private fun processFrame(imageProxy: ImageProxy) {
        if (!isMeasuring) return

        try {
            val buffer = imageProxy.planes[0].buffer
            val data = ByteArray(buffer.remaining())
            buffer.get(data)

            val colorValues = extractColorValues(data, imageProxy.width, imageProxy.height)
            val isFingerPresent = detectFinger(colorValues)

            if (isFingerPresent != fingerDetected) {
                fingerDetected = isFingerPresent
                onFingerDetected?.invoke(isFingerPresent)
                Log.d(TAG, "Finger detected: $isFingerPresent")

                if (!isFingerPresent) {
                    onStatusUpdate?.invoke("Place finger over camera and flash")
                    lastFrameTime = 0L // Reset frame timing
                } else {
                    onStatusUpdate?.invoke("Finger detected - Measuring...")
                }
            }

            if (isFingerPresent) {
                val now = System.currentTimeMillis()
                if (lastFrameTime > 0) {
                    val frameDiff = now - lastFrameTime
                    // Only add time if it's reasonable (ignore long pauses)
                    if (frameDiff < 500) {
                        totalActiveTimeMs += frameDiff
                    }
                }
                lastFrameTime = now

                // Use RED channel primarily (transmitted light through finger with flash)
                redChannelValues.add(colorValues.red.toDouble())
                greenChannelValues.add(colorValues.green.toDouble())
                // Use a contiguous timestamp based on totalActiveTimeMs to ignore pauses
                sampleTimestamps.add(measurementStartTime + totalActiveTimeMs)

                // Update progress based on total ACTIVE time
                val progress = (totalActiveTimeMs.toFloat() / measurementDurationMs).coerceIn(0f, 1f)
                onProgress?.invoke(progress)

                // Provide live BPM estimate periodically
                if (now - lastLiveBPMTime > liveBPMIntervalMs &&
                    redChannelValues.size > settlingTimeSamples + 100
                ) {
                    lastLiveBPMTime = now
                    scope.launch {
                        try {
                            val liveBpm = calculateBPM(
                                redChannelValues.toList(),
                                greenChannelValues.toList(),
                                sampleTimestamps.toList()
                            )
                            if (liveBpm in 40..200) {
                                mainScope.launch { onLiveBPM?.invoke(liveBpm) }
                            }
                        } catch (_: Exception) {}
                    }
                }

                // Check if measurement is complete
                if (totalActiveTimeMs >= measurementDurationMs && redChannelValues.size >= minSamplesForResult) {
                    completeMeasurement()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing frame", e)
        }
    }

    /**
     * Extract color values from center 40% of image (where finger covers)
     */
    private fun extractColorValues(data: ByteArray, width: Int, height: Int): ColorValues {
        var totalRed = 0L
        var totalGreen = 0L
        var totalBlue = 0L
        var pixelCount = 0

        val sampleFraction = 0.4
        val sampleSize = minOf(width, height) * sampleFraction
        val startX = ((width - sampleSize) / 2).toInt()
        val startY = ((height - sampleSize) / 2).toInt()
        val endX = (startX + sampleSize).toInt()
        val endY = (startY + sampleSize).toInt()

        // Sample every 3rd pixel for speed while maintaining accuracy
        for (y in startY until endY step 3) {
            for (x in startX until endX step 3) {
                val index = (y * width + x) * 4
                if (index + 3 < data.size) {
                    totalRed += data[index].toInt() and 0xFF
                    totalGreen += data[index + 1].toInt() and 0xFF
                    totalBlue += data[index + 2].toInt() and 0xFF
                    pixelCount++
                }
            }
        }

        return if (pixelCount > 0) {
            val avgRed = (totalRed.toFloat() / pixelCount)
            val avgGreen = (totalGreen.toFloat() / pixelCount)
            val avgBlue = (totalBlue.toFloat() / pixelCount)
            val brightness = (avgRed + avgGreen + avgBlue) / 3f
            ColorValues(avgRed, avgGreen, avgBlue, brightness)
        } else {
            ColorValues(0f, 0f, 0f, 0f)
        }
    }

    /**
     * Multi-frame hysteresis finger detection with red dominance check
     */
    private fun detectFinger(cv: ColorValues): Boolean {
        val brightnessOk = cv.brightness in fingerBrightnessMin..fingerBrightnessMax
        val total = cv.red + cv.green + cv.blue
        val redRatio = if (total > 0) cv.red / total else 0f
        
        // Strict finger detection criteria:
        // 1. Red channel must be the most dominant (tissue transmission)
        // 2. Green and Blue must be significantly lower (absorbed)
        // 3. Brightness must be within range
        val redDominates = redRatio > fingerRedDominanceMin
        val channelsOk = cv.green < fingerGreenMax && cv.blue < fingerBlueMax
        val isPresent = brightnessOk && redDominates && channelsOk && cv.red > 100f

        if (isPresent) {
            consecutiveFingerFrames++
            consecutiveNoFingerFrames = 0
        } else {
            consecutiveNoFingerFrames++
            if (consecutiveNoFingerFrames >= requiredNoFingerFrames) {
                consecutiveFingerFrames = 0
            }
        }

        return consecutiveFingerFrames >= requiredFingerFrames
    }

    private fun completeMeasurement() {
        isMeasuring = false

        scope.launch {
            try {
                val bpm = calculateBPM(
                    redChannelValues.toList(),
                    greenChannelValues.toList(),
                    sampleTimestamps.toList()
                )
                if (bpm in 40..200) {
                    Log.d(TAG, "✅ Final BPM: $bpm (from ${redChannelValues.size} samples)")
                    mainScope.launch { onBPMResult?.invoke(bpm) }
                } else {
                    Log.w(TAG, "Invalid BPM: $bpm")
                    mainScope.launch { onError?.invoke("Could not determine heart rate. Please try again with firm finger pressure.") }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error calculating BPM", e)
                mainScope.launch { onError?.invoke("Measurement error. Please try again.") }
            } finally {
                mainScope.launch { stopMeasurement() }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // BPM CALCULATION PIPELINE
    // ═══════════════════════════════════════════════════════════════════════

    private fun calculateBPM(
        redSignal: List<Double>,
        greenSignal: List<Double>,
        timestamps: List<Long>
    ): Int {
        if (redSignal.size < minSamplesForResult || timestamps.size != redSignal.size) {
            Log.w(TAG, "Insufficient samples: ${redSignal.size}")
            return 0
        }

        // Use a fixed target sampling rate for all processing
        val targetFs = 30.0
        
        // Skip settling frames
        val startIdx = settlingTimeSamples
        if (redSignal.size <= startIdx + 100) return 0
        
        val rawRed = redSignal.subList(startIdx, redSignal.size)
        val rawGreen = greenSignal.subList(startIdx, greenSignal.size)
        val times = timestamps.subList(startIdx, timestamps.size)

        // Step 1: Resample signals to uniform 30Hz timebase
        // This is critical because phone camera frame rates vary, which ruins FFT/Filtering
        val resampledRed = resampleSignal(rawRed, times, targetFs)
        val resampledGreen = resampleSignal(rawGreen, times, targetFs)
        
        if (resampledRed.size < 150) return 0

        // Step 2: Signal Selection based on AC/DC ratio (Signal contrast) and Skewness
        // Green often has better SNR than Red despite the finger looking red
        val redQuality = assessSignalQuality(resampledRed)
        val greenQuality = assessSignalQuality(resampledGreen)
        
        val redSkew = calculateSkewness(resampledRed)
        val greenSkew = calculateSkewness(resampledGreen)
        
        Log.d(TAG, "Quality - Red: %.5f (Skew: %.2f), Green: %.5f (Skew: %.2f)".format(redQuality, redSkew, greenQuality, greenSkew))
        
        val selectedSignal = if (greenQuality > redQuality * 1.2 && abs(greenSkew) > 0.1) {
            Log.d(TAG, "Selecting GREEN channel (better SNR)")
            resampledGreen
        } else {
            Log.d(TAG, "Selecting RED channel")
            resampledRed
        }

        val maxQuality = maxOf(redQuality, greenQuality)
        val maxSkew = maxOf(abs(redSkew), abs(greenSkew))

        if (maxQuality < MIN_SIGNAL_QUALITY || maxSkew < MIN_SKEWNESS) {
            Log.w(TAG, "Signal quality too low (AC/DC: %.5f, Skew: %.2f)".format(maxQuality, maxSkew))
            return 0
        }

        // Step 3: Normalization (AC/DC)
        // This makes the amplitude relative to light intensity
        val mean = selectedSignal.average()
        val normalized = selectedSignal.map { (it - mean) / (mean.coerceAtLeast(1.0)) }

        // Step 4: Detrend (Remove baseline wander)
        val detrended = detrend(normalized)

        // Step 5: High-Precision FIR Bandpass (0.7 Hz - 3.5 Hz = 42-210 BPM)
        val filtered = firBandpassFilter(detrended, targetFs, 0.7, 3.5)

        // Step 6: Savitzky-Golay smoothing for peak preservation
        val smoothed = savitzkyGolaySmooth(filtered, 7)

        // Step 7: Triple Estimation Methods
        val bpmPeaks = calculateBPMFromPeaks(smoothed, targetFs)
        val bpmAutocorr = calculateBPMFromAutocorrelation(smoothed, targetFs)
        val bpmFFT = calculateBPMFromFFT(smoothed, targetFs)

        Log.d(TAG, "Estimates → Peaks: $bpmPeaks, AutoCorr: $bpmAutocorr, FFT: $bpmFFT")

        // Step 8: Consensus Fusion
        return fuseBPMEstimates(bpmPeaks, bpmAutocorr, bpmFFT)
    }

    /**
     * Resamples non-uniformly sampled signal to a uniform timebase using linear interpolation.
     */
    private fun resampleSignal(signal: List<Double>, timestamps: List<Long>, targetFs: Double): List<Double> {
        if (signal.isEmpty() || timestamps.size < 2) return emptyList()
        
        val startTs = timestamps.first()
        val endTs = timestamps.last()
        val durationSec = (endTs - startTs) / 1000.0
        val numSamples = (durationSec * targetFs).toInt()
        
        if (numSamples < 10) return emptyList()
        
        val resampled = DoubleArray(numSamples)
        val intervalMs = 1000.0 / targetFs
        
        for (i in 0 until numSamples) {
            val targetMs = startTs + (i * intervalMs)
            
            // Binary search for the bounding timestamps
            var idx = timestamps.binarySearch(targetMs.toLong())
            if (idx >= 0) {
                resampled[i] = signal[idx]
            } else {
                idx = -(idx + 1)
                if (idx == 0) {
                    resampled[i] = signal[0]
                } else if (idx >= timestamps.size) {
                    resampled[i] = signal.last()
                } else {
                    // Linear interpolation
                    val t0 = timestamps[idx - 1]
                    val t1 = timestamps[idx]
                    val v0 = signal[idx - 1]
                    val v1 = signal[idx]
                    
                    val alpha = (targetMs - t0) / (t1 - t0)
                    resampled[i] = v0 + alpha * (v1 - v0)
                }
            }
        }
        return resampled.toList()
    }

    // ═══════════════════════════════════════════════════════════════════════
    // SIGNAL PROCESSING
    // ═══════════════════════════════════════════════════════════════════════

    private fun assessSignalQuality(signal: List<Double>): Double {
        if (signal.isEmpty()) return 0.0
        val mean = signal.average()
        if (abs(mean) < 1.0) return 0.0
        
        // Calculate AC component (standard deviation)
        val variance = signal.map { (it - mean).pow(2) }.average()
        val ac = sqrt(variance)
        
        // AC/DC ratio is a standard measure of PPG signal contrast
        return ac / abs(mean)
    }

    private fun detrend(signal: List<Double>): List<Double> {
        if (signal.size < 2) return signal
        val n = signal.size.toDouble()
        var sumX = 0.0; var sumY = 0.0; var sumXY = 0.0; var sumX2 = 0.0

        for (i in signal.indices) {
            val x = i.toDouble()
            sumX += x; sumY += signal[i]; sumXY += x * signal[i]; sumX2 += x * x
        }

        val denom = (n * sumX2 - sumX * sumX)
        if (abs(denom) < 1e-10) return signal.map { 0.0 }
        
        val slope = (n * sumXY - sumX * sumY) / denom
        val intercept = (sumY - slope * sumX) / n

        return signal.mapIndexed { i, v -> v - (slope * i + intercept) }
    }

    /**
     * FIR bandpass filter using windowed-sinc method with Hamming window.
     * This is significantly more accurate than cascaded moving-average.
     */
    private fun firBandpassFilter(
        signal: List<Double>,
        fs: Double,
        lowCut: Double,
        highCut: Double
    ): List<Double> {
        // Filter order (odd, length = 2*M+1)
        val M = minOf(64, signal.size / 4)
        val filterLen = 2 * M + 1

        // Design coefficients: bandpass = lowpass(highCut) - lowpass(lowCut)
        val h = DoubleArray(filterLen)
        val fcLow = lowCut / fs
        val fcHigh = highCut / fs

        for (i in 0 until filterLen) {
            val n = i - M
            val lpHigh = if (n == 0) 2 * fcHigh else sin(2 * PI * fcHigh * n) / (PI * n)
            val lpLow = if (n == 0) 2 * fcLow else sin(2 * PI * fcLow * n) / (PI * n)
            val hamming = 0.54 - 0.46 * cos(2 * PI * i / (filterLen - 1))
            h[i] = (lpHigh - lpLow) * hamming
        }

        // Normalize
        val sumH = h.sum()
        if (abs(sumH) > 1e-10) {
            // Normalize DC gain to 0 for bandpass
            val mean = sumH / filterLen
            for (i in h.indices) h[i] -= mean
        }

        // Apply via convolution
        val result = MutableList(signal.size) { 0.0 }
        for (i in signal.indices) {
            var sum = 0.0
            for (j in h.indices) {
                val idx = i - M + j
                if (idx in signal.indices) {
                    sum += signal[idx] * h[j]
                }
            }
            result[i] = sum
        }

        return result
    }

    /**
     * Savitzky-Golay smoothing (quadratic, preserves peaks better than moving average)
     */
    private fun savitzkyGolaySmooth(signal: List<Double>, windowSize: Int): List<Double> {
        val half = windowSize / 2
        if (signal.size <= windowSize) return signal

        return signal.mapIndexed { i, _ ->
            if (i < half || i >= signal.size - half) {
                signal[i]
            } else {
                // Quadratic fit coefficients for window=7: [-2, 3, 6, 7, 6, 3, -2] / 21
                val weights = when (windowSize) {
                    5 -> doubleArrayOf(-3.0, 12.0, 17.0, 12.0, -3.0).also { w -> w.forEachIndexed { idx, v -> w[idx] = v / 35.0 } }
                    7 -> doubleArrayOf(-2.0, 3.0, 6.0, 7.0, 6.0, 3.0, -2.0).also { w -> w.forEachIndexed { idx, v -> w[idx] = v / 21.0 } }
                    9 -> doubleArrayOf(-21.0, 14.0, 39.0, 54.0, 59.0, 54.0, 39.0, 14.0, -21.0).also { w -> w.forEachIndexed { idx, v -> w[idx] = v / 231.0 } }
                    else -> {
                        // Fallback: simple moving average
                        DoubleArray(windowSize) { 1.0 / windowSize }
                    }
                }

                var sum = 0.0
                for (j in weights.indices) {
                    sum += signal[i - half + j] * weights[j]
                }
                sum
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // METHOD 1: ADAPTIVE PEAK DETECTION
    // ═══════════════════════════════════════════════════════════════════════

    private fun calculateBPMFromPeaks(signal: List<Double>, samplingRate: Double): Int {
        if (signal.size < 60) return 0
        
        // Step 1: Compute first derivative to enhance high-frequency pulse transition
        val derivative = DoubleArray(signal.size)
        for (i in 1 until signal.size - 1) {
            derivative[i] = (signal[i+1] - signal[i-1]) / 2.0
        }
        
        // Step 2: Square the derivative to highlight the pulse (removes sign, emphasizes peaks)
        // This is a common step in the Pan-Tompkins algorithm for ECG/PPG
        val squared = derivative.map { it * it }
        
        // Step 3: Moving average of squared signal to get an envelope
        val window = (samplingRate * 0.15).toInt().coerceAtLeast(3)
        val envelope = mutableListOf<Double>()
        for (i in squared.indices) {
            val start = maxOf(0, i - window)
            val end = minOf(squared.size - 1, i + window)
            envelope.add(squared.subList(start, end + 1).average())
        }

        val meanEnv = envelope.average()
        val stdEnv = sqrt(envelope.map { (it - meanEnv).pow(2) }.average())
        val threshold = meanEnv + stdEnv * 0.5

        // Physiological constraints
        val minPeakDist = (samplingRate * 60.0 / 220.0).toInt()  // 220 BPM max
        val maxPeakDist = (samplingRate * 60.0 / 40.0).toInt()   // 40 BPM min

        // Find peaks
        val peaks = mutableListOf<Int>()
        for (i in 2 until envelope.size - 2) {
            if (envelope[i] > threshold && 
                envelope[i] > envelope[i-1] && envelope[i] > envelope[i-2] &&
                envelope[i] > envelope[i+1] && envelope[i] > envelope[i+2]) {
                
                if (peaks.isEmpty() || (i - peaks.last()) >= minPeakDist) {
                    peaks.add(i)
                } else if (envelope[i] > envelope[peaks.last()]) {
                    peaks[peaks.lastIndex] = i
                }
            }
        }

        if (peaks.size < 4) return 0

        // Compute RR intervals
        val rrIntervals = (1 until peaks.size).map { (peaks[it] - peaks[it - 1]).toDouble() }
        
        // Remove outliers using IQR (standard world method)
        val sorted = rrIntervals.sorted()
        val q1 = sorted[(sorted.size * 0.25).toInt()]
        val q3 = sorted[(sorted.size * 0.75).toInt()]
        val iqr = q3 - q1
        val lower = q1 - 1.5 * iqr
        val upper = q3 + 1.5 * iqr
        
        val validIntervals = rrIntervals.filter { it in lower..upper }
        if (validIntervals.size < 3) return 0

        val avgInterval = validIntervals.average()
        return (60.0 * samplingRate / avgInterval).roundToInt()
    }

    // ═══════════════════════════════════════════════════════════════════════
    // METHOD 2: AUTOCORRELATION WITH PARABOLIC INTERPOLATION
    // ═══════════════════════════════════════════════════════════════════════

    private fun calculateBPMFromAutocorrelation(signal: List<Double>, samplingRate: Double): Int {
        val minLag = (samplingRate * 60.0 / 220.0).toInt()  // 220 BPM
        val maxLag = minOf((samplingRate * 60.0 / 40.0).toInt(), signal.size / 2)  // 40 BPM

        if (minLag >= maxLag || maxLag >= signal.size) return 0

        val mean = signal.average()
        val variance = signal.map { (it - mean).pow(2) }.sum()
        if (variance < 1e-10) return 0

        // Normalized autocorrelation
        val acf = DoubleArray(maxLag + 1)
        for (lag in 0..maxLag) {
            var sum = 0.0
            for (i in 0 until signal.size - lag) {
                sum += (signal[i] - mean) * (signal[i + lag] - mean)
            }
            acf[lag] = sum / variance
        }

        // Find highest peak in the target lag range
        var bestLag = minLag
        var bestCorr = -1.0

        for (lag in minLag..maxLag) {
            val isPeak = lag > 0 && lag < maxLag && acf[lag] > acf[lag-1] && acf[lag] > acf[lag+1]
            if (isPeak && acf[lag] > bestCorr) {
                bestCorr = acf[lag]
                bestLag = lag
            }
        }

        // Significance threshold for autocorrelation
        if (bestCorr < 0.35) return 0

        // Parabolic interpolation for sub-sample accuracy
        val refinedLag = if (bestLag > minLag && bestLag < maxLag) {
            val a = acf[bestLag - 1]
            val b = acf[bestLag]
            val c = acf[bestLag + 1]
            val denom = 2.0 * (2.0 * b - a - c)
            if (abs(denom) > 1e-10) {
                bestLag + (a - c) / denom
            } else {
                bestLag.toDouble()
            }
        } else {
            bestLag.toDouble()
        }

        val hr = (60.0 * samplingRate / refinedLag).roundToInt()
        Log.d(TAG, "AutoCorr → lag=%.1f, corr=%.3f, HR=$hr".format(refinedLag, bestCorr))
        return hr
    }

    // ═══════════════════════════════════════════════════════════════════════
    // METHOD 3: FFT POWER SPECTRAL DENSITY
    // ═══════════════════════════════════════════════════════════════════════

    private fun calculateBPMFromFFT(signal: List<Double>, samplingRate: Double): Int {
        // Zero-pad to next power of 2 for better frequency resolution
        val nfft = Integer.highestOneBit(signal.size * 2 - 1).let {
            if (it < signal.size * 2) it * 2 else it
        }

        // Apply Hanning window
        val windowed = signal.mapIndexed { i, v ->
            v * (0.5 - 0.5 * cos(2.0 * PI * i / (signal.size - 1)))
        }

        // Target frequency range (40 BPM - 220 BPM)
        val minFreq = 40.0 / 60.0
        val maxFreq = 220.0 / 60.0
        val freqResolution = samplingRate / nfft

        var maxPower = 0.0
        var dominantFreq = 0.0

        val startBin = (minFreq / freqResolution).toInt()
        val endBin = (maxFreq / freqResolution).toInt()

        for (k in startBin..endBin) {
            val freq = k * freqResolution
            var sumReal = 0.0
            var sumImag = 0.0

            for (n in windowed.indices) {
                val angle = 2.0 * PI * k * n / nfft
                sumReal += windowed[n] * cos(angle)
                sumImag += windowed[n] * sin(angle)
            }

            val power = (sumReal * sumReal + sumImag * sumImag) / windowed.size
            if (power > maxPower) {
                maxPower = power
                dominantFreq = freq
            }
        }

        if (dominantFreq < minFreq || dominantFreq > maxFreq) return 0

        // Parabolic interpolation
        val peakBin = (dominantFreq / freqResolution).toInt()
        val refinedFreq = if (peakBin > startBin && peakBin < endBin) {
            fun powerAt(k: Int): Double {
                var sr = 0.0; var si = 0.0
                for (n in windowed.indices) {
                    val a = 2.0 * PI * k * n / nfft
                    sr += windowed[n] * cos(a)
                    si += windowed[n] * sin(a)
                }
                return (sr * sr + si * si) / windowed.size
            }

            val pL = powerAt(peakBin - 1)
            val pC = powerAt(peakBin)
            val pR = powerAt(peakBin + 1)
            val denom = 2.0 * (2.0 * pC - pL - pR)
            if (abs(denom) > 1e-10) {
                (peakBin + (pL - pR) / denom) * freqResolution
            } else {
                dominantFreq
            }
        } else {
            dominantFreq
        }

        return (refinedFreq * 60.0).roundToInt()
    }

    // ═══════════════════════════════════════════════════════════════════════
    // CONSENSUS FUSION
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Fuse estimates using agreement-based weighted averaging.
     * Weights are based on typical reliability of each method in research.
     * FFT: 2.0 (Most robust to motion)
     * AutoCorr: 1.5 (Robust to baseline wander)
     * Peaks: 1.0 (Most sensitive to noise/arrhythmia)
     */
    private fun fuseBPMEstimates(peaks: Int, autocorr: Int, fft: Int): Int {
        val valid = mutableListOf<Pair<Int, Double>>()

        if (peaks in 40..220) valid.add(Pair(peaks, 1.0))
        if (autocorr in 40..220) valid.add(Pair(autocorr, 1.5))
        if (fft in 40..220) valid.add(Pair(fft, 2.0))

        if (valid.isEmpty()) return 0
        if (valid.size == 1) return valid[0].first

        // Check agreement within ±6 BPM (tighter than previous ±8)
        val agreeing = mutableListOf<Pair<Int, Double>>()
        for (i in valid.indices) {
            for (j in valid.indices) {
                if (i != j && abs(valid[i].first - valid[j].first) <= 6) {
                    if (valid[i] !in agreeing) agreeing.add(valid[i])
                }
            }
        }

        return if (agreeing.size >= 2) {
            val weightedSum = agreeing.sumOf { it.first * it.second }
            val weightSum = agreeing.sumOf { it.second }
            (weightedSum / weightSum).roundToInt()
        } else {
            // No agreement — prefer FFT if valid, then AutoCorr, then Peaks
            if (fft in 40..220) fft
            else if (autocorr in 40..220) autocorr
            else if (peaks in 40..220) peaks
            else 0
        }
    }

    private fun calculateSkewness(signal: List<Double>): Double {
        if (signal.size < 10) return 0.0
        val mean = signal.average()
        val m2 = signal.map { (it - mean).pow(2) }.average()
        val m3 = signal.map { (it - mean).pow(3) }.average()
        val sigma = sqrt(m2)
        if (sigma < 1e-10) return 0.0
        return m3 / sigma.pow(3)
    }

    // ═══════════════════════════════════════════════════════════════════════
    // FLASHLIGHT
    // ═══════════════════════════════════════════════════════════════════════

    private fun turnOnFlashlight() {
        try {
            camera?.cameraControl?.enableTorch(true)
            Log.d(TAG, "Flashlight turned on")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to turn on flashlight", e)
            onError?.invoke("Flashlight not available")
        }
    }

    private fun turnOffFlashlight() {
        try {
            camera?.cameraControl?.enableTorch(false)
        } catch (_: Exception) {}
    }

    data class ColorValues(
        val red: Float,
        val green: Float,
        val blue: Float,
        val brightness: Float
    )
}