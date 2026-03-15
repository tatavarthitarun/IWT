package com.tatav.iwt.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Shared corner radii so all cards/surfaces feel consistent.
 * Use these instead of arbitrary 8/10/12/14/16/20/24 dp across the app.
 */
object IWTShapes {
    val cardSmall = RoundedCornerShape(12.dp)   // list items, chips, small cards
    val cardMedium = RoundedCornerShape(16.dp)  // content cards, settings sections
    val cardLarge = RoundedCornerShape(20.dp)    // timer card, hero cards
    val iconBadge = RoundedCornerShape(10.dp)    // small icon containers (e.g. IWT logo)
}
