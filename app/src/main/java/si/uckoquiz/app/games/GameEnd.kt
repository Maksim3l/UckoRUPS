package si.uckoquiz.app.games

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.ui.components.GradientButton
import si.uckoquiz.app.ui.components.UckoIcon
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.components.mascotEnabled
import si.uckoquiz.app.R

/** 1 to 3 stars from the share of correct answers (same rule for every game). */
fun starsFor(result: GameResult): Int {
    if (result.total == 0) return 0
    val share = result.correct.toFloat() / result.total
    return when {
        share >= 0.9f -> 3
        share >= 0.6f -> 2
        share > 0f -> 1
        else -> 0
    }
}

/**
 * End screen shared by every game (frame G0 in Figma). Nadaljuj hands the result back.
 * Enak slog kot zaslon rezultata lekcije: glava v prelivu z zvezdicami in natančnostjo, pod njo številke.
 * [title] in [detail] zamenjata privzeto besedilo (Matfab pove, ali je stopnja rešena in koliko je dostavljenega).
 */
@Composable
fun GameEnd(
    result: GameResult,
    onContinue: () -> Unit,
    title: String = "Igra končana",
    detail: String? = null,
    colors: List<Color>? = null,
) {
    val stars = starsFor(result)
    val percent = if (result.total == 0) 0 else result.correct * 100 / result.total
    val primary = MaterialTheme.colorScheme.primary
    val gradient = colors ?: listOf(primary, lerp(primary, Color.Black, 0.3f))
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(gradient))
                .drawBehind {
                    drawCircle(Color.White.copy(alpha = 0.10f), radius = size.width * 0.34f, center = Offset(size.width * 0.96f, 0f))
                    drawCircle(Color.White.copy(alpha = 0.07f), radius = size.width * 0.22f, center = Offset(0f, size.height))
                }
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (mascotEnabled()) {
                Image(
                    painter = painterResource(if (stars >= 2) R.drawable.ucko_happy else R.drawable.ucko_sad),
                    contentDescription = if (stars >= 2) "Chadko je vesel" else "Chadko je žalosten",
                    modifier = Modifier.size(96.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$stars od 3 zvezdic" },
            ) {
                repeat(3) { i ->
                    val middle = i == 1
                    UckoIcon(
                        UckoIconType.STAR,
                        Modifier
                            .padding(horizontal = 4.dp)
                            .padding(bottom = if (middle) 10.dp else 0.dp)
                            .size(if (middle) 56.dp else 44.dp),
                        color = if (i < stars) GameColors.Gold else Color.White.copy(alpha = 0.3f),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("$percent %", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EndStat(Icons.Rounded.TaskAlt, GameColors.Correct, "${result.correct} / ${result.total}", "Pravilno", Modifier.weight(1f))
            EndStat(Icons.Rounded.Timer, gradient.first(), formatTime(result.seconds), "Čas", Modifier.weight(1f))
        }
        Spacer(Modifier.height(24.dp))
        GradientButton(text = "Nadaljuj", onClick = onContinue, colors = gradient)
    }
}

@Composable
private fun EndStat(icon: ImageVector, tint: Color, value: String, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$label: $value" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
