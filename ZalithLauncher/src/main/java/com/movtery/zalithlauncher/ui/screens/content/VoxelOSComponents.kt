package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun VoxelOSDashboardBanner(
    versionName: String,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("voxelos_prefs", Context.MODE_PRIVATE) }
    var potatoModeEnabled by remember { mutableStateOf(prefs.getBoolean("smart_potato_mode", false)) }

    val emeraldGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF10B981), Color(0xFF34D399))
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. شريط الهوية وشهادة الترخيص المعدلة
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "VoxelOS",
                    color = Color(0xFFF0F6FC),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF21262D))
                        .border(1.dp, Color(0xFF30363D), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Unofficial Modified Edition",
                        color = Color(0xFF8B949E),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // 2. صف بطاقة Smart Potato Mode + زر PLAY المتدرج
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // بطاقة Smart Potato Mode
            Surface(
                modifier = Modifier
                    .weight(1.2f)
                    .height(76.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF161B22),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (potatoModeEnabled) Color(0xFF10B981) else Color(0xFF30363D)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Potato Mode",
                            color = Color(0xFFF0F6FC),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (potatoModeEnabled) "Active • 75% Res & Safe RAM" else "Boost FPS on low-end devices",
                            color = if (potatoModeEnabled) Color(0xFF34D399) else Color(0xFF8B949E),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                    Switch(
                        checked = potatoModeEnabled,
                        onCheckedChange = { enabled ->
                            potatoModeEnabled = enabled
                            prefs.edit().putBoolean("smart_potato_mode", enabled).apply()
                VoxelSoundManager.click(context)
                            val msg = if (enabled) {
                                "VoxelOS: Smart Potato Mode ON (FPS Boost & Safe RAM)"
                            } else {
                                "VoxelOS: Standard Graphics Mode"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF06281E),
                            checkedTrackColor = Color(0xFF10B981)
                        )
                    )
                }
            }

            // زر PLAY المتدرج الأخضر
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(76.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(emeraldGradient)
                    .clickable { VoxelSoundManager.click(context); onPlayClick() }
                    .padding(horizontal = 12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAY",
                        color = Color(0xFF06281E),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = versionName,
                        color = Color(0xFF06281E).copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
        VoxelOSToolsCard()
    }
}
