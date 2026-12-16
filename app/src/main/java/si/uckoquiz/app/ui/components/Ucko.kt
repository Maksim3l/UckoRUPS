package si.uckoquiz.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import si.uckoquiz.app.R
import si.uckoquiz.app.ui.settings.LocalAppSettings

enum class UckoMood(@DrawableRes val drawable: Int, val description: String) {
    HAPPY(R.drawable.ucko_happy, "Chadko je vesel"),
    SAD(R.drawable.ucko_sad, "Chadko je žalosten"),
    CHEER(R.drawable.ucko_cheer, "Chadko navija"),
    DANCE(R.drawable.ucko_dance, "Chadko pleše"),
}

/** Ali naj se maskota prikaže (nastavitev "Prikaži maskoto Chadko"). */
@Composable
fun mascotEnabled(): Boolean = LocalAppSettings.current.showMascot

@Composable
fun UckoMascot(modifier: Modifier = Modifier, mood: UckoMood = UckoMood.HAPPY) {
    Image(
        painter = painterResource(mood.drawable),
        contentDescription = mood.description,
        contentScale = ContentScale.Fit,
        modifier = modifier.aspectRatio(1f),
    )
}
