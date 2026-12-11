package com.aura.island.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.island.service.IslandEventHub

@Composable
fun OverlayIsland() {
    val signal by IslandEventHub.signal.collectAsState()
    var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val scale by animateFloatAsState(if (expanded) 1.03f else 1f, label = "island scale")

    Box(
        modifier = Modifier.padding(horizontal = 8.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Row(
            modifier = Modifier
                .scale(scale)
                .shadow(18.dp, RoundedCornerShape(28.dp))
                .background(Color(0xE60A0A0C), RoundedCornerShape(28.dp))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { expanded = !expanded },
                        onLongPress = { IslandEventHub.clear() },
                    )
                }
                .padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(8.dp).background(AuraCyan, CircleShape))
            Column {
                Text(
                    text = signal?.title ?: "AuraIsland",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                (if (expanded) signal?.detail else signal?.detail?.take(36))?.let {
                    Text(it, color = AuraMuted, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}
