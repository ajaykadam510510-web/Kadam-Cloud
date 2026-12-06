package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamLinkBlue
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamStorageGreen
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.ui.theme.KadamWarningAmber
import com.example.ui.theme.KadamWarningContainer
import com.example.ui.theme.KadamWhiteAction

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.kadam_cloud_logo),
                contentDescription = "Kadam Cloud logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Kadam Cloud",
                style = MaterialTheme.typography.headlineLarge,
                color = KadamTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Encrypted private cloud storage",
                style = MaterialTheme.typography.bodyMedium,
                color = KadamTextSecondary
            )
            Spacer(modifier = Modifier.height(28.dp))
            CircularProgressIndicator(
                color = KadamRed,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun AuthScreen(
    isSupabaseConfigured: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    noticeMessage: String?,
    onClearMessages: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit
) {
    var isSignUpMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    if (isSignUpMode) {
        BackHandler {
            isSignUpMode = false
            onClearMessages()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        // Top Bar: Back arrow + Help (?) button matching screenshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    if (isSignUpMode) {
                        isSignUpMode = false
                    } else {
                        email = ""
                        password = ""
                    }
                    onClearMessages()
                },
                modifier = Modifier.testTag("auth_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }

            IconButton(
                onClick = { showHelpDialog = true },
                modifier = Modifier.testTag("auth_help_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = "Help",
                    tint = KadamTextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Kadam Cloud crimson wave & white Cloud-K emblem
            Image(
                painter = painterResource(id = R.drawable.kadam_cloud_logo),
                contentDescription = "Kadam Cloud logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = if (isSignUpMode) {
                    "Create your Kadam Cloud account"
                } else {
                    "Log in to your Kadam Cloud account"
                },
                fontSize = 22.sp,
                fontWeight = FontWeight.Normal,
                color = KadamTextPrimary,
                textAlign = TextAlign.Center
            )

            if (!isSupabaseConfigured) {
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    color = KadamWarningContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Configuration notice",
                            tint = KadamWarningAmber
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.supabase_not_configured),
                            style = MaterialTheme.typography.bodySmall,
                            color = KadamTextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color(0xFF424246),
                focusedContainerColor = Color(0xFF1B1B1D),
                unfocusedContainerColor = Color(0xFF1E1E20),
                focusedTextColor = KadamTextPrimary,
                unfocusedTextColor = KadamTextPrimary,
                cursorColor = Color.White
            )

            if (isSignUpMode) {
                Text(
                    text = "Full name",
                    fontSize = 15.sp,
                    color = KadamTextPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_fullname_input")
                )
                Spacer(modifier = Modifier.height(18.dp))
            }

            Text(
                text = "Email address",
                fontSize = 15.sp,
                color = KadamTextPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(8.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_email_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Password",
                fontSize = 15.sp,
                color = KadamTextPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    if (password.isNotEmpty()) {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle password visibility",
                                tint = KadamTextSecondary
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(8.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_password_input")
            )

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = KadamRed.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFFF8A96),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!noticeMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = KadamStorageGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = noticeMessage,
                        color = Color(0xFF81E6A2),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Primary White Action Button matching screenshot
            Button(
                onClick = {
                    if (isSignUpMode) {
                        onSignUp(fullName, email, password)
                    } else {
                        onSignIn(email, password)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KadamWhiteAction,
                    contentColor = KadamOnWhiteAction,
                    disabledContainerColor = KadamWhiteAction.copy(alpha = 0.6f),
                    disabledContentColor = KadamOnWhiteAction
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("auth_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = KadamOnWhiteAction,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = if (isSignUpMode) "Sign up" else "Log in",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!isSignUpMode) {
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = "Forgot password?",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = KadamTextPrimary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable { showForgotDialog = true }
                        .padding(vertical = 4.dp)
                        .testTag("auth_forgot_password")
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                Text(
                    text = if (isSignUpMode) {
                        "Already have a Kadam Cloud account? "
                    } else {
                        "Don’t have a Kadam Cloud account? "
                    },
                    fontSize = 14.5.sp,
                    color = Color(0xFFD4D4D8)
                )
                Text(
                    text = if (isSignUpMode) "Log in" else "Sign up",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = KadamLinkBlue,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable {
                            isSignUpMode = !isSignUpMode
                            onClearMessages()
                        }
                        .padding(vertical = 4.dp)
                        .testTag("auth_toggle_mode")
                )
            }
        }
    }

    if (showForgotDialog) {
        var resetEmail by remember(email) { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Reset password", color = KadamTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your Kadam Cloud account email to receive a password reset link.",
                        color = KadamTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KadamRed,
                            unfocusedBorderColor = KadamDivider,
                            focusedTextColor = KadamTextPrimary,
                            unfocusedTextColor = KadamTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotDialog = false
                        onSendPasswordReset(resetEmail)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
                ) {
                    Text("Send link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel", color = KadamTextSecondary)
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Kadam Cloud Account Help", color = KadamTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "• Sign in with your registered email and password, or tap Sign up to create a free 20 GB Kadam Cloud account.",
                        color = KadamTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• All files, folders, and metadata are isolated to your account using Supabase Row-Level Security and expiring signed URLs.",
                        color = KadamTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Close", color = KadamRed)
                }
            }
        )
    }
}
