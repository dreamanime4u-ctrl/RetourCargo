package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

fun normalizeMoroccanPhoneNumber(input: String): String? {
    val trimmed = input.trim()
    val digits = trimmed.filter(Char::isDigit)
    val e164 = when {
        trimmed.startsWith("+") && digits.startsWith("212") && digits.length == 12 -> "+$digits"
        digits.startsWith("00212") && digits.length == 14 -> "+${digits.drop(2)}"
        digits.startsWith("212") && digits.length == 12 -> "+$digits"
        digits.startsWith("0") && digits.length == 10 -> "+212${digits.drop(1)}"
        else -> return null
    }
    return e164.takeIf { it.matches(Regex("^\\+212[5-7]\\d{8}$")) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun PhoneVerificationSection(
    phoneNumber: String,
    language: AppLanguage,
    onVerified: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Robolectric previews/tests may not initialize Firebase; keep the UI renderable.
    val auth = remember { runCatching { Firebase.auth }.getOrNull() }
    val user = auth?.currentUser
    val normalizedPhone = normalizeMoroccanPhoneNumber(phoneNumber)
    val currentVerifiedPhone = normalizeMoroccanPhoneNumber(user?.phoneNumber.orEmpty())
    val alreadyVerified = normalizedPhone != null && normalizedPhone == currentVerifiedPhone
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    var verificationId by remember(phoneNumber) { mutableStateOf<String?>(null) }
    var code by remember(phoneNumber) { mutableStateOf("") }
    var message by remember(phoneNumber) { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var cooldown by remember { mutableIntStateOf(0) }
    val isArabic = language == AppLanguage.ARABIC

    suspend fun attachVerifiedCredential(credential: PhoneAuthCredential) {
        val currentUser = auth?.currentUser ?: throw IllegalStateException(
            if (isArabic) "انتهت جلسة الدخول. أعد تسجيل الدخول ثم حاول مجدداً." else "Your session ended. Sign in again and retry."
        )
        if (currentUser.phoneNumber.isNullOrBlank()) {
            currentUser.linkWithCredential(credential).await()
        } else {
            currentUser.updatePhoneNumber(credential).await()
        }
        currentUser.getIdToken(true).await()
        val verified = normalizeMoroccanPhoneNumber(currentUser.phoneNumber.orEmpty())
            ?: normalizedPhone
            ?: throw IllegalStateException(if (isArabic) "تعذر تأكيد رقم الهاتف." else "Could not confirm the phone number.")
        runCatching {
            FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)).collection("users").document(currentUser.uid)
                .update(mapOf("phoneNumber" to verified, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }
        onVerified(verified)
        verificationId = null
        code = ""
        message = if (isArabic) "تم التحقق من رقم الهاتف بنجاح." else "Phone number verified successfully."
    }

    LaunchedEffect(alreadyVerified, normalizedPhone) {
        if (alreadyVerified && normalizedPhone != null) onVerified(normalizedPhone)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (alreadyVerified) Icons.Rounded.CheckCircle else Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = if (alreadyVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (alreadyVerified) {
                        if (isArabic) "رقم الهاتف موثّق" else "Phone number verified"
                    } else {
                        if (isArabic) "توثيق رقم الهاتف مطلوب قبل نشر الإعلان" else "Verify your phone before publishing"
                    },
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (!alreadyVerified) {
                if (verificationId == null) {
                    Button(
                        onClick = {
                            val phone = normalizedPhone
                            if (phone == null) {
                                message = if (isArabic) "أدخل رقماً مغربياً صحيحاً مثل 06XXXXXXXX." else "Enter a valid Moroccan number, e.g. 06XXXXXXXX."
                            } else if (auth == null) {
                                message = if (isArabic) "خدمة التحقق غير مهيأة. حاول لاحقاً." else "Phone verification is not configured. Try again later."
                            } else if (activity == null) {
                                message = if (isArabic) "تعذر فتح خدمة الرسائل. أعد فتح التطبيق." else "SMS verification is unavailable. Reopen the app."
                            } else if (cooldown == 0 && !isSending) {
                                isSending = true
                                message = null
                                val options = PhoneAuthOptions.newBuilder(auth)
                                    .setPhoneNumber(phone)
                                    .setTimeout(60L, TimeUnit.SECONDS)
                                    .setActivity(activity)
                                    .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                                        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                                            scope.launch {
                                                isVerifying = true
                                                runCatching { attachVerifiedCredential(credential) }.onFailure {
                                                    message = it.localizedMessage ?: if (isArabic) "فشل التحقق التلقائي." else "Automatic verification failed."
                                                }
                                                isVerifying = false
                                                isSending = false
                                            }
                                        }

                                        override fun onVerificationFailed(error: com.google.firebase.FirebaseException) {
                                            isSending = false
                                            val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
                                            val rawError = error.message.orEmpty()
                                            message = when {
                                                rawError.contains("BILLING_NOT_ENABLED", ignoreCase = true) -> if (isArabic) "إرسال رسائل SMS الحقيقية عبر Firebase يتطلب تفعيل الفوترة. لن نفعّل خدمة مدفوعة ولن نتجاوز التحقق. أرقام الاختبار في Firebase مخصصة للاختبار فقط؛ أما التحقق الحقيقي فيحتاج مزود رسائل SMS آخر." else "Real SMS delivery through Firebase requires billing. We will not enable a paid service or bypass verification. Firebase test numbers are for testing only; real verification requires another SMS provider."
                                                code == "ERROR_OPERATION_NOT_ALLOWED" -> if (isArabic) "خدمة التحقق بالهاتف غير مفعّلة في Firebase. فعّل Phone من Authentication ثم Sign-in method." else "Phone sign-in is disabled in Firebase Authentication."
                                                code == "ERROR_APP_NOT_AUTHORIZED" || code == "ERROR_INVALID_APP_CREDENTIAL" -> if (isArabic) "تعذّر اعتماد التطبيق لإرسال SMS. أضف بصمتي SHA-1 وSHA-256 في إعدادات Firebase." else "App verification failed. Add the app's SHA-1 and SHA-256 fingerprints in Firebase."
                                                code == "ERROR_TOO_MANY_REQUESTS" || code == "ERROR_QUOTA_EXCEEDED" -> if (isArabic) "تم تجاوز حد محاولات SMS. انتظر قليلاً ثم أعد المحاولة." else "SMS limit reached. Wait before trying again."
                                                code == "ERROR_INVALID_PHONE_NUMBER" -> if (isArabic) "رقم الهاتف غير مقبول. أدخل رقماً مغربياً صحيحاً يبدأ بـ 06 أو 07." else "Invalid phone number. Enter a valid Moroccan mobile number."
                                                else -> error.localizedMessage ?: if (isArabic) "تعذر إرسال رمز التحقق. تحقق من إعدادات Firebase واتصال الإنترنت." else "Could not send the verification code. Check Firebase settings and your internet connection."
                                            }
                                        }

                                        override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                                            verificationId = id
                                            isSending = false
                                            cooldown = 60
                                            scope.launch {
                                                while (cooldown > 0) {
                                                    delay(1000)
                                                    cooldown -= 1
                                                }
                                            }
                                            message = if (isArabic) "أرسلنا رمز التحقق عبر SMS." else "We sent an SMS verification code."
                                        }
                                    })
                                    .build()
                                PhoneAuthProvider.verifyPhoneNumber(options)
                            }
                        },
                        enabled = !isSending && cooldown == 0 && normalizedPhone != null,
                        modifier = Modifier.fillMaxWidth().testTag("send_phone_otp_button")
                    ) {
                        if (isSending) CircularProgressIndicator(strokeWidth = 2.dp)
                        else Text(
                            if (cooldown > 0) {
                                if (isArabic) "إعادة الإرسال بعد $cooldown ثانية" else "Resend in $cooldown seconds"
                            } else {
                                if (isArabic) "إرسال رمز التحقق" else "Send verification code"
                            }
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.filter(Char::isDigit).take(6) },
                        label = { Text(if (isArabic) "رمز SMS" else "SMS code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("phone_otp_input")
                    )
                    Button(
                        onClick = {
                            val id = verificationId
                            if (id != null && code.length == 6 && !isVerifying) {
                                isVerifying = true
                                scope.launch {
                                    runCatching {
                                        attachVerifiedCredential(PhoneAuthProvider.getCredential(id, code))
                                    }.onFailure {
                                        message = it.localizedMessage ?: if (isArabic) "الرمز غير صحيح أو انتهت صلاحيته." else "Invalid or expired code."
                                    }
                                    isVerifying = false
                                }
                            }
                        },
                        enabled = code.length == 6 && !isVerifying,
                        modifier = Modifier.fillMaxWidth().testTag("confirm_phone_otp_button")
                    ) {
                        if (isVerifying) CircularProgressIndicator(strokeWidth = 2.dp)
                        else Text(if (isArabic) "تأكيد الرقم" else "Verify number")
                    }
                    TextButton(
                        onClick = { verificationId = null; code = ""; message = null },
                        enabled = cooldown == 0
                    ) {
                        Text(if (isArabic) "تغيير الرقم أو إعادة المحاولة" else "Change number or retry")
                    }
                }
            }

            if (!message.isNullOrBlank()) {
                Text(
                    text = message.orEmpty(),
                    color = if (alreadyVerified || message.orEmpty().contains("نجاح") || message.orEmpty().contains("verified", true))
                        MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
