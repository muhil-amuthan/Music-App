package com.muhil.music.ui.screens.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.muhil.music.BuildConfig
import com.muhil.music.data.repository.AuthRepository
import com.muhil.music.data.repository.AuthResult
import com.muhil.music.domain.model.LibraryPolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoggedIn: Boolean = false,
    val verificationSent: Boolean = false,
    val verificationId: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepo: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(isLoggedIn = authRepo.currentUser != null))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val isLoggedIn: Boolean get() = authRepo.currentUser != null
    val currentUser get() = authRepo.currentUser
    val authAvailable: Boolean get() = authRepo.firebaseAuth != null
    val phoneAuthAvailable: Boolean get() = authAvailable && BuildConfig.PHONE_AUTH_ENABLED

    init {
        viewModelScope.launch {
            authRepo.authState.collect { user ->
                _uiState.update { it.copy(isLoggedIn = user != null) }
            }
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = authRepo.signInWithEmail(email, password)) {
                is AuthResult.Success -> _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                is AuthResult.Error   -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                else -> {}
            }
        }
    }

    fun register(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = authRepo.createAccount(email, password)) {
                is AuthResult.Success -> _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                is AuthResult.Error   -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                else -> {}
            }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = authRepo.resetPassword(email)) {
                is AuthResult.Error -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                else -> _uiState.update { it.copy(isLoading = false, successMessage = "Reset email sent. Check your inbox.") }
            }
        }
    }

    fun sendOtp(phoneNumber: String, activity: Activity) {
        if (!phoneAuthAvailable) {
            _uiState.update { it.copy(isLoading = false, error = "Phone sign-in is disabled. Use email and password.") }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null) }
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                viewModelScope.launch {
                    when (val result = authRepo.signInWithPhoneCredential(credential)) {
                        is AuthResult.Success -> _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                        is AuthResult.Error -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                        else -> _uiState.update { it.copy(isLoading = false) }
                    }
                }
            }
            override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Verification failed") }
            }
            override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                _uiState.update { it.copy(isLoading = false, verificationSent = true, verificationId = verificationId) }
            }
        }
        if (!LibraryPolicy.validPhone(phoneNumber)) {
            _uiState.update { it.copy(isLoading = false, error = "Enter a valid international number, e.g. +919876543210.") }
            return
        }
        val auth = authRepo.firebaseAuth ?: run {
            _uiState.update { it.copy(isLoading = false, error = "Phone sign-in is unavailable. Use email and password.") }
            return
        }
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(LibraryPolicy.normalizePhone(phoneNumber))
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        try {
            PhoneAuthProvider.verifyPhoneNumber(options)
        } catch (e: Exception) {
            _uiState.update { it.copy(isLoading = false, error = e.message ?: "Unable to send verification code.") }
        }
    }

    fun verifyOtp(verificationId: String, code: String) {
        if (!phoneAuthAvailable) {
            _uiState.update { it.copy(isLoading = false, error = "Phone sign-in is disabled. Use email and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            if (!LibraryPolicy.validOtp(verificationId, code)) {
                _uiState.update { it.copy(isLoading = false, error = "Invalid verification code. Request a new one.") }
                return@launch
            }
            val credential = PhoneAuthProvider.getCredential(verificationId, code)
            when (val result = authRepo.signInWithPhoneCredential(credential)) {
                is AuthResult.Success -> _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                is AuthResult.Error   -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                else -> {}
            }
        }
    }

    fun signOut() {
        authRepo.signOut()
        _uiState.value = AuthUiState()
    }

    fun clearError() { _uiState.update { it.copy(error = null, successMessage = null) } }
}
