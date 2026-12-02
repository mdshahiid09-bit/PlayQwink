package com.playqwink.free.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object QwinkShapes {
    val Card = RoundedCornerShape(20.dp)
    val HeaderCard = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    val BottomSheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Button = RoundedCornerShape(16.dp)
    val Pill = RoundedCornerShape(50)
    val IconTile = RoundedCornerShape(14.dp)
    val Dialog = RoundedCornerShape(24.dp)
}

val MaterialShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)
