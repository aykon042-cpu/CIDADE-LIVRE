package com.nexus.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

private val Night = Color(0xFF050914)
private val Cyan = Color(0xFF24D9FF)
private val Red = Color(0xFFFF3D62)
private val Panel = Color(0xCC101A2B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NexusScreen() }
    }
}

private data class ChatLine(val author: String, val text: String)

@Composable
private fun NexusScreen() {
    val context = LocalContext.current
    val conversationId = remember {
        val prefs = context.getSharedPreferences("nexus_install", Context.MODE_PRIVATE)
        prefs.getString("conversation_id", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("conversation_id", it).apply()
        }
    }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var provider by remember { mutableStateOf("auto") }
    var voiceStatus by remember { mutableStateOf("VOZ DESATIVADA") }
    var gatewayStatus by remember { mutableStateOf("VERIFICANDO SERVIDOR...") }
    var localModelReady by remember { mutableStateOf(LocalAiRuntime.isModelReady(context)) }
    var modelProgress by remember { mutableStateOf(0) }
    var modelStatus by remember { mutableStateOf(if (localModelReady) "IA LOCAL INSTALADA" else "IA LOCAL NÃO BAIXADA") }
    var speakReplies by remember { mutableStateOf(true) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { status -> ttsReady = status == TextToSpeech.SUCCESS }
    }
    DisposableEffect(tts) {
        onDispose { tts.stop(); tts.shutdown() }
    }
    val lines = remember {
        mutableStateListOf(ChatLine("NEXUS", "Olá. Interface inicializada. Envie uma mensagem ou use o microfone para ditar um comando."))
    }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        gatewayStatus = withContext(Dispatchers.IO) { fetchGatewayStatus() }
    }
    val pulse = rememberInfiniteTransition(label = "core")
    val coreScale by pulse.animateFloat(0.96f, 1.04f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "pulse")
    val glow by pulse.animateFloat(0.30f, 0.82f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "glow")

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            prompt = spoken
            voiceStatus = "COMANDO RECONHECIDO"
        } else {
            voiceStatus = "NENHUMA FALA RECONHECIDA"
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            voiceStatus = "MICROFONE AUTORIZADO"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale seu comando para o NEXUS")
            }
            try {
                speechLauncher.launch(intent)
            } catch (_: Exception) {
                voiceStatus = "RECONHECIMENTO DE VOZ INDISPONÍVEL"
            }
        } else {
            voiceStatus = "PERMISSÃO DE MICROFONE NEGADA"
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Night, surface = Color(0xFF101A2B))) {
        Column(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF101D35), Night, Color(0xFF160C1D)))
            ).padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("N E X U S", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Text("NEURAL EXECUTIVE SYSTEM", color = Cyan, fontSize = 9.sp, letterSpacing = 2.4.sp)
                }
                Surface(color = Color(0xFF10283A), shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, Cyan.copy(alpha = .45f))) {
                    Text("ANDROID • ALPHA", color = Cyan, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Cyan.copy(alpha = .20f))
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(98.dp).scale(coreScale).alpha(glow).background(Cyan.copy(alpha = .16f), CircleShape))
                        Box(Modifier.size(78.dp).background(Brush.linearGradient(listOf(Cyan.copy(alpha = .38f), Color(0xFF172D48), Red.copy(alpha = .30f))), CircleShape))
                        Box(Modifier.size(60.dp).background(Night, CircleShape), contentAlignment = Alignment.Center) {
                            Text("N", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Thin)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (busy) "PROCESSANDO" else "SISTEMA PRONTO", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(gatewayStatus, color = if (gatewayStatus.contains("ONLINE")) Cyan else Color(0xFFD9E9F8), fontSize = 11.sp)
                        Text(voiceStatus, color = Color.LightGray, fontSize = 9.sp)
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("MOTOR", color = Color.LightGray, fontSize = 10.sp)
                            Spacer(Modifier.width(7.dp))
                            AssistChip(
                                onClick = { provider = when (provider) { "auto" -> "local"; "local" -> "openjarvis"; "openjarvis" -> "gemini"; "gemini" -> "openai"; else -> "auto" } },
                                label = { Text(provider.uppercase(), fontSize = 10.sp) }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("FALAR RESPOSTAS", color = Color.LightGray, fontSize = 9.sp)
                            Spacer(Modifier.width(5.dp))
                            Switch(checked = speakReplies, onCheckedChange = { speakReplies = it }, modifier = Modifier.height(28.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(modelStatus, color = Cyan, fontSize = 9.sp)
                    if (modelProgress in 1..99) LinearProgressIndicator(progress = { modelProgress / 100f }, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(
                    enabled = !busy && modelProgress == 0 && !localModelReady,
                    onClick = {
                        busy = true
                        modelStatus = "BAIXANDO MODELO • APROX. 586 MB"
                        scope.launch {
                            try {
                                LocalAiRuntime.download(context) { modelProgress = it }
                                localModelReady = true
                                modelStatus = "IA LOCAL INSTALADA • SELECIONE LOCAL"
                            } catch (e: Exception) {
                                modelStatus = "FALHA NO DOWNLOAD: ${e.message ?: "erro"}"
                                modelProgress = 0
                            } finally { busy = false }
                        }
                    }
                ) { Text(if (localModelReady) "INSTALADA" else "BAIXAR IA", fontSize = 9.sp) }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CONVERSA", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("${lines.size} MENSAGENS", color = Color.Gray, fontSize = 9.sp)
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 9.dp)
            ) {
                items(lines) { line ->
                    val userLine = line.author == "VOCÊ"
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (userLine) Color(0xCC17283D) else Panel),
                        shape = RoundedCornerShape(15.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, (if (userLine) Red else Cyan).copy(alpha = .13f))
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(line.author, color = if (userLine) Red else Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(line.text, color = Color(0xFFE5F3FF), fontSize = 14.sp)
                        }
                    }
                }
            }
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Digite ou dite seu comando...") },
                enabled = !busy,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cyan,
                    unfocusedBorderColor = Color(0xFF39516C),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale seu comando para o NEXUS")
                            }
                            try { speechLauncher.launch(intent) } catch (_: Exception) { voiceStatus = "RECONHECIMENTO DE VOZ INDISPONÍVEL" }
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("MICROFONE", fontSize = 11.sp) }
                Button(
                    onClick = {
                        val message = prompt.trim()
                        if (message.isNotEmpty() && !busy) {
                            lines.add(ChatLine("VOCÊ", message))
                            prompt = ""
                            busy = true
                            scope.launch {
                                val result = if (provider == "local") { try { LocalAiRuntime.answer(context, message) } catch (e: Exception) { "IA local: ${e.message ?: "não foi possível responder"}" } } else withContext(Dispatchers.IO) { sendToGateway(message, provider, conversationId) }
                                lines.add(ChatLine("NEXUS", result))
                                if (speakReplies && ttsReady) {
                                    tts.language = Locale("pt", "BR")
                                    tts.speak(result, TextToSpeech.QUEUE_FLUSH, null, "nexus-reply")
                                }
                                busy = false
                            }
                        }
                    },
                    enabled = !busy && prompt.isNotBlank(),
                    modifier = Modifier.weight(1.35f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(if (busy) "AGUARDE..." else "ENVIAR COMANDO", fontSize = 11.sp) }
            }
            Spacer(Modifier.height(7.dp))
            Text("O microfone só é solicitado quando você toca em MICROFONE.", color = Color.Gray, fontSize = 9.sp)
        }
    }
}


private fun fetchGatewayStatus(): String {
    val base = BuildConfig.NEXUS_API_URL.trim().trimEnd('/')
    if (base.isBlank()) return "SERVIDOR NÃO CONFIGURADO"
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL("$base/v1/status").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
        }
        val code = connection.responseCode
        if (code !in 200..299) return "SERVIDOR INDISPONÍVEL (HTTP $code)"
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        if (json.optBoolean("any_provider_configured", false)) {
            "SERVIDOR ONLINE • IA CONFIGURADA"
        } else {
            "SERVIDOR ONLINE • IA AINDA NÃO CONFIGURADA"
        }
    } catch (_: Exception) {
        "SERVIDOR OFFLINE • VERIFIQUE A CONEXÃO"
    } finally {
        connection?.disconnect()
    }
}

private fun sendToGateway(message: String, mode: String, conversationId: String): String {
    val base = BuildConfig.NEXUS_API_URL.trim().trimEnd('/')
    if (base.isBlank()) return "Gateway não configurado. Defina NEXUS_API_URL na compilação e gere o APK novamente."
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL("$base/v1/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("X-Nexus-Token", BuildConfig.NEXUS_CLIENT_TOKEN)
        }
        val body = JSONObject().put("message", message).put("mode", mode).put("conversation_id", conversationId).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val response = stream.bufferedReader().use { it.readText() }
        val json = JSONObject(response)
        if (code in 200..299) "${json.optString("provider", "IA")}: ${json.optString("reply", "Resposta vazia.")}"
        else "Gateway HTTP $code: ${json.optString("detail", response).take(500)}"
    } catch (e: Exception) {
        "Não foi possível conectar: ${e.localizedMessage ?: "erro de rede"}. Confira a URL e o servidor."
    } finally {
        connection?.disconnect()
    }
}
