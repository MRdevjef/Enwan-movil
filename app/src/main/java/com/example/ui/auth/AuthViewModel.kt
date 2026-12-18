package com.example.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthRepository
import com.example.data.auth.GoogleAuthOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var attemptedSilent = false

    fun tryAutoSignInIfNeeded(context: Context) {
        if (attemptedSilent) return
        attemptedSilent = true
        viewModelScope.launch {
            authRepository.attemptSilentAutoSignIn(context)
        }
    }

    fun onGoogleSignInClick(context: Context) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val outcome = authRepository.signInWithGoogle(context)) {
                is GoogleAuthOutcome.Success -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = null) }
                }
                is GoogleAuthOutcome.Cancelled -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = "Inicio cancelado. Toca Continuar con Google cuando estés listo."
                        )
                    }
                }
                is GoogleAuthOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = outcome.message
                        )
                    }
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }
}
