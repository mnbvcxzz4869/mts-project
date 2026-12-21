package com.medical.dosely.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medical.dosely.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignUpUiState(
    val email : String = "",
    val username : String = "",
    val password : String = "",
    val confirmPassword : String = "",
    val agreedToTerms : Boolean = false,
    val isLoading : Boolean = false,
    val emailError: String ? = null,
    val usernameError : String ? = null,
    val passwordError : String ? = null,
    val confirmPasswordError : String ? = null,
    val errorMessage : String? = null,
    val isSuccess : Boolean = false
)

class SignUpViewModel (private val repository: AuthRepository = AuthRepository()): ViewModel() {
    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState

    fun onEmailChange(value : String) = _uiState.update { it.copy(email = value, emailError = null, errorMessage = null) }
    fun onUsernameChange(value : String) = _uiState.update { it.copy(username = value, usernameError = null, errorMessage = null) }
    fun onPasswordChange(value : String) = _uiState.update { it.copy(password = value, passwordError = null, errorMessage = null) }
    fun onConfirmPasswordChange(value : String) = _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, errorMessage = null) }
    fun onAgreedToTermsChange(value : Boolean) = _uiState.update { it.copy(agreedToTerms = value, errorMessage = null) }

    fun signUp() {
        if (_uiState.value.isLoading) return
        val state = _uiState.value

        // check input locally
        val emailError = when {
            state.email.isBlank() -> "Email is required"
            !Patterns.EMAIL_ADDRESS.matcher(state.email).matches() -> "Enter a valid email"
            else -> null
        }

        val usernameError = if (state.username.isBlank()) {
            "Username is required"
        } else null

        val passwordError = when {
            state.password.isBlank() -> "Password is required"
            state.password.length < 6 -> "Password must be at least 6 characters"
            else -> null
        }

        val confirmPasswordError = when {
            state.confirmPassword.isBlank() -> "Please re-enter you password"
            state.confirmPassword != state.password -> "Passwords don't match"
            else -> null
        }

        val termsError = if (!state.agreedToTerms) {
            "You must agree to the Terms and Conditions"
        } else null

        val hasError = emailError != null || usernameError != null || passwordError != null || confirmPasswordError != null || termsError != null


        // changes error state
        if (hasError) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    usernameError = usernameError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                    errorMessage = termsError)
            }
            return
        }

        _uiState.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            repository.signUp(state.email, state.username, state.password)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSuccess = true
                        )
                    }
                }

                .onFailure { e ->
                    val msg = e.message.orEmpty()
                    _uiState.update {
                        when {
                            msg.contains("already registered", ignoreCase = true) ->
                                it.copy(
                                    isLoading = false,
                                    emailError = "This email is already registered"
                                )

                            msg.contains("Password should", ignoreCase = true) ->
                                it.copy(
                                    isLoading = false,
                                    passwordError = "Password is too weak"
                                )

                            else ->
                                it.copy(
                                    isLoading = false,
                                    errorMessage = "Sign up failed. Check your connection and try again."
                                )
                        }
                    }
                }
        }
    }
}