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
import androidx.compose.foundation.layout.height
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
fun SignUpScreen(
    viewModel: SignUpViewModel,
    onSignInClick: () -> Unit,
    onSignUpSuccess: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showTerms by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) onSignUpSuccess()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DoselyColors.Primary)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
    ) {
        val minCardHeight = (maxHeight - 200.dp).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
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
                    .padding(top = 80.dp, bottom = 20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Register",
                            style = MaterialTheme.typography.displaySmall,
                            color = DoselyColors.PrimaryText)
                        Text("Register a new account",
                            color = DoselyColors.Secondary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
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
                            value = uiState.username,
                            onValueChange = viewModel::onUsernameChange,
                            label = "Username",
                            placeholder = "Enter your username",
                            isError = uiState.usernameError != null,
                            supportingText = uiState.usernameError,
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
                        DoselyTextField(
                            value = uiState.confirmPassword,
                            onValueChange = viewModel::onConfirmPasswordChange,
                            label = "Confirm Password",
                            placeholder = "Please re-enter your password",
                            isPassword = true,
                            isError = uiState.confirmPasswordError != null,
                            supportingText = uiState.confirmPasswordError,
                            modifier = Modifier
                                .fillMaxWidth()
                        )

                        // Terms CheckBox
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                    Checkbox(
                                        checked = uiState.agreedToTerms,
                                        onCheckedChange = viewModel::onAgreedToTermsChange,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = DoselyColors.Secondary,
                                            uncheckedColor = DoselyColors.PrimaryText,
                                            checkmarkColor = (DoselyColors.Neutral)
                                        )
                                    )
                                }

                                Text("I agree to",
                                    color = DoselyColors.PrimaryText,
                                    fontWeight = FontWeight.Light)

                                Text("Terms and Conditions",
                                    color = DoselyColors.Tertiary,
                                    fontWeight = FontWeight.Light,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier
                                        .clickable{
                                            showTerms = true
                                        })
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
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
                            text = "SIGN UP",
                            onClick = viewModel::signUp,
                            enabled = !uiState.isLoading,
                            modifier = Modifier
                                .fillMaxWidth(),
                            type = DoselyButtonType.Primary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text("Already have an account? ",
                        color = DoselyColors.PrimaryText,
                        fontWeight = FontWeight.Light)

                    Text("Sign In",
                        color = DoselyColors.Tertiary,
                        fontWeight = FontWeight.Light,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable{
                                onSignInClick()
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

    if (showTerms) {
        AlertDialog(
            onDismissRequest = { showTerms = false },
            containerColor = DoselyColors.Neutral,
            title = { Text("Terms & Medical Disclaimer", color = DoselyColors.PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Dosely helps you organize medication schedules and stock. AI label scanning and food/safety checks are informational only and can be inaccurate. Always confirm dosages and interactions with your doctor or pharmacist.",
                    color = DoselyColors.PrimaryText
                )
            },
            confirmButton = {
                TextButton(onClick = { showTerms = false }) {
                    Text("Close", color = DoselyColors.PrimaryText, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SignUpScreenPreview() {
    DoselyTheme {
        SignUpScreen(
            viewModel = SignUpViewModel(),
            onSignInClick = {},
            onSignUpSuccess = {}
        )
    }
}