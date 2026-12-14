package local.wordrepeat.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

object SoftRadii
{
    val Chip = 14.dp
    val Field = 18.dp
    val Card = 22.dp
    val Panel = 26.dp
    val Hero = 30.dp
    val Pill = 999.dp
}
