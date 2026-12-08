package info.sr8.postachannia

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** role: "client" (позиція) або "admin". */
data class SessionData(val role: String, val token: String, val posId: String)

/** Поточний вхід. Зберігається у приватному сховищі застосунку. */
object Session {
    private lateinit var prefs: SharedPreferences

    var current by mutableStateOf<SessionData?>(null)
        private set

    /** Повідомлення для екрана входу (наприклад, «сесія завершилась»). */
    var notice by mutableStateOf("")

    fun init(context: Context) {
        prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)
        val role = prefs.getString("role", null)
        val token = prefs.getString("token", null)
        if (role != null && token != null) {
            current = SessionData(role, token, prefs.getString("posId", "") ?: "")
        }
    }

    fun save(data: SessionData) {
        prefs.edit()
            .putString("role", data.role)
            .putString("token", data.token)
            .putString("posId", data.posId)
            .apply()
        notice = ""
        current = data
    }

    fun clear(message: String = "") {
        prefs.edit().clear().apply()
        notice = message
        current = null
    }
}
