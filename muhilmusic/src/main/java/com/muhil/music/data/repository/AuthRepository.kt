package com.muhil.music.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

sealed class AuthResult {
    data class Success(val user: FirebaseUser? = null) : AuthResult()
    data class Error(val message: String) : AuthResult()
    object Loading : AuthResult()
}

@Singleton
class AuthRepository @Inject constructor(@ApplicationContext context: Context) {
    // Builds without Google Services should still support the existing guest mode.
    val firebaseAuth: FirebaseAuth? =
        if (FirebaseApp.getApps(context).isEmpty()) null
        else runCatching { FirebaseAuth.getInstance() }.getOrNull()

    private val _authState = MutableStateFlow(firebaseAuth?.currentUser)
    val authState: Flow<FirebaseUser?> = _authState.asStateFlow()
    val currentUser: FirebaseUser? get() = firebaseAuth?.currentUser

    init {
        firebaseAuth?.addAuthStateListener { _authState.value = it.currentUser }
    }

    private suspend fun perform(
        action: (FirebaseAuth, CancellableContinuation<AuthResult>) -> Unit
    ): AuthResult {
        val auth = firebaseAuth ?: return AuthResult.Error("Sign-in is unavailable. Configure Firebase or use guest mode.")
        return suspendCancellableCoroutine { cont ->
            try {
                action(auth, cont)
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(AuthResult.Error(e.message ?: "Authentication failed"))
            }
        }
    }

    private fun CancellableContinuation<AuthResult>.finish(result: AuthResult) {
        if (isActive) resume(result)
    }

    suspend fun signInWithEmail(email: String, password: String): AuthResult = perform { auth, cont ->
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                cont.finish(result.user?.let { AuthResult.Success(it) } ?: AuthResult.Error("No user returned"))
            }
            .addOnFailureListener { cont.finish(AuthResult.Error(it.message ?: "Sign-in failed")) }
    }

    suspend fun createAccount(email: String, password: String): AuthResult = perform { auth, cont ->
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                result.user?.sendEmailVerification()
                cont.finish(result.user?.let { AuthResult.Success(it) } ?: AuthResult.Error("No user returned"))
            }
            .addOnFailureListener { cont.finish(AuthResult.Error(it.message ?: "Registration failed")) }
    }

    suspend fun resetPassword(email: String): AuthResult = perform { auth, cont ->
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { cont.finish(AuthResult.Success(auth.currentUser)) }
            .addOnFailureListener { cont.finish(AuthResult.Error(it.message ?: "Reset failed")) }
    }

    suspend fun signInWithPhoneCredential(credential: PhoneAuthCredential): AuthResult = perform { auth, cont ->
        auth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                cont.finish(result.user?.let { AuthResult.Success(it) } ?: AuthResult.Error("No user returned"))
            }
            .addOnFailureListener { cont.finish(AuthResult.Error(it.message ?: "Phone sign-in failed")) }
    }

    fun signOut() { firebaseAuth?.signOut() }
}
