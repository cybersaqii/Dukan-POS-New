package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodels.AuthState
import com.example.ui.viewmodels.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onAdminLoginTriggered: () -> Unit
) {
    val authState by viewModel.authState.collectAsState()
    val verificationMsg by viewModel.emailVerificationMessage.collectAsState()

    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var logoTapCount by remember { mutableStateOf(0) }
    var showHiddenAdminModal by remember { mutableStateOf(false) }
    var adminSecretCode by remember { mutableStateOf("") }
    var adminError by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    // Screen height for vertical centering layout
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    // Animation States for Entrance
    var isLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isLoaded = true
    }

    val logoScale by animateFloatAsState(
        targetValue = if (isLoaded) 1f else 0.8f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "logo_scale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (isLoaded) 1f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "logo_alpha"
    )

    val cardOffsetY by animateDpAsState(
        targetValue = if (isLoaded) 0.dp else 40.dp,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "card_offset_y"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (isLoaded) 1f else 0f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "card_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF3F0FF), // Soft light purple top
                        Color(0xFFF8F7FC), // Warm transition
                        Color(0xFFFFFFFF)  // Pure white bottom
                    )
                )
            )
    ) {
        // Decorative soft purple background blob in top-right corner
        Box(
            modifier = Modifier
                .size(280.dp)
                .offset(x = 100.dp, y = (-80).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            PurplePrimary.copy(alpha = 0.18f),
                            PurpleAccent.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Decorative subtle top-left ambient accent
        Box(
            modifier = Modifier
                .size(200.dp)
                .offset(x = (-80).dp, y = (-40).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            PurpleLight.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Branding Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                        this.alpha = logoAlpha
                    }
            ) {
                // Logo Header with 5-tap hidden admin gesture
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = CircleShape,
                            spotColor = PurplePrimary.copy(alpha = 0.4f),
                            ambientColor = PurplePrimary.copy(alpha = 0.2f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF7C3AED), // Vibrant purple
                                    Color(0xFF4F46E5)  // Indigo gradient
                                )
                            )
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    logoTapCount++
                                    if (logoTapCount >= 5) {
                                        logoTapCount = 0
                                        showHiddenAdminModal = true
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = "DukanPOS Logo",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Two-tone brand title: Dukan (Dark Purple) POS (Accent Light Purple)
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            style = SpanStyle(
                                color = Color(0xFF4C1D95), // Deep regal purple
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            )
                        ) {
                            append("Dukan")
                        }
                        withStyle(
                            style = SpanStyle(
                                color = Color(0xFF7C3AED), // Vibrant purple accent
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        ) {
                            append("POS")
                        }
                    },
                    fontSize = 34.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Point of Sale, Simplified",
                    fontSize = 15.sp,
                    color = TextMutedLight,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp
                )
            }

            // Main Auth Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = cardOffsetY.toPx()
                        this.alpha = cardAlpha
                    }
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = Color(0xFF6B21A8).copy(alpha = 0.12f),
                        ambientColor = Color(0xFF6B21A8).copy(alpha = 0.06f)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF3F4F6))
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Segmented Control with animated sliding background pill
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF3F4F6))
                            .padding(4.dp)
                    ) {
                        val totalWidth = maxWidth
                        val pillWidth = totalWidth / 2
                        val pillOffset by animateDpAsState(
                            targetValue = if (isSignUp) pillWidth else 0.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "tab_pill_animation"
                        )

                        // Animated Sliding White Pill
                        Box(
                            modifier = Modifier
                                .offset(x = pillOffset)
                                .width(pillWidth)
                                .fillMaxHeight()
                                .shadow(4.dp, RoundedCornerShape(11.dp))
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color.White)
                        )

                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable { isSignUp = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Sign In",
                                    fontWeight = if (!isSignUp) FontWeight.Bold else FontWeight.Medium,
                                    color = if (!isSignUp) Color(0xFF6D28D9) else Color(0xFF6B7280),
                                    fontSize = 14.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable { isSignUp = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Register Dukan",
                                    fontWeight = if (isSignUp) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSignUp) Color(0xFF6D28D9) else Color(0xFF6B7280),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    AnimatedVisibility(
                        visible = isSignUp,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            // Full Name Input
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Owner Full Name", fontSize = 14.sp) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color(0xFF7C3AED)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                textStyle = DukanInputDefaults.inputTextStyle,
                                colors = DukanInputDefaults.outlinedTextFieldColors()
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Shop Name Input
                            OutlinedTextField(
                                value = shopName,
                                onValueChange = { shopName = it },
                                label = { Text("Shop / Dukan Name", fontSize = 14.sp) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Storefront,
                                        contentDescription = null,
                                        tint = Color(0xFF7C3AED)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                textStyle = DukanInputDefaults.inputTextStyle,
                                colors = DukanInputDefaults.outlinedTextFieldColors()
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Phone Number Input
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Mobile Number (03xx...)", fontSize = 14.sp) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = Color(0xFF7C3AED)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                textStyle = DukanInputDefaults.inputTextStyle,
                                colors = DukanInputDefaults.outlinedTextFieldColors()
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    // Email Input
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address", fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = Color(0xFF7C3AED)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Password Input
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password", fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = Color(0xFF7C3AED)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = Color(0xFF9CA3AF)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = DukanInputDefaults.inputTextStyle,
                        colors = DukanInputDefaults.outlinedTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Error Message Banner
                    if (authState is AuthState.Error) {
                        Surface(
                            color = DangerRedLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Text(
                                text = (authState as AuthState.Error).message,
                                color = DangerRed,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Verification Banner
                    verificationMsg?.let { msg ->
                        Surface(
                            color = SuccessGreenLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg,
                                    color = SuccessGreen,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Medium
                                )
                                TextButton(
                                    onClick = { viewModel.resendVerification() },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("Resend Verification Email", color = Color(0xFF7C3AED), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Primary Submit Button with Purple-Indigo Gradient
                    val buttonInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    val isButtonPressed by buttonInteractionSource.collectIsPressedAsState()
                    val buttonScale by animateFloatAsState(
                        targetValue = if (isButtonPressed) 0.96f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "button_scale"
                    )

                    Button(
                        onClick = {
                            if (isSignUp) {
                                viewModel.signUp(email, password, name, shopName, phone)
                            } else {
                                viewModel.login(email, password)
                            }
                        },
                        interactionSource = buttonInteractionSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .graphicsLayer {
                                scaleX = buttonScale
                                scaleY = buttonScale
                            }
                            .shadow(
                                elevation = if (isButtonPressed) 4.dp else 8.dp,
                                shape = RoundedCornerShape(14.dp),
                                spotColor = Color(0xFF7C3AED).copy(alpha = 0.4f),
                                ambientColor = Color(0xFF7C3AED).copy(alpha = 0.2f)
                            )
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF7C3AED), // Purple
                                        Color(0xFF4F46E5)  // Indigo
                                    )
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(0.dp),
                        enabled = authState !is AuthState.Loading
                    ) {
                        if (authState is AuthState.Loading) {
                            PulsingLogoLoader(size = 32.dp, color = Color.White.copy(alpha = 0.3f))
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isSignUp) "Create Dukan Account" else "Sign In To DukanPOS",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.3.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Footer Section with Free 3-Day Trial Badge
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Surface(
                    color = Color(0xFFECFDF5), // Light mint green
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA7F3D0))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Free 3-Day Trial Included",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF047857)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Powered by DukanPOS Platform",
                    fontSize = 12.sp,
                    color = TextMutedLight,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Hidden Super Admin Dialog (triggered by 5 taps on the logo)
        if (showHiddenAdminModal) {
            var adminEmail by remember { mutableStateOf("") }
            var adminPassword by remember { mutableStateOf("") }

            AlertDialog(
                onDismissRequest = { showHiddenAdminModal = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color(0xFF7C3AED))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Super Admin Portal", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column {
                        Text(
                            text = "Enter super admin credentials to proceed.",
                            fontSize = 13.sp,
                            color = TextMutedLight
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = adminEmail,
                            onValueChange = { adminEmail = it },
                            label = { Text("Admin Email") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = DukanInputDefaults.inputTextStyle,
                            colors = DukanInputDefaults.outlinedTextFieldColors()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = adminPassword,
                            onValueChange = { adminPassword = it },
                            label = { Text("Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = DukanInputDefaults.inputTextStyle,
                            colors = DukanInputDefaults.outlinedTextFieldColors()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = adminSecretCode,
                            onValueChange = { adminSecretCode = it },
                            label = { Text("Security Passcode") },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = DukanInputDefaults.inputTextStyle,
                            colors = DukanInputDefaults.outlinedTextFieldColors()
                        )

                        adminError?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(err, color = DangerRed, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (adminEmail.isNotBlank() && adminPassword.isNotBlank()) {
                                showHiddenAdminModal = false
                                viewModel.login(adminEmail.trim(), adminPassword.trim())
                                onAdminLoginTriggered()
                            } else {
                                adminError = "Please enter valid Super Admin credentials"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                    ) {
                        Text("Sign In As Super Admin")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showHiddenAdminModal = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}


@Composable
private fun ButtonDefaults.outlinedToolBarBorderDef() = androidx.compose.foundation.BorderStroke(1.dp, PurplePrimary)
