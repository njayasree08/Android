package com.smartexpense.tracker

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.*
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

val EXPENSE_CATS = listOf("Food", "Transport", "Shopping", "Bills", "Health", "Entertainment", "Education", "Other")
val INCOME_CATS = listOf("Salary", "Freelance", "Gift", "Investment", "Other")

object Security {
    private fun derive(pw: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pw.toCharArray(), salt, 120_000, 256)).encoded

    fun newSalt(): String = Base64.encodeToString(ByteArray(16).also { SecureRandom().nextBytes(it) }, Base64.NO_WRAP)
    fun hash(pw: String, salt: String): String =
        Base64.encodeToString(derive(pw, Base64.decode(salt, Base64.NO_WRAP)), Base64.NO_WRAP)
    fun verify(pw: String, salt: String, hash: String): Boolean =
        MessageDigest.isEqual(hash(pw, salt).toByteArray(), hash.toByteArray())

    fun passwordError(p: String): String? = when {
        p.length < 8 -> "Password must be at least 8 characters"
        p.none { it.isUpperCase() } -> "Add an uppercase letter"
        p.none { it.isLowerCase() } -> "Add a lowercase letter"
        p.none { it.isDigit() } -> "Add a digit"
        p.all { it.isLetterOrDigit() } -> "Add a special character"
        else -> null
    }
    fun emailValid(e: String) = android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()
}

fun monthKey(t: Long = System.currentTimeMillis()): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(t))
fun monthLabel(key: String): String = SimpleDateFormat("MMM", Locale.US).format(SimpleDateFormat("yyyy-MM", Locale.US).parse(key)!!)
fun monthStart(offset: Int = 0): Long = Calendar.getInstance().apply {
    set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); add(Calendar.MONTH, offset)
}.timeInMillis
fun fmtDate(t: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(t))
fun money(d: Double): String = "₹" + String.format(Locale.getDefault(), "%,.2f", d)

object Notifier {
    @SuppressLint("MissingPermission")
    fun alert(c: Context, id: Int, title: String, text: String) {
        val nm = NotificationManagerCompat.from(c)
        if (!nm.areNotificationsEnabled()) return
        (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(NotificationChannel("budget", "Budget alerts", NotificationManager.IMPORTANCE_HIGH))
        nm.notify(id, NotificationCompat.Builder(c, "budget")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title).setContentText(text).setAutoCancel(true).build())
    }
}
