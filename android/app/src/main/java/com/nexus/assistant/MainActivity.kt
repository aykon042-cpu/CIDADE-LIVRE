package com.nexus.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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

private val Night = Color(0xFF050914)
private val Cyan = Color(0xFF24D9FF)
private val Red = Color(0xFFFF3D62)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NexusScreen() }
    }
}

@Composable
private fun NexusScreen() {
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("Núcleo inicializado. Conecte o gateway de IA para começar.") }
    val pulse = rememberInfiniteTransition(label = "core")
    val scale by pulse.animateFloat(0.94f, 1.06f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse")
    val glow by pulse.animateFloat(0.35f, 0.9f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "glow")

    MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Night, surface = Color(0xFF101A2B))) {
        Column(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101D35), Night, Color(0xFF160C1D)))).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(22.dp))
            Text("N E X U S", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text("NEURAL EXECUTIVE SYSTEM", color = Cyan, fontSize = 10.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(44.dp))
            Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(202.dp).scale(scale).alpha(glow).background(Cyan.copy(alpha = 0.12f), CircleShape))
                Box(Modifier.size(164.dp).background(Brush.linearGradient(listOf(Cyan.copy(alpha=.28f), Color(0xFF172D48), Red.copy(alpha=.22f))), CircleShape))
                Box(Modifier.size(132.dp).background(Night, CircleShape), contentAlignment = Alignment.Center) {
                    Text("N", color = Color.White, fontSize = 66.sp, fontWeight = FontWeight.Thin)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("SISTEMA ONLINE", color = Cyan, fontSize = 12.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(22.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xCC101A2B)), shape = RoundedCornerShape(18.dp)) {
                Text(answer, Modifier.padding(16.dp).fillMaxWidth(), color = Color(0xFFE5F3FF), fontSize = 14.sp)
            }
            Spacer(Modifier.weight(1f))
            OutlinedTextField(
                value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Fale com o NEXUS...") }, singleLine = false,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = Color(0xFF39516C))
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = { answer = if (prompt.isBlank()) "Digite uma mensagem para iniciar." else "Mensagem preparada: $prompt\n\nGateway de IA ainda não conectado."; prompt = "" }, modifier = Modifier.fillMaxWidth()) {
                Text("ENVIAR COMANDO")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
