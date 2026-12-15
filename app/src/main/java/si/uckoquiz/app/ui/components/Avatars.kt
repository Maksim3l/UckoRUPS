package si.uckoquiz.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import si.uckoquiz.app.R

/** Avatarji, ki si jih igralec izbere: Chad v različnih vlogah. Profil shrani [id]. */
enum class Avatar(val id: String, @DrawableRes val drawable: Int, val label: String) {
    ENGINEER("chad_engineer", R.drawable.avatar_chad_engineer, "Chad inženir"),
    PROGRAMMER("chad_programmer", R.drawable.avatar_chad_programmer, "Chad programer");

    companion object {
        fun byId(id: String): Avatar? = entries.firstOrNull { it.id == id }
    }
}

@Composable
fun AvatarImage(avatar: Avatar, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(avatar.drawable),
        contentDescription = avatar.label,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(CircleShape),
    )
}

/** Vrsta avatarjev za zamenjavo na profilu; izbrani ima obroč v primarni barvi. */
@Composable
fun AvatarPicker(selectedId: String, onSelect: (Avatar) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Avatar.entries.forEach { avatar ->
            val ring = if (avatar.id == selectedId) MaterialTheme.colorScheme.primary else Color.Transparent
            AvatarImage(
                avatar,
                Modifier
                    .size(64.dp)
                    .border(3.dp, ring, CircleShape)
                    .clickable { onSelect(avatar) },
            )
        }
    }
}
