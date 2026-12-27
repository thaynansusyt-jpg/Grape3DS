// Grape3DS Online Grape - Tijolo 1: conta + lobby (GPLv3)
package org.citra.citra_emu.ui.main

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.concurrent.thread

class GrapeOnlineActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var roomsView: TextView
    private lateinit var userInput: EditText
    private lateinit var passInput: EditText
    private lateinit var urlInput: EditText
    private val handler = Handler(Looper.getMainLooper())
    private var heartbeat: Runnable? = null
    private var myRoomId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("grape_online", Context.MODE_PRIVATE)
        val root = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(48, 48, 48, 48)
            setBackgroundColor(Color.parseColor("#1A0525"))
        }
        root.addView(col)
        fun label(t: String, size: Float = 16f) = TextView(this).apply {
            text = t; textSize = size; setTextColor(Color.WHITE); setPadding(0, 16, 0, 8)
        }
        fun field(hint: String, pass: Boolean = false) = EditText(this).apply {
            this.hint = hint; setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            if (pass) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        fun btn(t: String, fn: () -> Unit) = Button(this).apply {
            text = t; setBackgroundColor(Color.parseColor("#7B1FA2")); setTextColor(Color.WHITE)
            setOnClickListener { fn() }
        }
        col.addView(label("🍇 Online Grape", 28f))
        col.addView(label("Conta Grape + lobby. Sem e-mail obrigatório. Modo local testa no aparelho; com URL, fala com o servidor Grape."))
        urlInput = field("URL do servidor (vazio = modo local)").apply { setText(prefs.getString("url", "")) }
        userInput = field("Usuário Grape").apply { setText(prefs.getString("user", "")) }
        passInput = field("Senha (6+)", true)
        col.addView(urlInput); col.addView(userInput); col.addView(passInput)
        status = label(prefs.getString("status", "Sem conta ainda.") ?: "Sem conta ainda."); col.addView(status)
        col.addView(btn("Criar conta Grape") { auth(register = true) })
        col.addView(btn("Entrar") { auth(register = false) })
        col.addView(btn("Criar sala SSB 3DS") { createRoom() })
        col.addView(btn("Atualizar lobby") { refreshRooms() })
        col.addView(btn("Fechar minha sala") { closeRoom() })
        roomsView = label("Lobby: (atualize)"); col.addView(roomsView)
        setContentView(root)
        refreshRooms()
    }

    private fun prefs() = getSharedPreferences("grape_online", Context.MODE_PRIVATE)
    private fun say(t: String) { runOnUiThread { status.text = t }; prefs().edit().putString("status", t).apply() }
    private fun hash(pw: String, salt: String): String {
        val spec = PBEKeySpec(pw.toCharArray(), salt.toByteArray(), 60000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            .joinToString("") { "%02x".format(it) }
    }
    private fun friendCode(user: String): String {
        val h = MessageDigest.getInstance("SHA-256").digest(user.toByteArray())
            .joinToString("") { "%02X".format(it) }
        return "GRAPE-${h.take(4)}-${h.drop(4).take(4)}"
    }
    private fun http(path: String, body: JSONObject?): JSONObject {
        val base = urlInput.text.toString().trim().trimEnd('/')
        val conn = URL(base + path).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000; conn.readTimeout = 15000
        prefs().getString("token", null)?.let {
            conn.setRequestProperty("X-Grape-Token", it)
            conn.setRequestProperty("X-Grape-User", prefs().getString("user", ""))
        }
        if (body != null) {
            conn.requestMethod = "POST"; conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.write(body.toString().toByteArray())
        }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        return JSONObject(stream.bufferedReader().readText())
    }
    private fun auth(register: Boolean) {
        val user = userInput.text.toString().trim(); val pw = passInput.text.toString()
        if (user.length < 3 || pw.length < 6) { say("Usuário 3+ e senha 6+."); return }
        prefs().edit().putString("url", urlInput.text.toString().trim()).apply()
        thread {
            try {
                if (urlInput.text.toString().isBlank()) {
                    val p = prefs()
                    if (register) {
                        if (p.getString("local_user", null) == user) { say("Usuário já existe no modo local."); return@thread }
                        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                            .joinToString("") { "%02x".format(it) }
                        p.edit().putString("local_user", user).putString("local_salt", salt)
                            .putString("local_hash", hash(pw, salt)).apply()
                    } else {
                        val salt = p.getString("local_salt", "")!!
                        if (p.getString("local_user", null) != user ||
                            p.getString("local_hash", "") != hash(pw, salt)) { say("Login local inválido."); return@thread }
                    }
                    p.edit().putString("user", user).apply()
                    say("🍇 Conta Grape (local): $user\nCódigo de amigo: ${friendCode(user)}")
                } else {
                    val r = http(if (register) "/register" else "/login",
                        JSONObject().put("username", user).put("password", pw))
                    if (r.has("error")) { say("Erro: ${r.getString("error")}"); return@thread }
                    prefs().edit().putString("user", user).putString("token", r.getString("token")).apply()
                    say("🍇 Conta Grape: $user\nCódigo de amigo: ${r.getString("friend_code")}")
                }
                refreshRooms()
            } catch (e: Exception) { say("Falhou: ${e.message}. Servidor dormindo pode demorar ~1min.") }
        }
    }
    private fun createRoom() {
        val user = prefs().getString("user", null) ?: run { say("Crie conta / entre primeiro."); return }
        thread {
            try {
                if (urlInput.text.toString().isBlank()) {
                    myRoomId = "local"
                    prefs().edit().putString("local_room", "SSB 3DS — Sala de $user (1/4)")
                        .putLong("local_room_seen", System.currentTimeMillis()).apply()
                } else {
                    val r = http("/rooms", JSONObject().put("game", "SSB 3DS").put("name", "Sala de $user"))
                    if (r.has("error")) { say("Erro: ${r.getString("error")}"); return@thread }
                    myRoomId = r.getString("id")
                }
                say("Sala criada! Heartbeat ligado — ela some se fechar o app.")
                startHeartbeat(); refreshRooms()
            } catch (e: Exception) { say("Falhou: ${e.message}") }
        }
    }
    private fun startHeartbeat() {
        heartbeat?.let { handler.removeCallbacks(it) }
        val r = object : Runnable {
            override fun run() {
                thread {
                    try {
                        if (urlInput.text.toString().isBlank())
                            prefs().edit().putLong("local_room_seen", System.currentTimeMillis()).apply()
                        else myRoomId?.let { http("/rooms/$it/heartbeat", JSONObject()) }
                    } catch (_: Exception) {}
                }
                handler.postDelayed(this, 15000)
            }
        }
        heartbeat = r; handler.postDelayed(r, 15000)
    }
    private fun closeRoom() {
        heartbeat?.let { handler.removeCallbacks(it) }
        thread {
            try {
                if (urlInput.text.toString().isBlank())
                    prefs().edit().remove("local_room").apply()
                else myRoomId?.let { http("/rooms/$it/close", JSONObject()) }
            } catch (_: Exception) {}
            myRoomId = null; say("Sala fechada."); refreshRooms()
        }
    }
    private fun refreshRooms() {
        thread {
            try {
                val text = if (urlInput.text.toString().isBlank()) {
                    val room = prefs().getString("local_room", null)
                    val seen = prefs().getLong("local_room_seen", 0)
                    if (room != null && System.currentTimeMillis() - seen < 45000)
                        "Lobby (local):\n• $room" else "Lobby (local): nenhuma sala."
                } else {
                    val arr = http("/rooms", null).getJSONArray("rooms")
                    if (arr.length() == 0) "Lobby: nenhuma sala ainda."
                    else buildString {
                        append("Lobby:\n")
                        for (i in 0 until arr.length()) {
                            val r = arr.getJSONObject(i)
                            append("• ${r.getString("game")} — ${r.getString("name")} (${r.getInt("players")}/${r.getInt("max")})\n")
                        }
                    }
                }
                runOnUiThread { roomsView.text = text }
            } catch (e: Exception) {
                runOnUiThread { roomsView.text = "Lobby indisponível: ${e.message}" }
            }
        }
    }
    override fun onDestroy() { heartbeat?.let { handler.removeCallbacks(it) }; super.onDestroy() }
}
