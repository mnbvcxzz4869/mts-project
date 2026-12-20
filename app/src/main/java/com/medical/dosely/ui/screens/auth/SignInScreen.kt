package com.medical.dosely.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyLogoCircle
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme

@Composable
fun SignInScreen(
    viewModel: SignInViewModel,
    onSignUpClick: () -> Unit,
    onSignInSuccess: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) onSignInSuccess()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DoselyColors.Secondary)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
    ) {
        val minCardHeight = (maxHeight - 200.dp).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 200.dp)
                    .heightIn(min = minCardHeight)
                    .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                    .background(DoselyColors.Neutral)
                    .padding(horizontal = 24.dp)
                    .padding(top = 84.dp, bottom = 24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Sign In",
                            style = MaterialTheme.typography.displaySmall,
                            color = DoselyColors.PrimaryText)
                        Text("Log in to your existing account",
                            color = DoselyColors.Secondary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    Column(
                        modifier = Modifier
                            .padding(vertical = 24.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Input Fields
                            DoselyTextField(
                                value = uiState.email,
                                onValueChange = viewModel::onEmailChange,
                                label = "Email",
                                placeholder = "Enter your email",
                                isError = uiState.emailError != null,
                                supportingText = uiState.emailError,
                                modifier = Modifier
                                    .fillMaxWidth()
                            )
                            DoselyTextField(
                                value = uiState.password,
                                onValueChange = viewModel::onPasswordChange,
                                label = "Password",
                                placeholder = "Enter your password",
                                isPassword = true,
                                isError = uiState.passwordError != null,
                                supportingText = uiState.passwordError,
                                modifier = Modifier
                                    .fillMaxWidth()
                            )
                        }

                        // RememberMe CheckBox & Forgot Password
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                    Checkbox(
                                        checked = uiState.rememberMe,
                                        onCheckedChange = viewModel::onRememberMeChange,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = DoselyColors.Secondary,
                                            uncheckedColor = DoselyColors.PrimaryText,
                                            checkmarkColor = DoselyColors.Neutral
                                        )
                                    )
                                }

                                Text("Remember me",
                                    color = DoselyColors.PrimaryText,
                                    fontWeight = FontWeight.Light)
                            }

                            Text("Forgot password?",
                                color = DoselyColors.TertiaryDark,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable {
                                        resetEmail = uiState.email
                                        viewModel.clearResetState()
                                        showForgotDialog = true
                                    })
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        uiState.errorMessage?.let {
                            Text(
                                it,
                                color = DoselyColors.Tertiary,
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                            )
                        }

                        DoselyButton(
                            text = "SIGN IN",
                            onClick = viewModel::signIn,
                            enabled = !uiState.isLoading,
                            modifier = Modifier
                                .fillMaxWidth(),
                            type = DoselyButtonType.Secondary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text("Don't have an account?",
                        color = DoselyColors.PrimaryText,
                        fontWeight = FontWeight.Light)

                    Text("Sign Up",
                        color = DoselyColors.Tertiary,
                        fontWeight = FontWeight.Light,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable{
                                onSignUpClick()
                            })
                }
            }

            Box(
                modifier = Modifier
                    .padding(top = 130.dp)
                    .align(Alignment.TopCenter)
            ) {
                DoselyLogoCircle()
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isResetLoading) showForgotDialog = false },
            containerColor = DoselyColors.Neutral,
            title = { Text("Reset password", color = DoselyColors.PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter your account email to receive a password reset link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DoselyColors.PrimaryText
                    )
                    DoselyTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = "Email",
                        placeholder = "Enter your email",
                        isError = uiState.resetError != null,
                        supportingText = uiState.resetError,
                        modifier = Modifier.fillMaxWidth()
                    )
                    uiState.resetMessage?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = DoselyColors.PingDark, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isResetLoading,
                    onClick = { viewModel.sendPasswordReset(resetEmail) }
                ) {
                    Text(
                        if (uiState.isResetLoading) "Sending..." else "Send Link",
                        color = DoselyColors.PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isResetLoading,
                    onClick = { showForgotDialog = false }
                ) {
                    Text("Close", color = DoselyColors.PrimaryText)
                }
            }
        )
    }
}


@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SignInScreenPreview() {
    DoselyTheme {
        SignInScreen(
            viewModel = SignInViewModel(),
            onSignUpClick = {},
            onSignInSuccess = {}
        )
    }
}