package info.sr8.postachannia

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
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

object Push {
    const val CHANNEL = "orders"
    private const val TAG = "Push"

    /** Сигнал відкритим екранам, що дані змінились і їх варто оновити. */
    val events = MutableSharedFlow<String>(extraBufferCapacity = 8)

    fun init(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.createNotificationChannel(
            NotificationChannel(CHANNEL, "Замовлення", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Нові замовлення, статуси й коментарі"
            }
        )
        if (BuildConfig.FCM_APP_ID.isBlank()) return // сповіщення не налаштовані під час збірки
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(
                    context,
                    FirebaseOptions.Builder()
                        .setApplicationId(BuildConfig.FCM_APP_ID)
                        .setApiKey(BuildConfig.FCM_API_KEY)
                        .setProjectId(BuildConfig.FCM_PROJECT_ID)
                        .setGcmSenderId(BuildConfig.FCM_SENDER_ID)
                        .build()
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Firebase init failed", e)
        }
    }

    private fun ready(context: Context) = FirebaseApp.getApps(context).isNotEmpty()

    /** Повідомити сервер, що цей телефон хоче отримувати сповіщення для поточного входу. */
    suspend fun register(context: Context) {
        val s = Session.current ?: return
        if (!ready(context)) return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            Api.request(
                if (s.role == "admin") "admin.php" else "client.php",
                "register_device",
                JSONObject().put("fcmToken", token),
                s.token,
            )
        } catch (e: Exception) {
            Log.w(TAG, "register failed", e)
        }
    }

    fun show(context: Context, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFE6A817.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), n)
        } catch (e: SecurityException) {
            Log.w(TAG, "no permission", e)
        }
    }
}

class PushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        CoroutineScope(Dispatchers.IO).launch { Push.register(applicationContext) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Коли застосунок відкритий, Firebase сам сповіщення не показує — показуємо ми.
        message.notification?.let { Push.show(this, it.title ?: "Постачання", it.body ?: "") }
        Push.events.tryEmit(message.data["type"] ?: "update")
    }
}
