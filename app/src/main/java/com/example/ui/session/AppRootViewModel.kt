package com.example.ui.session

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.network.ConnectivityObserver
import com.example.data.auth.AuthRepository
import com.example.data.local.EnWanPreferences
import com.example.data.repository.SyncRepository
import com.google.firebase.auth.FirebaseUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface OnboardingCheckState {
    data object Checking : OnboardingCheckState
    data object NeedsOnboarding : OnboardingCheckState
    data object Completed : OnboardingCheckState
    data class Error(val message: String) : OnboardingCheckState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AppRootViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val preferences: EnWanPreferences
) : ViewModel() {

    private val _manualRetryTick = MutableStateFlow(0)
    private val _onboardingState = MutableStateFlow<OnboardingCheckState>(OnboardingCheckState.Checking)
    val onboardingState: StateFlow<OnboardingCheckState> = _onboardingState

    val currentUser: StateFlow<FirebaseUser?> = authRepository.observeAuthState()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = authRepository.currentUser
        )

    val isConnected: StateFlow<Boolean> = combine(
        connectivityObserver.isConnected,
        _manualRetryTick
    ) { connected, _ ->
        connected || connectivityObserver.isCurrentlyConnected()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = connectivityObserver.isCurrentlyConnected()
    )

    val midSetProtectionActive: StateFlow<Boolean> = preferences.preferences
        .let { flow ->
            MutableStateFlow(false).also { target ->
                viewModelScope.launch {
                    flow.collect { target.value = it.midSetProtectionActive }
                }
            }
        }

    val pendingSyncCount: StateFlow<Int> = currentUser.flatMapLatest { user ->
        if (user == null) flowOf(0) else syncRepository.observePendingSyncCount(user.uid)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = 0
    )

    fun refreshConnectivity() {
        _manualRetryTick.value++
    }

    fun checkOnboardingForUser(uid: String) {
        viewModelScope.launch {
            _onboardingState.value = OnboardingCheckState.Checking
            syncRepository.checkOnboardingAndHydrate(uid).fold(
                onSuccess = { completed ->
                    _onboardingState.value = if (completed) {
                        OnboardingCheckState.Completed
                    } else {
                        OnboardingCheckState.NeedsOnboarding
                    }
                },
                onFailure = { error ->
                    _onboardingState.value = OnboardingCheckState.Error(
                        error.localizedMessage ?: "No pudimos verificar tu perfil en Firestore."
                    )
                }
            )
        }
    }

    fun markOnboardingCompletedLocally() {
        _onboardingState.value = OnboardingCheckState.Completed
    }

    fun onNetworkReconnected() {
        val uid = currentUser.value?.uid ?: return
        viewModelScope.launch {
            syncRepository.syncPendingToCloud(uid)
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            preferences.setMidSetProtection(false)
            authRepository.signOut(context)
        }
    }
}
