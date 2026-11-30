package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class HirayaFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        const val CHANNEL_ID = "hiraya_notifications"
        const val EXTRA_LINK_SECTION = "linkSection"
        const val EXTRA_LINK_TARGET_ID = "linkTargetId"
        private const val TAG = "HirayaFcmService"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "HIRAYA Alerts & Messages",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Live stage invites, direct messages, gifts, and community announcements."
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
        fun showLocalNotification(
            context: Context,
            title: String,
            body: String,
            linkSection: String = "",
            linkTargetId: String = "",
            notificationId: Int = Random.nextInt(1000, Int.MAX_VALUE)
        ) {
            ensureChannel(context)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }

            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (linkSection.isNotBlank()) putExtra(EXTRA_LINK_SECTION, linkSection)
                if (linkTargetId.isNotBlank()) putExtra(EXTRA_LINK_TARGET_ID, linkTargetId)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(pendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (token.isBlank()) return

        serviceScope.launch {
            runCatching {
                val dbId = applicationContext.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                val userRef = firestore.collection("users").document(uid)
                val snap = userRef.get().await()
                if (!snap.exists()) return@runCatching
                val currentTokens = (snap.get("fcmTokens") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it.isNotBlank() && it != token }
                    .orEmpty()
                val nextTokens = (listOf(token) + currentTokens).take(5)
                val ts = FieldValue.serverTimestamp()
                userRef.update(
                    mapOf(
                        "fcmTokens" to nextTokens,
                        "updatedAt" to ts,
                        "lastActive" to ts
                    )
                ).await()
            }.onFailure {
                Log.w(TAG, "Failed syncing refreshed FCM token", it)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "You have a new HIRAYA update."
        val linkSection = message.data["linkSection"].orEmpty()
        val linkTargetId = message.data["linkTargetId"].orEmpty()

        showLocalNotification(
            context = this,
            title = title,
            body = body,
            linkSection = linkSection,
            linkTargetId = linkTargetId
        )
    }
}
