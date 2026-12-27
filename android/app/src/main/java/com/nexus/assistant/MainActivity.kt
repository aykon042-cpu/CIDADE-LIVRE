package com.nexus.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Night = Color(0xFF050914)
private val Cyan = Color(0xFF24D9FF)
private val Red = Color(0xFFFF3D62)

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { NexusScreen() } }
}
private data class ChatLine(val author: String, val text: String)

@Composable
private fun NexusScreen() {
 var prompt by remember { mutableStateOf("") }
 var busy by remember { mutableStateOf(false) }
 var provider by remember { mutableStateOf("auto") }
 val lines = remember { mutableStateListOf(ChatLine("NEXUS", "Núcleo inicializado. Configure o gateway para conversar com uma IA.")) }
 val scope = rememberCoroutineScope()
 val pulse = rememberInfiniteTransition(label = "core")
 val coreScale by pulse.animateFloat(0.96f, 1.04f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "pulse")
 val glow by pulse.animateFloat(0.35f, 0.85f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "glow")
 MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Night, surface = Color(0xFF101A2B))) {
  Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101D35), Night, Color(0xFF160C1D)))).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
   Text("N E X U S", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
   Text("NEURAL EXECUTIVE SYSTEM", color = Cyan, fontSize = 10.sp, letterSpacing = 3.sp)
   Spacer(Modifier.height(12.dp))
   Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
    Box(Modifier.size(108.dp).scale(coreScale).alpha(glow).background(Cyan.copy(alpha=.14f), CircleShape))
    Box(Modifier.size(88.dp).background(Brush.linearGradient(listOf(Cyan.copy(alpha=.35f), Color(0xFF172D48), Red.copy(alpha=.28f))), CircleShape))
    Box(Modifier.size(68.dp).background(Night, CircleShape), contentAlignment = Alignment.Center) { Text("N", color=Color.White, fontSize=42.sp, fontWeight=FontWeight.Thin) }
   }
   Text(if (busy) "PROCESSANDO" else "SISTEMA PRONTO", color=Cyan, fontSize=11.sp, letterSpacing=2.sp)
   Row(verticalAlignment=Alignment.CenterVertically) {
    Text("MOTOR", color=Color.LightGray, fontSize=11.sp); Spacer(Modifier.width(8.dp))
    AssistChip(onClick={ provider=if(provider=="auto") "gemini" else if(provider=="gemini") "openai" else "auto" }, label={ Text(provider.uppercase()) })
   }
   LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement=Arrangement.spacedBy(8.dp), contentPadding=PaddingValues(vertical=8.dp)) {
    items(lines) { line ->
     Card(colors=CardDefaults.cardColors(containerColor=if(line.author=="VOCÊ") Color(0xCC17283D) else Color(0xCC101A2B)), shape=RoundedCornerShape(14.dp)) {
      Column(Modifier.fillMaxWidth().padding(12.dp)) {
       Text(line.author, color=if(line.author=="VOCÊ") Red else Cyan, fontSize=10.sp, fontWeight=FontWeight.Bold)
       Spacer(Modifier.height(4.dp)); Text(line.text, color=Color(0xFFE5F3FF), fontSize=14.sp)
      }
     }
    }
   }
   OutlinedTextField(value=prompt, onValueChange={prompt=it}, modifier=Modifier.fillMaxWidth(), placeholder={Text("Digite seu comando...")}, enabled=!busy, colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Cyan, unfocusedBorderColor=Color(0xFF39516C)))
   Spacer(Modifier.height(8.dp))
   Button(onClick={
    val message=prompt.trim()
    if(message.isNotEmpty() && !busy) {
     lines.add(ChatLine("VOCÊ",message)); prompt=""; busy=true
     scope.launch {
      val result=withContext(Dispatchers.IO) { sendToGateway(message,provider) }
      lines.add(ChatLine("NEXUS",result)); busy=false
     }
    }
   }, enabled=!busy && prompt.isNotBlank(), modifier=Modifier.fillMaxWidth()) { Text(if(busy) "AGUARDE..." else "ENVIAR COMANDO") }
   Text("Histórico temporário: esta sessão não é salva após fechar o app.", color=Color.Gray, fontSize=10.sp)
  }
 }
}

private fun sendToGateway(message:String, mode:String):String {
 val base=BuildConfig.NEXUS_API_URL.trim().trimEnd('/')
 if(base.isBlank()) return "Gateway não configurado. Defina NEXUS_API_URL na compilação e gere o APK novamente."
 var connection:HttpURLConnection?=null
 return try {
  connection=(URL("$base/v1/chat").openConnection() as HttpURLConnection).apply {
   requestMethod="POST"; connectTimeout=15000; readTimeout=60000; doOutput=true
   setRequestProperty("Content-Type","application/json; charset=utf-8")
   setRequestProperty("X-Nexus-Token", BuildConfig.NEXUS_CLIENT_TOKEN)
  }
  val body=JSONObject().put("message",message).put("mode",mode).toString()
  connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
  val code=connection.responseCode
  val stream=if(code in 200..299) connection.inputStream else connection.errorStream
  val response=stream.bufferedReader().use { it.readText() }
  val json=JSONObject(response)
  if(code in 200..299) "${json.optString("provider","IA")}: ${json.optString("reply","Resposta vazia.")}"
  else "Gateway HTTP $code: ${json.optString("detail",response).take(500)}"
 } catch(e:Exception) {
  "Não foi possível conectar: ${e.localizedMessage ?: "erro de rede"}. Confira a URL e o servidor."
 } finally { connection?.disconnect() }
}