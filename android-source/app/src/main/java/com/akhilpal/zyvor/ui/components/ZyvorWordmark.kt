package com.akhilpal.zyvor.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.R

/**
 * ZYVOR lock-up: the supplied chrome Z mark next to the wordmark. The wordmark is
 * set in the app typeface (tracked, medium weight) rather than a raster logo so it
 * stays crisp on every density.
 */
@Composable
internal fun ZyvorWordmark(
    modifier: Modifier = Modifier,
    markSize: Dp = 26.dp,
    fontSize: Int = 15,
    tracking: Float = 5.2f,
    tint: androidx.compose.ui.graphics.Color = ZyvorOnSurface,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Image(
            painter = painterResource(R.drawable.zyvor_icon),
            contentDescription = null,
            modifier = Modifier.size(markSize).clip(RoundedCornerShape(markSize / 5)),
            contentScale = ContentScale.Crop,
        )
        Text(
            "ZYVOR",
            color = tint,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = tracking.sp,
        )
    }
}
