package com.denchic45.template.features.auth

import androidx.lifecycle.ViewModel
import com.denchic45.template.api.profile.model.LoginRequest
import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.LoadingMode
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.core.presentation.validator.Operator
import com.denchic45.template.core.presentation.validator.compositeValidator
import com.denchic45.template.core.presentation.validator.isEmail
import com.denchic45.template.core.ui.navigation.Register
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.service.AuthService
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.auth_email_error_empty
import com.denchic45.template.resources.auth_email_error_invalid
import com.denchic45.template.resources.auth_password_error_empty
import com.denchic45.template.resources.auth_password_error_short
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthUiState(
    val input: AuthInput = AuthInput(),
    val isPasswordVisible: Boolean = false,
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val isLoading: Boolean = false
)

data class AuthInput(
    val email: String = "",
    val password: String = ""
)

class AuthViewModel(
    private val authService: AuthService,
    private val errorHandler: ErrorHandler,
    private val router: Router
) : ViewModel(), ErrorHandler by errorHandler {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val formValidator = compositeValidator {
        value(
            provider = { _uiState.value.input.email.trim() },
            operator = Operator.all()
        ) {
            onResult { isValid ->
                if (isValid) {
                    _uiState.update { it.copy(emailError = null) }
                }
            }
            check({ it.isNotBlank() }) { isValid ->
                if (!isValid) {
                    _uiState.update { it.copy(emailError = UiText.Resource(Res.string.auth_email_error_empty)) }
                }
            }
            check({ it.isEmail() }) { isValid ->
                if (!isValid) {
                    _uiState.update { it.copy(emailError = UiText.Resource(Res.string.auth_email_error_invalid)) }
                }
            }
        }

        value(
            provider = { _uiState.value.input.password },
            operator = Operator.all()
        ) {
            onResult { isValid ->
                if (isValid) {
                    _uiState.update { it.copy(passwordError = null) }
                }
            }
            check({ it.isNotBlank() }) { isValid ->
                if (!isValid) {
                    _uiState.update { it.copy(passwordError = UiText.Resource(Res.string.auth_password_error_empty)) }
                }
            }
            check({ it.length >= 6 }) { isValid ->
                if (!isValid) {
                    _uiState.update { it.copy(passwordError = UiText.Resource(Res.string.auth_password_error_short)) }
                }
            }
        }
    }

    fun onEmailChange(email: String) {
        _uiState.update {
            it.copy(
                input = it.input.copy(email = email),
                emailError = null
            )
        }
    }

    fun onPasswordChange(password: String) {
        _uiState.update {
            it.copy(
                input = it.input.copy(password = password),
                passwordError = null
            )
        }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onRegisterClick() {
        router.push(Register)
    }

    fun onLoginClick() {
        formValidator.onValid {
            val input = _uiState.value.input
            launchSafe(loadingMode = LoadingMode.None) {
                _uiState.update { it.copy(isLoading = true) }
                val result = authService.login(
                    LoginRequest(
                        email = input.email.trim(),
                        password = input.password
                    )
                )
                _uiState.update { it.copy(isLoading = false) }
                result
            }
        }
    }
}
