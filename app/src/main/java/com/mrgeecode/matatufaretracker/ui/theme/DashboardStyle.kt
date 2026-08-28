package com.mrgeecode.matatufaretracker.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Card-heavy dashboard style tokens. Kept in one place so the visual language
 * (rounding, elevation, badge shape) stays consistent across every screen.
 */
object DashboardStyle {
    val CardCorner = RoundedCornerShape(20.dp)
    val SmallCardCorner = RoundedCornerShape(14.dp)
    val PillCorner = RoundedCornerShape(50)

    @Composable
    fun cardElevation(): CardElevation = CardDefaults.cardElevation(
        defaultElevation = 3.dp,
        pressedElevation = 1.dp
    )

    @Composable
    fun cardColors(): CardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface
    )

    /** Black top bar, yellow content — consistent brand chrome across every screen. */
    @Composable
    fun brandedTopBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = FareBlack,
        titleContentColor = FareYellow,
        navigationIconContentColor = FareYellow,
        actionIconContentColor = FareYellow
    )
}

/** Small pill badge with an icon + label, used for statuses like hike/drop/trusted/etc. */
@Composable
fun DashboardBadge(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(color.copy(alpha = 0.14f), DashboardStyle.PillCorner)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp).padding(end = 2.dp)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}