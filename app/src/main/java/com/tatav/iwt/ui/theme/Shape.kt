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

/** Design system K shapes and sizes (3.1). Hairlines instead of cards; few radii. */
object IwtCorners {
    val button = RoundedCornerShape(10.dp)      // primary, outline and segmented controls
    val seal = RoundedCornerShape(6.dp)         // hanko seal, badges
    val tag = RoundedCornerShape(3.dp)          // PRO tag
    val card = RoundedCornerShape(12.dp)        // share card, plan cards, theme tiles
    val sheet = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
}

object IwtDimens {
    val screenPadding = 24.dp
    val hairline = 1.dp
    val primaryButtonHeight = 60.dp
    val secondaryButtonHeight = 50.dp
    val minTouch = 44.dp
}
