package com.example.data.remote

import android.util.Log
import com.example.auth.AuthDiagnosticException
import com.example.auth.friendlyAuthErrorMessage
import com.example.ui.localization.AppStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun buildFirestoreDiagnosticJson(
    errorMessage: String,
    errorCode: String,
    operationType: OperationType,
    path: String?,
    uid: String?,
    isAnonymous: Boolean?,
    providerIds: List<String>
): String {
    val authInfoJson = JSONObject().apply {
        put("userId", uid)
        put("isAnonymous", isAnonymous)
        put("providerIds", JSONArray(providerIds))
    }

    val errorInfoJson = JSONObject().apply {
        put("errorCode", errorCode)
        put("error", errorMessage)
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    return errorInfoJson.toString()
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }.toList()
    val firestoreError = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    val functionsError = causes.filterIsInstance<FirebaseFunctionsException>().firstOrNull()
    val rootError = firestoreError
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val providerIds = currentUser?.providerData?.map { it.providerId } ?: emptyList()
    val errorCode = firestoreError?.code?.name ?: functionsError?.code?.name ?: rootError::class.simpleName ?: "UNKNOWN"

    val jsonString = buildFirestoreDiagnosticJson(
        errorMessage = rootError.message ?: rootError.toString(),
        errorCode = errorCode,
        operationType = operationType,
        path = path,
        uid = currentUser?.uid,
        isAnonymous = currentUser?.isAnonymous,
        providerIds = providerIds
    )
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyFirestoreErrorMessage(throwable: Throwable, strings: AppStrings): String {
    val causes = generateSequence(throwable) { it.cause }.toList()
    val authDiag = causes.filterIsInstance<AuthDiagnosticException>().firstOrNull()
    if (authDiag != null) {
        return friendlyAuthErrorMessage(authDiag, strings, authDiag.operation)
    }

    val firestoreException = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    val functionsException = causes.filterIsInstance<FirebaseFunctionsException>().firstOrNull()
    val rawMessage = firestoreException?.message ?: functionsException?.message ?: throwable.message ?: ""
    return when {
        functionsException?.code == FirebaseFunctionsException.Code.UNAUTHENTICATED ->
            strings.guestLaunchRetryMessage
        functionsException?.code == FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED ->
            functionsException.message?.takeIf { it.isNotBlank() } ?: strings.cloudQuotaExceededError
        functionsException?.code == FirebaseFunctionsException.Code.PERMISSION_DENIED ->
            strings.cloudPermissionDeniedError
        firestoreException?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED ||
            rawMessage.contains("Authenticated Firebase session required", ignoreCase = true) ->
            strings.guestLaunchRetryMessage
        firestoreException?.code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ||
            rawMessage.contains("Quota exceeded", ignoreCase = true) ->
            strings.cloudQuotaExceededError
        firestoreException?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            strings.cloudPermissionDeniedError
        firestoreException?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            "${strings.cloudSyncFailedError} [FAILED_PRECONDITION]"
        firestoreException?.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            strings.offlineBannerMessage
        else -> strings.cloudSyncFailedError
    }
}
