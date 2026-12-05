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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
 * Brez maskote (privzeto za srednješolce): naslov z oznako "Razlaga 1/3" in kartica z besedilom,
 * poravnanim levo, kot v učbeniku; kartica se raztegne, če je korak daljši.
 */
@Composable
fun ExplanationPage(title: String, step: String, stepIndex: Int, stepCount: Int, color: Color) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (mascotEnabled()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                UckoMascot(Modifier.size(84.dp))
                Spacer(Modifier.width(8.dp))
                LessonBubble(title, Modifier.padding(top = 8.dp).weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "RAZLAGA  ${stepIndex + 1}/$stepCount",
                    color = color,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium)
            }
        }
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp)
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
                .padding(20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.width(3.dp).height(24.dp).clip(RoundedCornerShape(2.dp)).background(color))
                Spacer(Modifier.width(12.dp))
                Text(step, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(stepCount) { i ->
                Box(
                    Modifier
                        .size(width = if (i == stepIndex) 18.dp else 6.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(if (i == stepIndex) color else MaterialTheme.colorScheme.outline)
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

/** Gumb NAPREJ za razlago. */
@Composable
fun ContinueButton(onClick: () -> Unit) {
    UckoButton(text = "Naprej", onClick = onClick)
}

@Preview(showBackground = true)
@Composable
private fun FeedbackPreview() {
    UckoQuizTheme {
        Column {
            LessonTopBar(progress = 0.4f, hearts = 4, color = UckoOrange, onClose = {})
            FeedbackPanel(true, "Odlično!", "Pojedel je 3 od 8 kosov, torej 3/8.", onContinue = {})
            Spacer(Modifier.height(12.dp))
            FeedbackPanel(false, "Pravilni odgovor: 3/8", "Pojedel je 3 od 8 kosov, torej 3/8.", onContinue = {})
        }
    }
}
