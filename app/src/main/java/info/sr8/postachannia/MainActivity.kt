package info.sr8.postachannia

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { Root() } }
    }
}

@Composable
fun Root() {
    val session = Session.current
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(session?.token) {
        if (session == null) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        Push.register(context)
    }

    Box(Modifier.fillMaxSize().background(C.Bg).safeDrawingPadding()) {
        when (session?.role) {
            "client" -> ClientApp(session.token)
            "admin" -> AdminApp(session.token)
            else -> LoginScreen()
        }
    }
}

@Composable
fun ToastHost(vm: BaseVM) {
    val context = LocalContext.current
    val msg = vm.toast
    LaunchedEffect(msg) {
        if (msg != null) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            vm.toast = null
        }
    }
}

@Composable
fun LoginScreen() {
    var adminMode by remember { mutableStateOf(false) }
    if (adminMode) AdminLogin { adminMode = false } else PinLogin { adminMode = true }
}

@Composable
fun PinLogin(onAdmin: () -> Unit) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(Session.notice) }
    var busy by remember { mutableStateOf(false) }

    fun press(k: String) {
        if (busy) return
        error = ""
        if (k == "del") { pin = pin.dropLast(1); return }
        if (pin.length >= 6) return
        pin += k
        if (pin.length == 6) {
            val attempt = pin
            busy = true
            scope.launch {
                try {
                    val r = Api.request("client.php", "login", JSONObject().put("pin", attempt), token = null)
                    Session.save(SessionData("client", r.getString("token"), r.optString("posId")))
                } catch (e: ApiError) {
                    error = e.message ?: "Помилка"
                    pin = ""
                } finally {
                    busy = false
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🍔🥤", fontSize = 48.sp)
        Spacer(Modifier.height(8.dp))
        Text("ПОСТАЧАННЯ", color = C.Accent, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text("Введіть пін-код позиції (6 цифр)", color = C.Text2, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(24.dp))
        Row(
            Modifier.widthIn(min = 240.dp).clip(Shape10).background(C.Surface).border(2.dp, C.Border, Shape10)
                .padding(horizontal = 20.dp, vertical = 17.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            repeat(6) { i ->
                Box(Modifier.size(14.dp).clip(CircleShape).background(if (i < pin.length) C.Accent else C.Border))
            }
        }
        Spacer(Modifier.height(24.dp))
        val keys = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "del"))
        Column(Modifier.widthIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            keys.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { k ->
                        val mod = Modifier.weight(1f).height(64.dp)
                        if (k.isEmpty()) Spacer(mod)
                        else Box(
                            mod.clip(Shape10).background(C.Surface).border(1.dp, C.Border, Shape10).clickable { press(k) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (k == "del") "⌫" else k,
                                color = if (k == "del") C.Text2 else C.Text,
                                fontSize = if (k == "del") 18.sp else 22.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
        Text(
            if (busy) "Перевірка..." else error, color = if (busy) C.Text2 else C.Red, fontSize = 13.sp,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp).height(36.dp),
        )
        Text(
            "Вхід для адміністратора", color = C.Text2, fontSize = 13.sp,
            modifier = Modifier.clickable(onClick = onAdmin).padding(12.dp),
        )
    }
}

@Composable
fun AdminLogin(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun login() {
        if (password.isEmpty() || busy) return
        busy = true
        error = ""
        scope.launch {
            try {
                val r = Api.request("admin.php", "login", JSONObject().put("password", password), token = null)
                Session.save(SessionData("admin", r.getString("token"), ""))
            } catch (e: ApiError) {
                error = e.message ?: "Помилка"
            } finally {
                busy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CardBox(Modifier.widthIn(max = 340.dp)) {
            Text("Вхід в Адмін-панель", color = C.Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
            AppField(password, { password = it }, "Введіть пароль", password = true)
            Spacer(Modifier.height(12.dp))
            BigButton(if (busy) "Вхід..." else "Увійти", enabled = !busy) { login() }
            if (error.isNotEmpty()) {
                Text(error, color = C.Red, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            }
        }
        Text("← Вхід для позиції", color = C.Text2, fontSize = 13.sp,
            modifier = Modifier.padding(top = 16.dp).clickable(onClick = onBack).padding(12.dp))
    }
}
