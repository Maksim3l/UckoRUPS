package si.uckoquiz.app.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.ui.components.mascotEnabled
import si.uckoquiz.app.ui.theme.CorrectTone
import si.uckoquiz.app.ui.components.GradientButton
import si.uckoquiz.app.ui.components.UckoButton
import si.uckoquiz.app.ui.components.UckoIcon
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.components.UckoMascot
import si.uckoquiz.app.ui.components.UckoMood
import si.uckoquiz.app.ui.theme.UckoOrange
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.ui.theme.UckoRed


/** Zgornja vrstica lekcije: X za izhod, vrstica napredka v barvi predmeta, srčki. */
@Composable
fun LessonTopBar(progress: Float, hearts: Int, color: Color, onClose: () -> Unit, showHearts: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "✕",
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onClose)
                .padding(6.dp)
                .semantics { contentDescription = "Zapri lekcijo" },
        )
        Spacer(Modifier.width(10.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(50)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        // Boss level skrije srčke lekcije: igra ima svoja življenja.
        if (showHearts) {
            Spacer(Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Srčki: $hearts" },
            ) {
                UckoIcon(UckoIconType.HEART, Modifier.size(22.dp), color = UckoRed)
                Spacer(Modifier.width(4.dp))
                Text("$hearts", color = UckoRed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// nadpis nad nalogite (npr. IZBERI PRAVILNI ODGOVOR) i prashanjeto. */
@Composable
fun TaskHeader(label: String, prompt: String, color: Color) {
    Column(Modifier.fillMaxWidth()) {
        Text(label.uppercase(), color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(6.dp))
        Text(prompt, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun LessonBubble(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Razlaga (Figma 07). Z maskoto: Učko z naslovom v oblačku (kot prej).
 * Brez maskote (privzeto za študente): oznaka "Razlaga 1/3" v prelivu predmeta, naslov in kartica z besedilom,
 * poravnanim levo, kot v učbeniku; kartica se raztegne, če je korak daljši. Pod njo trak korakov razlage.
 */
@Composable
fun ExplanationPage(
    title: String,
    step: String,
    stepIndex: Int,
    stepCount: Int,
    color: Color,
    gradient: List<Color> = listOf(color, color),
) {
    Column(Modifier.fillMaxWidth()) {
        if (mascotEnabled()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                UckoMascot(Modifier.size(84.dp))
                Spacer(Modifier.width(8.dp))
                LessonBubble(title, Modifier.padding(top = 8.dp).weight(1f))
            }
        } else {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(gradient))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "RAZLAGA  ${stepIndex + 1}/$stepCount",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(20.dp))
        // Kartica s temnejšim spodnjim robom, kot kartice na učni poti.
        val shape = RoundedCornerShape(20.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.outline)
                .padding(bottom = 3.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, shape)
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(Brush.linearGradient(gradient)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${stepIndex + 1}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Korak ${stepIndex + 1} od $stepCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = color,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    step,
                    style = MaterialTheme.typography.titleMedium,
                    lineHeight = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        // Trak korakov: prebrani in trenutni koraki so v prelivu, naslednji sivi.
        Row(
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Korak ${stepIndex + 1} od $stepCount" },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(stepCount) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (i <= stepIndex) Brush.horizontalGradient(gradient)
                            else SolidColor(MaterialTheme.colorScheme.outline)
                        )
                )
            }
        }
    }
}

/**
 * Dolen tab koga ke se odgovori prasanje (Figma 12a pravilno, 12b napačno):
 * naslov, razlaga, vesel ali žalosten Učko in gumb NAPREJ v zeleni ali rdeči barvi
 */
@Composable
fun FeedbackPanel(correct: Boolean, title: String, text: String, onContinue: () -> Unit) {
    val tone = if (correct) CorrectTone else UckoRed
    val textColor = tone
    Column(
        Modifier
            .fillMaxWidth()
            .background(lerp(MaterialTheme.colorScheme.surface, tone, 0.12f))
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, style = MaterialTheme.typography.titleLarge)
                if (text.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (mascotEnabled()) {
                UckoMascot(Modifier.size(56.dp), mood = if (correct) UckoMood.HAPPY else UckoMood.SAD)
            }
        }
        Spacer(Modifier.height(14.dp))
        UckoButton(text = "Naprej", onClick = onContinue, color = tone)
    }
}

/** Gumb PREVERI v glavni barvi; onemogočen, dokler učenec ne izbere odgovora. */
@Composable
fun CheckButton(enabled: Boolean, onClick: () -> Unit) {
    UckoButton(text = "Preveri", onClick = onClick, enabled = enabled)
}

/** Gumb NAPREJ za razlago; s [colors] je v prelivu predmeta. */
@Composable
fun ContinueButton(onClick: () -> Unit, colors: List<Color>? = null) {
    if (colors != null) GradientButton(text = "Naprej", onClick = onClick, colors = colors)
    else UckoButton(text = "Naprej", onClick = onClick)
}

@Preview(showBackground = true)
@Composable
private fun FeedbackPreview() {
    UckoQuizTheme {
        Column {
            LessonTopBar(progress = 0.4f, hearts = 4, color = UckoOrange, onClose = {})
            FeedbackPanel(true, "Pravilno", "Pojedel je 3 od 8 kosov, torej 3/8.", onContinue = {})
            Spacer(Modifier.height(12.dp))
            FeedbackPanel(false, "Pravilni odgovor: 3/8", "Pojedel je 3 od 8 kosov, torej 3/8.", onContinue = {})
        }
    }
}
