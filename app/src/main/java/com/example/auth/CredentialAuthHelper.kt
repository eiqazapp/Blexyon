package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class AuthFailureCode {
    INVALID_CREDENTIALS,
    EMAIL_ALREADY_IN_USE,
    WEAK_PASSWORD,
    INVALID_EMAIL,
    TOO_MANY_REQUESTS,
    NETWORK_ERROR,
    OTHER
}

data class AuthFailure(
    val code: AuthFailureCode,
    val fallbackMessage: String? = null
)

object CredentialAuthHelper {
    private const val TAG = "Auth"

    private fun mapAuthFailure(error: Throwable): AuthFailure {
        if (error is FirebaseNetworkException) {
            return AuthFailure(AuthFailureCode.NETWORK_ERROR, error.localizedMessage)
        }
        if (error is FirebaseTooManyRequestsException) {
            return AuthFailure(AuthFailureCode.TOO_MANY_REQUESTS, error.localizedMessage)
        }
        if (error is FirebaseAuthException) {
            val code = when (error.errorCode) {
                "ERROR_INVALID_CREDENTIAL",
                "ERROR_WRONG_PASSWORD",
                "ERROR_USER_NOT_FOUND",
                "INVALID_LOGIN_CREDENTIALS" -> AuthFailureCode.INVALID_CREDENTIALS
                "ERROR_EMAIL_ALREADY_IN_USE" -> AuthFailureCode.EMAIL_ALREADY_IN_USE
                "ERROR_WEAK_PASSWORD" -> AuthFailureCode.WEAK_PASSWORD
                "ERROR_INVALID_EMAIL" -> AuthFailureCode.INVALID_EMAIL
                "ERROR_TOO_MANY_REQUESTS" -> AuthFailureCode.TOO_MANY_REQUESTS
                "ERROR_NETWORK_REQUEST_FAILED" -> AuthFailureCode.NETWORK_ERROR
                else -> AuthFailureCode.OTHER
            }
            return AuthFailure(code, error.localizedMessage)
        }
        return AuthFailure(AuthFailureCode.OTHER, error.localizedMessage)
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val activityContext = (context as? Activity) ?: context
                val cred = credentialManager.getCredential(activityContext, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Sign-in failed")
            }
        }
    }

    fun signInWithEmail(
        email: String,
        password: String,
        languageCode: String,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (AuthFailure) -> Unit
    ) {
        val cleanEmail = email.trim()
        scope.launch {
            try {
                Firebase.auth.setLanguageCode(languageCode)
                Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Email sign-in failed: ${e.message}")
                onAuthError(mapAuthFailure(e))
            }
        }
    }

    fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
        languageCode: String,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (AuthFailure) -> Unit
    ) {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(80)
        scope.launch {
            try {
                Firebase.auth.setLanguageCode(languageCode)
                val result = Firebase.auth
                    .createUserWithEmailAndPassword(cleanEmail, password)
                    .await()
                val user = result.user
                if (user != null && cleanName.isNotBlank()) {
                    runCatching {
                        user.updateProfile(
                            userProfileChangeRequest { this.displayName = cleanName }
                        ).await()
                    }
                }
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Email sign-up failed: ${e.message}")
                onAuthError(mapAuthFailure(e))
            }
        }
    }

    fun sendPasswordReset(
        email: String,
        languageCode: String,
        scope: CoroutineScope,
        onSent: () -> Unit,
        onError: (AuthFailure) -> Unit
    ) {
        val cleanEmail = email.trim()
        scope.launch {
            try {
                Firebase.auth.setLanguageCode(languageCode)
                Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
                onSent()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Password reset failed: ${e.message}")
                onError(mapAuthFailure(e))
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}
