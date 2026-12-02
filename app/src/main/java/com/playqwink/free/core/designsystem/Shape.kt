package com.playqwink.free.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object QwinkShapes {
    val Card = RoundedCornerShape(16.dp)
    val SmallCard = RoundedCornerShape(14.dp)
    val HeaderCard = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
    val BottomSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val Button = RoundedCornerShape(14.dp)
    val Pill = RoundedCornerShape(50)
    val IconTile = RoundedCornerShape(12.dp)
    val Dialog = RoundedCornerShape(22.dp)
}

val MaterialShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)
