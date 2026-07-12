package com.example.corecare.ui.screens.auth

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.corecare.data.UserManager
import com.example.corecare.data.models.RegisterRequest
import com.example.corecare.network.ApiClient
import kotlinx.coroutines.launch

/**
 * Registration Screen - Exact replica of iOS RegisterationView.swift
 * Simplified to only collect email/phone and password initially
 * Additional details collected in UserDetailsView after registration
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToUserDetails: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val userManager = UserManager.getInstance(context)
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    
    // Form states - matching iOS exactly
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var warningMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    
    // Enhanced UI states
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isConfirmPasswordVisible by remember { mutableStateOf(false) }
    var emailFocused by remember { mutableStateOf(false) }
    var passwordFocused by remember { mutableStateOf(false) }
    var confirmPasswordFocused by remember { mutableStateOf(false) }
    var passwordStrength by remember { mutableStateOf(PasswordStrength.NONE) }
    
    // Color scheme matching iOS
    val blueFontColor = Color(0xFF4A90E2)
    
    // Update password strength when password changes
    LaunchedEffect(password) {
        passwordStrength = calculatePasswordStrength(password)
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        blueFontColor.copy(alpha = 0.05f),
                        Color.White,
                        blueFontColor.copy(alpha = 0.03f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            // Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(60.dp))
                
                // Back Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    Surface(
                        modifier = Modifier.clickable { onNavigateBack() },
                        shape = RoundedCornerShape(25.dp),
                        color = blueFontColor.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = blueFontColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Back",
                                color = blueFontColor,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                // Title Section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Create Account",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = blueFontColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Join CoreCare for personalized healthcare",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(60.dp))
            
            // Form Container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                // Name Field
                EnhancedTextField(
                    value = name,
                    onValueChange = { 
                        if (it.length <= 20) {
                            name = it
                            warningMessage = ""
                        }
                    },
                    label = "Full Name",
                    placeholder = "Enter your full name",
                    leadingIcon = Icons.Default.Person,
                    isFocused = emailFocused, // reuse state or add dedicated one
                    onFocusChange = { /* ignore or add state if needed */ },
                    keyboardType = KeyboardType.Text,
                    blueFontColor = blueFontColor,
                    enabled = !isLoading
                )

                // Age and Height Fields Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        EnhancedTextField(
                            value = age,
                            onValueChange = { 
                                if (it.length <= 3 && it.all { char -> char.isDigit() }) {
                                    age = it
                                    warningMessage = ""
                                }
                            },
                            label = "Age",
                            placeholder = "Age",
                            leadingIcon = Icons.Default.DateRange,
                            isFocused = false,
                            onFocusChange = { },
                            keyboardType = KeyboardType.Number,
                            blueFontColor = blueFontColor,
                            enabled = !isLoading
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        EnhancedTextField(
                            value = height,
                            onValueChange = { 
                                if (it.length <= 5 && (it.isEmpty() || it.toDoubleOrNull() != null || it.endsWith("."))) {
                                    height = it
                                    warningMessage = ""
                                }
                            },
                            label = "Height",
                            placeholder = "cm",
                            leadingIcon = Icons.Default.Straighten,
                            isFocused = false,
                            onFocusChange = { },
                            keyboardType = KeyboardType.Number,
                            blueFontColor = blueFontColor,
                            enabled = !isLoading
                        )
                    }
                }

                // Email/Phone Field
                EnhancedTextField(
                    value = emailOrPhone,
                    onValueChange = { 
                        emailOrPhone = it
                        warningMessage = ""
                    },
                    label = "Email or mobile number",
                    placeholder = "Enter email or phone",
                    leadingIcon = Icons.Default.Email,
                    isFocused = emailFocused,
                    onFocusChange = { emailFocused = it },
                    keyboardType = KeyboardType.Email,
                    blueFontColor = blueFontColor,
                    enabled = !isLoading
                )
                
                // Password Field
                PasswordFieldWithStrength(
                    value = password,
                    onValueChange = { 
                        password = it
                        warningMessage = ""
                    },
                    label = "Password",
                    placeholder = "Enter password",
                    isVisible = isPasswordVisible,
                    onVisibilityToggle = { isPasswordVisible = !isPasswordVisible },
                    isFocused = passwordFocused,
                    onFocusChange = { passwordFocused = it },
                    passwordStrength = passwordStrength,
                    blueFontColor = blueFontColor,
                    enabled = !isLoading
                )
                
                // Confirm Password Field
                ConfirmPasswordField(
                    value = confirmPassword,
                    onValueChange = { 
                        confirmPassword = it
                        warningMessage = ""
                    },
                    label = "Re-enter the Password",
                    placeholder = "Confirm password",
                    isVisible = isConfirmPasswordVisible,
                    onVisibilityToggle = { isConfirmPasswordVisible = !isConfirmPasswordVisible },
                    isFocused = confirmPasswordFocused,
                    onFocusChange = { confirmPasswordFocused = it },
                    passwordMatch = password == confirmPassword && confirmPassword.isNotEmpty(),
                    showMatchIndicator = confirmPassword.isNotEmpty(),
                    blueFontColor = blueFontColor,
                    enabled = !isLoading
                )
                
                // Warning Message
                AnimatedVisibility(
                    visible = warningMessage.isNotEmpty(),
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Red.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.Red.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color.Red,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = warningMessage,
                                color = Color.Red,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                
                // Loading Indicator
                AnimatedVisibility(
                    visible = isLoading,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = blueFontColor.copy(alpha = 0.1f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, blueFontColor.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = blueFontColor,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Creating your account...",
                                color = blueFontColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                
                // Sign Up Button
                val buttonScale by animateFloatAsState(
                    targetValue = if (isLoading) 0.98f else 1f,
                    animationSpec = tween(200)
                )
                
                Button(
                    onClick = {
                        scope.launch {
                            validateAndRegister(
                                name = name,
                                age = age,
                                height = height,
                                emailOrPhone = emailOrPhone,
                                password = password,
                                confirmPassword = confirmPassword,
                                onWarning = { warningMessage = it },
                                onLoadingChange = { isLoading = it },
                                userManager = userManager,
                                onSuccess = { userId ->
                                    onNavigateToUserDetails(userId)
                                }
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .scale(buttonScale)
                        .shadow(
                            elevation = if (isLoading) 0.dp else 8.dp,
                            shape = RoundedCornerShape(16.dp),
                            spotColor = blueFontColor.copy(alpha = 0.3f)
                        ),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = blueFontColor,
                        disabledContainerColor = Color.Gray
                    )
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isLoading) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (isLoading) "Creating Account..." else "Sign up",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(35.dp))
            
            // Divider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Divider(
                    modifier = Modifier.weight(1f),
                    color = Color.Gray.copy(alpha = 0.3f)
                )
                Text(
                    text = "OR",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Gray
                )
                Divider(
                    modifier = Modifier.weight(1f),
                    color = Color.Gray.copy(alpha = 0.3f)
                )
            }
            
            Spacer(modifier = Modifier.height(35.dp))
            
            // Login Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Already Have an Account?",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "Log in",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = blueFontColor,
                        modifier = Modifier.clickable { onNavigateToLogin() }
                    )
                }
                
                // Sign In Instead Button
                OutlinedButton(
                    onClick = onNavigateToLogin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(16.dp),
                            spotColor = blueFontColor.copy(alpha = 0.1f)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(2.dp, blueFontColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White
                    )
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = blueFontColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Sign In Instead",
                            color = blueFontColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(50.dp))
        }
    }
}

// Enhanced TextField Component
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnhancedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    keyboardType: KeyboardType,
    blueFontColor: Color,
    enabled: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = blueFontColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
        }
        
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) blueFontColor else Color.Gray.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(16.dp)
                )
                .shadow(
                    elevation = if (isFocused) 8.dp else 2.dp,
                    shape = RoundedCornerShape(16.dp),
                    spotColor = if (isFocused) blueFontColor.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.02f)
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = blueFontColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(24.dp)
                )
                
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { Text(placeholder, fontSize = 16.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onFocusChange(it.isFocused) },
                    colors = TextFieldDefaults.colors(
                        unfocusedContainerColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    singleLine = true,
                    enabled = enabled
                )
            }
        }
    }
}

// Password Field with Strength Indicator
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasswordFieldWithStrength(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    isVisible: Boolean,
    onVisibilityToggle: () -> Unit,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    passwordStrength: PasswordStrength,
    blueFontColor: Color,
    enabled: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = blueFontColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
        }
        
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) blueFontColor else Color.Gray.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(16.dp)
                )
                .shadow(
                    elevation = if (isFocused) 8.dp else 2.dp,
                    shape = RoundedCornerShape(16.dp),
                    spotColor = if (isFocused) blueFontColor.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.02f)
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = blueFontColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(24.dp)
                )
                
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { Text(placeholder, fontSize = 16.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onFocusChange(it.isFocused) },
                    colors = TextFieldDefaults.colors(
                        unfocusedContainerColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    enabled = enabled
                )
                
                IconButton(onClick = onVisibilityToggle) {
                    Icon(
                        imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isVisible) "Hide password" else "Show password",
                        tint = blueFontColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        
        // Password Strength Indicator
        AnimatedVisibility(
            visible = value.isNotEmpty(),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.width(100.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(4) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .background(
                                    color = if (index < passwordStrength.level) passwordStrength.color else Color.Gray.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(1.5.dp)
                                )
                        )
                    }
                }
                
                if (passwordStrength != PasswordStrength.NONE) {
                    Text(
                        text = passwordStrength.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = passwordStrength.color
                    )
                }
            }
        }
    }
}

// Confirm Password Field
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    isVisible: Boolean,
    onVisibilityToggle: () -> Unit,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    passwordMatch: Boolean,
    showMatchIndicator: Boolean,
    blueFontColor: Color,
    enabled: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = blueFontColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
        }
        
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) {
                        if (passwordMatch && showMatchIndicator) Color.Green else blueFontColor
                    } else Color.Gray.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(16.dp)
                )
                .shadow(
                    elevation = if (isFocused) 8.dp else 2.dp,
                    shape = RoundedCornerShape(16.dp),
                    spotColor = if (isFocused) blueFontColor.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.02f)
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = blueFontColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(24.dp)
                )
                
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { Text(placeholder, fontSize = 16.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onFocusChange(it.isFocused) },
                    colors = TextFieldDefaults.colors(
                        unfocusedContainerColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    enabled = enabled
                )
                
                IconButton(onClick = onVisibilityToggle) {
                    Icon(
                        imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isVisible) "Hide password" else "Show password",
                        tint = blueFontColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                // Password match indicator
                AnimatedVisibility(
                    visible = showMatchIndicator,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Icon(
                        imageVector = if (passwordMatch) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = if (passwordMatch) Color.Green else Color.Red,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

// Password Strength Enum
enum class PasswordStrength(val level: Int, val color: Color, val text: String) {
    NONE(0, Color.Gray, ""),
    WEAK(1, Color.Red, "Weak"),
    MEDIUM(2, Color(0xFFFFA500), "Medium"),
    STRONG(4, Color.Green, "Strong")
}

// Calculate Password Strength
private fun calculatePasswordStrength(password: String): PasswordStrength {
    if (password.isEmpty()) return PasswordStrength.NONE
    
    val hasLowercase = password.any { it.isLowerCase() }
    val hasUppercase = password.any { it.isUpperCase() }
    val hasNumbers = password.any { it.isDigit() }
    val hasSpecialChars = password.any { !it.isLetterOrDigit() }
    val isLongEnough = password.length >= 8
    
    val criteriaCount = listOf(hasLowercase, hasUppercase, hasNumbers, hasSpecialChars, isLongEnough).count { it }
    
    return when (criteriaCount) {
        0, 1 -> PasswordStrength.WEAK
        2, 3 -> PasswordStrength.MEDIUM
        4, 5 -> PasswordStrength.STRONG
        else -> PasswordStrength.NONE
    }
}

// Validation and Registration Logic
private suspend fun validateAndRegister(
    name: String,
    age: String,
    height: String,
    emailOrPhone: String,
    password: String,
    confirmPassword: String,
    onWarning: (String) -> Unit,
    onLoadingChange: (Boolean) -> Unit,
    userManager: UserManager,
    onSuccess: (Int) -> Unit
) {
    onWarning("")
    onLoadingChange(true)
    
    // Validation
    if (name.trim().isEmpty()) {
        onWarning("Please enter your full name.")
        onLoadingChange(false)
        return
    }
    
    if (name.length > 20) {
        onWarning("Name is too long (max 20 characters).")
        onLoadingChange(false)
        return
    }

    if (!name.all { it.isLetter() || it.isWhitespace() }) {
        onWarning("Name should only contain alphabets.")
        onLoadingChange(false)
        return
    }

    // Age validation
    val ageInt = age.toIntOrNull()
    if (ageInt == null || ageInt < 1 || ageInt > 120) {
        onWarning("Please enter a valid age (1-120).")
        onLoadingChange(false)
        return
    }

    // Height validation
    val heightDouble = height.toDoubleOrNull()
    if (heightDouble == null || heightDouble < 50 || heightDouble > 250) {
        onWarning("Please enter a valid height (50-250 cm).")
        onLoadingChange(false)
        return
    }

    if (emailOrPhone.trim().isEmpty()) {
        onWarning("Please enter your email or phone number.")
        onLoadingChange(false)
        return
    }
    
    if (password.isEmpty() || confirmPassword.isEmpty()) {
        onWarning("Password fields are required.")
        onLoadingChange(false)
        return
    }
    
    if (password != confirmPassword) {
        onWarning("Passwords do not match.")
        onLoadingChange(false)
        return
    }
    
    if (!isValidEmailOrPhone(emailOrPhone)) {
        if (emailOrPhone.contains("@")) {
            onWarning("Please enter a valid email address.")
        } else {
            onWarning("Phone number must start with 6-9 and be 10 digits.")
        }
        onLoadingChange(false)
        return
    }
    
    if (!isValidPassword(password)) {
        onWarning("""
            Password must be at least 8 characters long and include:
            • 1 uppercase letter
            • 1 lowercase letter
            • 1 number
            • 1 special symbol
        """.trimIndent())
        onLoadingChange(false)
        return
    }
    
    // Perform registration
    try {
        val request = RegisterRequest(
            emailOrPhone = emailOrPhone.trim(),
            password = password,
            name = name.trim(),
            age = age.toIntOrNull(),
            height = height.toDoubleOrNull()
        )
        
        val response = ApiClient.apiService.register(request)
        
        if (response.status == "success" && response.userId != null) {
            // Save minimal user data
            val loginData = com.example.corecare.data.models.LoginData(
                userId = response.userId,
                name = name.trim(),
                emailOrPhone = emailOrPhone.trim()
            )
            userManager.setUserData(loginData)
            
            // Navigate to UserDetailsView to collect additional info
            onSuccess(response.userId)
        } else {
            onWarning(response.message)
        }
    } catch (e: Exception) {
        onWarning("Network error: ${e.message}")
        e.printStackTrace()
    } finally {
        onLoadingChange(false)
    }
}

// Email/Phone Validation
private fun isValidEmailOrPhone(input: String): Boolean {
    return isValidEmail(input) || isValidPhone(input)
}

private fun isValidEmail(email: String): Boolean {
    val allowedDomains = listOf("gmail.com", "yahoo.com", "email.com", "saveetha.com")
    val emailRegex = "^[A-Z0-9a-z._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
    if (!emailRegex.matches(email)) return false
    
    val domain = email.substringAfterLast("@").lowercase()
    return allowedDomains.contains(domain)
}

private fun isValidPhone(phone: String): Boolean {
    // Phone number should start from 6 to 9 and have exactly 10 digits
    val phoneRegex = "^[6-9][0-9]{9}$".toRegex()
    return phoneRegex.matches(phone)
}

private fun isValidPassword(password: String): Boolean {
    val passwordRegex = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^\\da-zA-Z]).{8,}$".toRegex()
    return passwordRegex.matches(password)
}
