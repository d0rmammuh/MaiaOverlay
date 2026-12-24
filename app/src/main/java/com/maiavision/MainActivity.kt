package com.maiavision

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Companion launcher hub for Maia Vision (WebChessActivity is the direct zero-click launcher).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF22D3EE),
                    secondary = Color(0xFF8B5CF6),
                    background = Color(0xFF0A0F24),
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
        color = Color(0xFF0A0F24)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_maia_vision_logo),
                contentDescription = "Maia Vision Logo",
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(20.dp))
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Maia Vision v20.2",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Chess AI Studio • Made by @Dormammuh",
                color = Color(0xFF22D3EE),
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
