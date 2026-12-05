package com.tessera.launcher.ui.components.clock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Tag FREE / PRO dos relógios. Para PRO sem assinatura, exibe um cadeado.
 */
@Composable
fun ClockTierBadge(
    isPro: Boolean,
    hasProAccess: Boolean,
    accentColor: Color,
    isLight: Boolean,
    modifier: Modifier = Modifier
) {
    val bg: Color
    val fg: Color
    if (isPro) {
        bg = accentColor
        fg = if (accentColor.luminance() > 0.5f) Color(0xFF111111) else Color.White
    } else {
        bg = if (isLight) Color(0x14000000) else Color(0x1FFFFFFF)
        fg = if (isLight) Color(0xFF44403C) else Color(0xFFD6D3D1)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        if (isPro && !hasProAccess) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(9.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            text = if (isPro) "PRO" else "FREE",
            style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
            color = fg
        )
    }
}
