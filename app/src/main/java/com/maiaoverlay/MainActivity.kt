package com.maiaoverlay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ultra-lightweight companion hub (WebChessActivity is now the direct launcher in v16.0 Lite).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF10B981),
                    background = Color(0xFF0B1120),
                    surface = Color(0xFF111827)
                )
            ) {
                LiteHubScreen(
                    onOpenChessCom = {
                        WebChessActivity.launch(this, WebChessActivity.URL_CHESS_COM)
                        finish()
                    },
                    onOpenLichess = {
                        WebChessActivity.launch(this, WebChessActivity.URL_LICHESS)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun LiteHubScreen(
    onOpenChessCom: () -> Unit,
    onOpenLichess: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0B1120)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "MaiaOverlay v16.0",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "WebView Lite Pro • Maia-3 + Stockfish MultiPV-3",
                color = Color(0xFF38BDF8),
                fontSize = 13.sp
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onOpenChessCom,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Open Chess.com Studio", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpenLichess,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Open Lichess Studio", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
