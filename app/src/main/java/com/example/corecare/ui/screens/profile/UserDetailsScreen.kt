package com.example.corecare.ui.screens.profile

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.corecare.data.UserManager
import com.example.corecare.data.models.UserProfileUpdatePayload
import com.example.corecare.network.ApiClient
import com.example.corecare.navigation.Screen
import com.example.corecare.util.AvatarHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailsScreen(
    navController: NavController,
    userId: Int,
    initialEditMode: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userManager = UserManager.getInstance(context)
    
    var isLoading by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(initialEditMode) }
    var showAvatarSelector by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteConfirmationText by remember { mutableStateOf("") }
    
    // User Data State
    var userData by remember { mutableStateOf<com.example.corecare.data.models.UserProfile?>(null) }
    
    // Edit State
    var editName by remember { mutableStateOf("") }
    var editAge by remember { mutableStateOf("") }
    var editGender by remember { mutableStateOf("") }
    var editHeight by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var editEmail by remember { mutableStateOf("") }
    var editAvatar by remember { mutableStateOf("") }
    var genderExpanded by remember { mutableStateOf(false) }
    
    // Load Data
    LaunchedEffect(Unit) {
        isLoading = true
        try {
            val response = ApiClient.apiService.getUserDetails(userId)
            if (response.status == "success") {
                userData = response.data
                userData?.let {
                    editName = it.name
                    editAge = it.age?.toString() ?: ""
                    editGender = it.gender ?: ""
                    editHeight = it.height?.toString() ?: ""
                    editPhone = it.phone ?: ""
                    editEmail = it.email ?: ""
                    editAvatar = it.avatar ?: ""
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error loading profile: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            isLoading = false
        }
    }
    
    // Avatars list
    val avatars = AvatarHelper.getAvailableAvatars()
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(Color(0xFFF5F7FF))
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 20.dp)
            ) {
                // Header
                ProfileHeader(
                    name = if (isEditing) editName else userData?.name ?: "User",
                    avatar = if (isEditing) editAvatar else userData?.avatar ?: "",
                    isEditing = isEditing,
                    onAvatarClick = { if (isEditing) showAvatarSelector = true }
                )
                
                Column(modifier = Modifier.padding(20.dp)) {
                    // Stats Card
                    StatsCard(
                        age = if (isEditing) editAge else userData?.age?.toString() ?: "--",
                        height = if (isEditing) editHeight else userData?.height?.toString() ?: "--",
                        gender = if (isEditing) editGender else userData?.gender ?: "--"
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Details Form
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF3D8CFF))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Personal Information",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF1C2130)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(20.dp))
                            
                            // Animated Content Transition for View/Edit mode
                            AnimatedContent(
                                targetState = isEditing,
                                transitionSpec = {
                                    if (targetState) {
                                        (slideInHorizontally { width -> width / 2 } + fadeIn()).togetherWith(
                                            slideOutHorizontally { width -> -width / 2 } + fadeOut())
                                    } else {
                                        (slideInHorizontally { width -> -width / 2 } + fadeIn()).togetherWith(
                                            slideOutHorizontally { width -> width / 2 } + fadeOut())
                                    }.using(
                                        SizeTransform(clip = false)
                                    )
                                },
                                label = "ProfileTransition"
                            ) { editing ->
                                if (editing) {
                                    Column {
                                        OutlinedTextField(
                                            value = editName,
                                            onValueChange = { 
                                                if (it.length <= 20) editName = it
                                            },
                                            label = { Text("Name") },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            leadingIcon = { Icon(Icons.Default.Person, null, tint = Color(0xFF3D8CFF)) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color(0xFF3D8CFF),
                                                unfocusedBorderColor = Color(0xFFE0E0E0)
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            OutlinedTextField(
                                                value = editAge,
                                                onValueChange = { 
                                                    if (it.length <= 3 && it.all { char -> char.isDigit() }) editAge = it
                                                },
                                                label = { Text("Age") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            ExposedDropdownMenuBox(
                                                expanded = genderExpanded,
                                                onExpandedChange = { genderExpanded = !genderExpanded },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                OutlinedTextField(
                                                    value = editGender,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    label = { Text("Gender") },
                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                                                    modifier = Modifier.menuAnchor(),
                                                    shape = RoundedCornerShape(16.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = Color(0xFF3D8CFF),
                                                        unfocusedBorderColor = Color(0xFFE0E0E0)
                                                    )
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = genderExpanded,
                                                    onDismissRequest = { genderExpanded = false },
                                                    modifier = Modifier.background(Color.White)
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text("Male") },
                                                        onClick = {
                                                            editGender = "Male"
                                                            genderExpanded = false
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Female") },
                                                        onClick = {
                                                            editGender = "Female"
                                                            genderExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        OutlinedTextField(
                                            value = editHeight,
                                            onValueChange = { 
                                                if (it.length <= 5 && (it.isEmpty() || it.toDoubleOrNull() != null || it.endsWith("."))) editHeight = it
                                            },
                                            label = { Text("Height (cm)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            leadingIcon = { Icon(Icons.Default.FitnessCenter, null, tint = Color(0xFF3D8CFF)) }
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        OutlinedTextField(
                                            value = editPhone,
                                            onValueChange = { editPhone = it },
                                            label = { Text("Phone Number") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            leadingIcon = { Icon(Icons.Default.Phone, null, tint = Color(0xFF3D8CFF)) }
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        OutlinedTextField(
                                            value = editEmail,
                                            onValueChange = { editEmail = it },
                                            label = { Text("Email Address") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            leadingIcon = { Icon(Icons.Default.Email, null, tint = Color(0xFF3D8CFF)) }
                                        )
                                    }
                                } else {
                                    Column {
                                        DetailRow("Full Name", userData?.name ?: "--", Icons.Default.Person)
                                        DetailRow("Age", userData?.age?.toString() ?: "--", Icons.Default.DateRange)
                                        DetailRow("Gender", userData?.gender ?: "--", Icons.Default.AccountCircle)
                                        DetailRow("Height", "${userData?.height ?: "--"} cm", Icons.Default.FitnessCenter)
                                        DetailRow("Phone", userData?.phone ?: "--", Icons.Default.Phone)
                                        DetailRow("Email", userData?.email ?: "--", Icons.Default.Email)
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(30.dp))
                    
                    // Animated Bouncy Save/Edit Button
                    val buttonScale by animateFloatAsState(
                        targetValue = if (isLoading) 0.95f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "buttonScale"
                    )

                    Button(
                        onClick = {
                            if (isEditing) {
                                // Validate email before saving
                                if (editEmail.isNotBlank() && !isValidEmail(editEmail)) {
                                    Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                // Validate required fields
                                if (editName.isBlank()) {
                                    Toast.makeText(context, "Name is required", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                if (editName.length > 20) {
                                    Toast.makeText(context, "Name is too long (max 20 characters)", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                // Name should only have alphabets
                                if (!editName.all { it.isLetter() || it.isWhitespace() }) {
                                    Toast.makeText(context, "Name should only contain alphabets", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                val ageInt = editAge.toIntOrNull()
                                if (ageInt == null || ageInt < 1 || ageInt > 120) {
                                    Toast.makeText(context, "Please enter a valid age (1-120)", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                val heightDouble = editHeight.toDoubleOrNull()
                                if (heightDouble == null || heightDouble < 50 || heightDouble > 250) {
                                    Toast.makeText(context, "Please enter a valid height (50-250 cm)", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                // Phone number validation
                                if (editPhone.isNotBlank() && !editPhone.matches("^[6-9][0-9]{9}\$".toRegex())) {
                                    Toast.makeText(context, "Phone number must start with 6-9 and be 10 digits", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                // Save Changes
                                scope.launch {
                                    isLoading = true
                                    try {
                                        android.util.Log.d("UserDetails", "Saving profile for userId: $userId")
                                        android.util.Log.d("UserDetails", "Data: name=$editName, age=$editAge, gender=$editGender, height=$editHeight")
                                        
                                        val updateData = UserProfileUpdatePayload(
                                            userId = userId,
                                            name = editName,
                                            age = (editAge.toIntOrNull() ?: 0),
                                            sex = editGender,
                                            height = (editHeight.toDoubleOrNull() ?: 0.0),
                                            phone = editPhone,
                                            email = editEmail,
                                            profilePicture = editAvatar
                                        )
                                        
                                        android.util.Log.d("UserDetails", "Sending update request: $updateData")
                                        val response = ApiClient.apiService.updateUserProfile(updateData)
                                        
                                        android.util.Log.d("UserDetails", "Response status: ${response.status}, message: ${response.message}")
                                        
                                        if (response.status == "success") {
                                            isEditing = false
                                            // Refresh data
                                            userData = com.example.corecare.data.models.UserProfile(
                                                userId = userId,
                                                name = editName,
                                                age = editAge.toIntOrNull(),
                                                gender = editGender,
                                                height = editHeight.toDoubleOrNull(),
                                                phone = editPhone,
                                                email = editEmail,
                                                avatar = editAvatar
                                            )
                                            android.util.Log.i("UserDetails", "Profile updated successfully in database")
                                            Toast.makeText(context, "Profile updated!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            android.util.Log.e("UserDetails", "Update failed: ${response.message}")
                                            Toast.makeText(context, "Update failed: ${response.message}", Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: retrofit2.HttpException) {
                                        android.util.Log.e("UserDetails", "HTTP error updating profile: ${e.code()}", e)
                                        Toast.makeText(context, "Server error (${e.code()}): ${e.message()}", Toast.LENGTH_LONG).show()
                                    } catch (e: java.net.UnknownHostException) {
                                        android.util.Log.e("UserDetails", "Network error - cannot reach server", e)
                                        Toast.makeText(context, "Cannot connect to server. Check your network.", Toast.LENGTH_LONG).show()
                                    } catch (e: Exception) {
                                        android.util.Log.e("UserDetails", "Unexpected error updating profile", e)
                                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            } else {
                                isEditing = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3D8CFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .scale(buttonScale),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (isEditing) "Save Changes" else "Edit Profile", fontWeight = FontWeight.Bold)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Logout Button
                    Button(
                        onClick = {
                            navController.navigate(Screen.Logout.route)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF44336).copy(alpha = 0.9f) // Red color for logout
                        ),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Logout", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Delete Account Button
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.Red
                        ),
                        border = BorderStroke(1.5.dp, Color.Red.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Delete Account", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        
        
        // Avatar Selector Sheet
        if (showAvatarSelector) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { showAvatarSelector = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Choose Avatar", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(16.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.height(300.dp)
                        ) {
                            items(avatars) { avatar ->
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(if (editAvatar == avatar) Color(0xFF3D8CFF) else Color.Gray.copy(0.1f))
                                        .clickable {
                                            editAvatar = avatar
                                            showAvatarSelector = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val drawableId = AvatarHelper.getAvatarDrawable(context, avatar)
                                    if (drawableId != 0) {
                                        Image(
                                            painter = painterResource(id = drawableId),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // Delete Confirmation Dialog
        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Delete Account") },
                text = {
                    Column {
                        Text("This action cannot be undone. Type 'DELETE' to confirm.")
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = deleteConfirmationText,
                            onValueChange = { deleteConfirmationText = it },
                            placeholder = { Text("Type DELETE") }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (deleteConfirmationText == "DELETE") {
                                scope.launch {
                                    isLoading = true
                                    try {
                                        val response = ApiClient.apiService.deleteAccount(userId)
                                        if (response.status == "success") {
                                            userManager.logout()
                                            navController.navigate(Screen.Content.route) {
                                                popUpTo(0) { inclusive = true }
                                            }
                                        } else {
                                            Toast.makeText(context, "Delete failed: ${response.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isLoading = false
                                        showDeleteConfirm = false
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        enabled = deleteConfirmationText == "DELETE"
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun ProfileHeader(
    name: String,
    avatar: String,
    isEditing: Boolean,
    onAvatarClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .shadow(10.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF3D8CFF), Color(0xFF526EFA))
                )
            )
    ) {
        // Decorative blobs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = 120.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.1f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = 80.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.1f, size.height * 0.8f)
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .shadow(12.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(4.dp, Color.White.copy(0.3f), CircleShape)
                    .clickable(enabled = isEditing, onClick = onAvatarClick),
                contentAlignment = Alignment.Center
            ) {
                val drawableId = AvatarHelper.getAvatarDrawable(context, avatar)
                if (drawableId != 0) {
                    Image(
                        painter = painterResource(id = drawableId),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = Color(0xFF3D8CFF),
                        modifier = Modifier.size(50.dp)
                    )
                }
                if (isEditing) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(28.dp),
                        shape = CircleShape,
                        color = Color(0xFF2E7BFF),
                        shadowElevation = 4.dp,
                        border = BorderStroke(2.dp, Color.White)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = name,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
            Text(
                text = "Health Profile",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun StatsCard(age: String, height: String, gender: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = (-30).dp)
            .padding(horizontal = 4.dp)
            .shadow(10.dp, RoundedCornerShape(24.dp)),
        color = Color.White,
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem("Age", age, Icons.Default.DateRange, Color(0xFF3D8CFF))
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .width(1.dp)
                    .background(Color.Gray.copy(0.15f))
            )
            StatItem("Height", height, Icons.Default.FitnessCenter, Color(0xFFFF5252))
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .width(1.dp)
                    .background(Color.Gray.copy(0.15f))
            )
            StatItem("Sex", gender, Icons.Default.Person, Color(0xFFAF52DE))
        }
    }
}

@Composable
fun StatItem(label: String, value: String, icon: ImageVector, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = color.copy(0.1f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color(0xFF1C2130))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B7891), letterSpacing = 0.4.sp)
    }
}

@Composable
fun DetailRow(label: String, value: String, icon: ImageVector) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF3D8CFF).copy(0.05f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = Color(0xFF3D8CFF), modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontSize = 12.sp, color = Color(0xFF6B7891), fontWeight = FontWeight.Medium)
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1C2130))
            }
        }
        HorizontalDivider(color = Color(0xFFF1F4F8), thickness = 1.dp)
    }
}

// Email validation helper
private fun isValidEmail(email: String): Boolean {
    if (email.isBlank()) return false
    val allowedDomains = listOf("gmail.com", "yahoo.com", "email.com", "saveetha.com")
    val emailRegex = "^[A-Z0-9a-z._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
    if (!emailRegex.matches(email)) return false
    
    val domain = email.substringAfterLast("@").lowercase()
    return allowedDomains.contains(domain)
}
