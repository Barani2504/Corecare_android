package com.example.corecare.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.corecare.network.ApiClient
import kotlinx.coroutines.launch

/**
 * Forgot Password Screen - Password recovery
 * Equivalent to ForgotPasswordView.swift from iOS app
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    
    var emailOrPhone by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isVerified by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var showError by remember { mutableStateOf(false) }
    var showSuccess by remember { mutableStateOf(false) }
    
    // Password requirements logic
    val isLengthValid = newPassword.length >= 8
    val hasUppercase = newPassword.any { it.isUpperCase() }
    val hasLowercase = newPassword.any { it.isLowerCase() }
    val hasDigit = newPassword.any { it.isDigit() }
    val hasSpecial = newPassword.any { !it.isLetterOrDigit() }
    val passwordsMatch = newPassword == confirmPassword && confirmPassword.isNotEmpty()
    val isPasswordValid = isLengthValid && hasUppercase && hasLowercase && hasDigit && hasSpecial

    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (isVerified) "Set New Password" else "Forgot Password") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isVerified) {
                            isVerified = false
                            newPassword = ""
                            confirmPassword = ""
                            showSuccess = false
                            showError = false
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icon
            Text(
                text = if (isVerified) "🔑" else "🔐",
                style = MaterialTheme.typography.displayLarge
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Title
            Text(
                text = if (isVerified) "Create New Password" else "Reset Password",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Description
            Text(
                text = if (isVerified) 
                    "Identity verified successfully. Please create a strong new password for your account."
                    else "Enter your email or phone number and we'll verify your identity to reset your password",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Step 1: Email/Phone Field (Read-only after verification)
            OutlinedTextField(
                value = emailOrPhone,
                onValueChange = { 
                    emailOrPhone = it
                    showError = false
                    showSuccess = false
                },
                label = { Text("Email or Phone") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                enabled = !isLoading && !isVerified,
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                trailingIcon = if (isVerified) {
                    { Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = Color.Green) }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
            
            if (isVerified) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // Step 2: New Password
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { 
                        newPassword = it
                        showError = false
                    },
                    label = { Text("New Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !isLoading,
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Step 2: Confirm Password
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { 
                        confirmPassword = it
                        showError = false
                    },
                    label = { Text("Confirm Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !isLoading,
                    leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    }
                )

                // Password Requirements
                if (newPassword.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Requirements:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        RequirementItem("At least 8 characters", isLengthValid)
                        RequirementItem("One uppercase letter", hasUppercase)
                        RequirementItem("One lowercase letter", hasLowercase)
                        RequirementItem("One number", hasDigit)
                        RequirementItem("One special character", hasSpecial)
                        RequirementItem("Passwords match", passwordsMatch)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Error Message
            if (showError && errorMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = errorMessage!!,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Success Message
            if (showSuccess && successMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text(
                        text = successMessage!!,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Action Button
            Button(
                onClick = {
                    scope.launch {
                        if (!isVerified) {
                            // Stage 1: Verify Identity
                            if (emailOrPhone.isBlank()) {
                                errorMessage = "Please enter email or phone"
                                showError = true
                                return@launch
                            }
                            
                            isLoading = true
                            showError = false
                            
                            try {
                                val request = mapOf("emailOrPhone" to emailOrPhone.trim())
                                val response = ApiClient.apiService.forgotPassword(request)
                                
                                if (response.status == "success") {
                                    isVerified = true
                                    successMessage = response.message ?: "Identity verified. Please set your new password."
                                    showSuccess = true
                                } else {
                                    errorMessage = response.message
                                    showError = true
                                }
                            } catch (e: Exception) {
                                errorMessage = "Verification failed: ${e.message}"
                                showError = true
                            } finally {
                                isLoading = false
                            }
                        } else {
                            // Stage 2: Reset Password
                            if (!isPasswordValid) {
                                errorMessage = "Please meet all password requirements"
                                showError = true
                                return@launch
                            }
                            if (!passwordsMatch) {
                                errorMessage = "Passwords do not match"
                                showError = true
                                return@launch
                            }
                            
                            isLoading = true
                            showError = false
                            
                            try {
                                val request = mapOf(
                                    "emailOrPhone" to emailOrPhone.trim(),
                                    "new_password" to newPassword,
                                    "confirm_password" to confirmPassword
                                )
                                
                                val response = ApiClient.apiService.forgotPassword(request)
                                
                                if (response.status == "success") {
                                    successMessage = "Password reset successfully"
                                    showSuccess = true
                                    // Navigate back to login after short delay
                                    kotlinx.coroutines.delay(1500)
                                    onNavigateBack()
                                } else {
                                    errorMessage = response.message
                                    showError = true
                                }
                            } catch (e: Exception) {
                                errorMessage = "Reset failed: ${e.message}"
                                showError = true
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isVerified) "Update Password" else "Verify Identity",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Back to Login Link
            TextButton(
                onClick = onNavigateBack,
                enabled = !isLoading
            ) {
                Text(
                    text = "Back to Login",
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun RequirementItem(text: String, isValid: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isValid) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isValid) Color.Green else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (isValid) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
