package com.bridgechallenge.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bridgechallenge.app.nativecore.NativeCore
import com.bridgechallenge.app.render.BridgeSceneView
import com.bridgechallenge.app.render.RenderStats

private val Anthracite = Color(0xFF1E1F22)
private val Orange = Color(0xFFFF6A00)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Orange,
                    onPrimary = Color.White,
                    background = Color.Black,
                    surface = Anthracite,
                    onSurface = Color.White,
                )
            ) {
                HomeScreen()
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    var stats by remember { mutableStateOf(RenderStats()) }
    var sceneView by remember { mutableStateOf<BridgeSceneView?>(null) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                BridgeSceneView(ctx).also { v ->
                    v.onStats = { s -> stats = s }
                    sceneView = v
                }
            },
            onRelease = { it.release() },
        )

        Column(
            Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .background(Anthracite.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text("BRIDGE CHALLENGE", color = Orange, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("Aşama 1 · Filament test sahnesi (köprü üretimi Aşama 2'de)", color = Color.White, fontSize = 11.sp)
            Text(
                "%.0f FPS · %.1f ms · %s".format(stats.fps, stats.frameMs, stats.backend),
                color = Color.White, fontSize = 12.sp,
            )
            Text("Native: ${NativeCore.version()} · ${NativeCore.cpuCores()} çekirdek", color = Color(0xFFB0B0B0), fontSize = 10.sp)
        }

        Button(
            onClick = { sceneView?.resetCamera() },
            colors = ButtonDefaults.buttonColors(containerColor = Orange),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
        ) {
            Text("Kamerayı Sıfırla")
        }
    }
}
