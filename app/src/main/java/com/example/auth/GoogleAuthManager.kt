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
import com.example.ui.localization.AppStrings
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale

private const val TAG = "Auth"
private val anonymousSessionMutex = Mutex()

enum class AuthErrorKind {
    ANONYMOUS_DISABLED,
    NETWORK,
    RATE_LIMITED,
    UNKNOWN
}

class AuthDiagnosticException(
    val operation: String,
    val errorCode: String,
    val kind: AuthErrorKind,
    cause: Throwable? = null
) : Exception("Firebase Auth error [operation=$operation, code=$errorCode]", cause)

fun classifyAuthFailure(throwable: Throwable): Pair<AuthErrorKind, String> {
    val causes = generateSequence(throwable) { it.cause }.toList()
    val diagnostic = causes.filterIsInstance<AuthDiagnosticException>().firstOrNull()
    if (diagnostic != null) {
        return diagnostic.kind to diagnostic.errorCode
    }

    val authEx = causes.filterIsInstance<FirebaseAuthException>().firstOrNull()
    val authCode = authEx?.errorCode?.trim().orEmpty()
    val allMessages = causes.mapNotNull { it.message }.joinToString(" | ")

    if (authCode.equals("ERROR_ADMIN_RESTRICTED_OPERATION", ignoreCase = true) ||
        authCode.equals("ERROR_OPERATION_NOT_ALLOWED", ignoreCase = true) ||
        allMessages.contains("ADMIN_ONLY_OPERATION", ignoreCase = true) ||
        allMessages.contains("restricted to administrators only", ignoreCase = true)
    ) {
        return AuthErrorKind.ANONYMOUS_DISABLED to "ADMIN_ONLY_OPERATION"
    }

    if (causes.any {
            it is FirebaseNetworkException ||
                it is UnknownHostException ||
                it is ConnectException ||
                it is SocketTimeoutException
        } ||
        allMessages.contains("network error", ignoreCase = true) ||
        allMessages.contains("Unable to resolve host", ignoreCase = true)
    ) {
        return AuthErrorKind.NETWORK to "NETWORK_ERROR"
    }

    if (causes.any { it is FirebaseTooManyRequestsException } ||
        authCode.equals("ERROR_TOO_MANY_REQUESTS", ignoreCase = true) ||
        allMessages.contains("TOO_MANY_REQUESTS", ignoreCase = true)
    ) {
        return AuthErrorKind.RATE_LIMITED to "TOO_MANY_REQUESTS"
    }

    val resolvedCode = authCode.ifBlank {
        throwable::class.simpleName ?: "UNKNOWN_ERROR"
    }
    return AuthErrorKind.UNKNOWN to resolvedCode
}

fun friendlyAuthErrorMessage(
    throwable: Throwable,
    strings: AppStrings,
    operation: String = "signInAnonymously"
): String {
    val causes = generateSequence(throwable) { it.cause }.toList()
    val diagnostic = causes.filterIsInstance<AuthDiagnosticException>().firstOrNull()
    val opName = diagnostic?.operation ?: operation
    val (kind, errorCode) = classifyAuthFailure(throwable)
    return when (kind) {
        AuthErrorKind.ANONYMOUS_DISABLED -> strings.authErrorAnonymousDisabled
        AuthErrorKind.NETWORK -> strings.authErrorNetwork
        AuthErrorKind.RATE_LIMITED -> strings.authErrorRateLimited
        AuthErrorKind.UNKNOWN -> String.format(Locale.US, strings.authErrorGenericFormat, opName, errorCode)
    }
}

sealed interface GoogleLinkResult {
    data object Linked : GoogleLinkResult
    data object AlreadyLinked : GoogleLinkResult
    data object Cancelled : GoogleLinkResult
    data class Collision(val message: String) : GoogleLinkResult
    data class Error(val message: String) : GoogleLinkResult
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

suspend fun ensureAnonymousSession(auth: FirebaseAuth = Firebase.auth): Result<FirebaseUser> {
    return anonymousSessionMutex.withLock {
        val existing = auth.currentUser
        if (existing != null) {
            runCatching { existing.getIdToken(false).await() }
            return@withLock Result.success(existing)
        }
        try {
            val result = auth.signInAnonymously().await()
            val user = result.user ?: auth.currentUser
            if (user != null) {
                runCatching { user.getIdToken(false).await() }
                Result.success(user)
            } else {
                val diag = AuthDiagnosticException(
                    operation = "signInAnonymously",
                    errorCode = "NULL_USER",
                    kind = AuthErrorKind.UNKNOWN
                )
                Log.e(TAG, "Auth failure: operation=${diag.operation}, code=${diag.errorCode}")
                Result.failure(diag)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val (kind, code) = classifyAuthFailure(e)
            val diag = AuthDiagnosticException(
                operation = "signInAnonymously",
                errorCode = code,
                kind = kind,
                cause = e
            )
            Log.e(TAG, "Auth failure: operation=${diag.operation}, code=${diag.errorCode}")
            Result.failure(diag)
        }
    }
}

suspend fun linkAnonymousWithGoogleAccount(
    context: Context,
    credentialManager: CredentialManager
): GoogleLinkResult {
    val user = Firebase.auth.currentUser
        ?: return GoogleLinkResult.Error("No active session")
    if (!user.isAnonymous) {
        return GoogleLinkResult.AlreadyLinked
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        return GoogleLinkResult.Error("Google Sign-In configuration missing")
    }
    val activity = context as? Activity
        ?: return GoogleLinkResult.Error("Unable to launch Google Sign-In from current context")

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            val authCred = GoogleAuthProvider.getCredential(token, null)
            user.linkWithCredential(authCred).await()
            runCatching { Firebase.auth.currentUser?.getIdToken(true)?.await() }
            GoogleLinkResult.Linked
        } else {
            GoogleLinkResult.Error("Unexpected credential type")
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google account link cancelled")
        GoogleLinkResult.Cancelled
    } catch (e: FirebaseAuthUserCollisionException) {
        Log.w(TAG, "Auth failure: operation=linkWithCredential, code=CREDENTIAL_ALREADY_IN_USE")
        GoogleLinkResult.Collision(e.localizedMessage ?: "Account already linked to another user")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val (_, code) = classifyAuthFailure(e)
        Log.e(TAG, "Auth failure: operation=linkWithCredential, code=$code")
        GoogleLinkResult.Error("[$code] ${e.localizedMessage ?: "Google account link failed"}")
    }
}

suspend fun signInWithGoogleAccount(
    context: Context,
    credentialManager: CredentialManager
): Result<Unit> {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        return Result.failure(IllegalStateException("Google Sign-In configuration missing"))
    }
    val activity = context as? Activity
        ?: return Result.failure(IllegalStateException("Unable to launch Google Sign-In from current context"))

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            val authResult = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
            runCatching { authResult.user?.getIdToken(false)?.await() }
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Unexpected credential type"))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val (kind, code) = classifyAuthFailure(e)
        Log.e(TAG, "Auth failure: operation=signInWithCredential, code=$code")
        Result.failure(AuthDiagnosticException("signInWithCredential", code, kind, e))
    }
}

suspend fun signOutCleanly(
    credentialManager: CredentialManager,
    onComplete: () -> Unit = {}
) {
    withContext(NonCancellable) {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear credential state: ${e.message}")
        } finally {
            Firebase.auth.signOut()
            onComplete()
        }
    }
}

suspend fun deleteFirebaseAuthUserWithReauth(
    context: Context,
    credentialManager: CredentialManager
): Result<Unit> {
    return try {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("No authenticated user"))
        try {
            user.delete().await()
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            if (user.isAnonymous) {
                throw e
            }
            val activity = context as? Activity
                ?: return Result.failure(IllegalStateException("Recent sign-in required"))
            val clientId = context.getString(R.string.default_web_client_id)
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                user.reauthenticate(GoogleAuthProvider.getCredential(token, null)).await()
                user.delete().await()
            } else {
                return Result.failure(IllegalStateException("Re-authentication failed"))
            }
        }
        withContext(NonCancellable) {
            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
            Firebase.auth.signOut()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Failed to delete Firebase Auth user", e)
        Result.failure(e)
    }
}
