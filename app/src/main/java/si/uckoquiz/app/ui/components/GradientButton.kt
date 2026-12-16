package si.uckoquiz.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.ui.theme.LockedGrey

private val ButtonShape = RoundedCornerShape(16.dp)
private val Edge = 4.dp

/**
 * Glavni gumb v prelivu predmeta, z istim temnejšim spodnjim robom kot kartice na učni poti.
 * Ob pritisku se gumb spusti na rob, zato je jasno, da je bil pritisnjen.
 */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    icon: UckoIconType? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val fill = if (enabled) colors else listOf(LockedGrey, LockedGrey)
    val edge = fill.last().let { Color(it.red * 0.75f, it.green * 0.75f, it.blue * 0.75f, it.alpha) }
    Box(modifier.fillMaxWidth().height(56.dp + Edge)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .offset(y = Edge)
                .clip(ButtonShape)
                .background(edge)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .offset(y = if (pressed) Edge else 0.dp)
                .clip(ButtonShape)
                .background(Brush.horizontalGradient(fill))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                UckoIcon(icon, Modifier.size(20.dp), color = Color.White)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
    }
}
