package si.uckoquiz.app.ui.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.BuildConfig
import si.uckoquiz.app.domain.ContentRepository
import si.uckoquiz.app.domain.LessonProgress
import si.uckoquiz.app.domain.UserProfile
import si.uckoquiz.app.ui.components.Avatar
import si.uckoquiz.app.ui.components.AvatarImage
import si.uckoquiz.app.ui.components.AvatarPicker
import si.uckoquiz.app.ui.components.UckoIcon
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.settings.AppSettings
import si.uckoquiz.app.ui.settings.REMINDER_TIMES
import si.uckoquiz.app.ui.theme.UckoBlue
import si.uckoquiz.app.ui.theme.UckoGold
import si.uckoquiz.app.ui.theme.UckoOrange
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.ui.theme.UckoRed
import si.uckoquiz.app.ui.theme.subjectGradient

private val CheckGreen = Color(0xFF58A700)
private val DevGrey = listOf(Color(0xFF64748B), Color(0xFF475569))
private val CardShape = RoundedCornerShape(20.dp)

/** Dnevni cilji, ki jih lahko izbere učenec (enako kot pri uvodu). */
val DAILY_GOAL_OPTIONS = listOf(5, 10, 15)

/* pravila (brez Androida, testirana) */

/** XP za en nivo: 250 XP = nov nivo (0–249 XP je nivo 1). */
const val XP_PER_LEVEL = 250

fun levelFor(xp: Int): Int = 1 + xp.coerceAtLeast(0) / XP_PER_LEVEL

/** Številke na profilu, izračunane iz napredka lekcij. */
data class ProfileStats(val lessonsDone: Int, val stars: Int)

fun profileStats(progress: Map<String, LessonProgress>): ProfileStats = ProfileStats(
    lessonsDone = progress.values.count { it.stars > 0 },
    stars = progress.values.sumOf { it.stars.coerceIn(0, 3) },
)

/* zasloni */

/** Zavihek Profil: naloži napredek in pokaže profil v prelivu izbranega predmeta ([accent]). */
@Composable
fun ProfileRoute(
    profile: UserProfile,
    repository: ContentRepository,
    accent: List<Color>,
    onProfileChange: (UserProfile) -> Unit,
) {
    val stats by produceState(initialValue = ProfileStats(0, 0), repository) {
        value = runCatching { profileStats(repository.getProgress()) }.getOrDefault(ProfileStats(0, 0))
    }
    ProfileScreen(profile, stats, accent, onProfileChange)
}

/**
 * Profil: glava v prelivu predmeta z avatarjem in napredkom do naslednje ravni, pod njo štiri številke.
 * Nastavitve so samo na svojem zavihku, da se seznam ne ponavlja.
 */
@Composable
fun ProfileScreen(
    profile: UserProfile,
    stats: ProfileStats,
    accent: List<Color>,
    onProfileChange: (UserProfile) -> Unit,
) {
    var pickingAvatar by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        ProfileHero(profile, accent, onAvatarClick = { pickingAvatar = !pickingAvatar })
        AnimatedVisibility(pickingAvatar) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(CardShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Izberi avatar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                AvatarPicker(profile.avatar, onSelect = {
                    onProfileChange(profile.copy(avatar = it.id))
                    pickingAvatar = false
                })
            }
        }
        Spacer(Modifier.height(24.dp))
        SectionLabel("STATISTIKA")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(Icons.Rounded.LocalFireDepartment, listOf(UckoOrange, UckoOrange), "${profile.streak}", "Niz dni", Modifier.weight(1f))
            StatTile(Icons.Rounded.Bolt, accent, "${profile.xp}", "Skupni XP", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(Icons.Rounded.TaskAlt, listOf(CheckGreen, CheckGreen), "${stats.lessonsDone}", "Lekcije", Modifier.weight(1f))
            StatTile(Icons.Rounded.Star, listOf(UckoGold, UckoGold), "${stats.stars}", "Zvezdice", Modifier.weight(1f))
        }
    }
}

/** Glava profila: avatar (dotik ga zamenja), ime, raven in trak do naslednje ravni. */
@Composable
private fun ProfileHero(profile: UserProfile, accent: List<Color>, onAvatarClick: () -> Unit) {
    val level = levelFor(profile.xp)
    val intoLevel = profile.xp.coerceAtLeast(0) % XP_PER_LEVEL
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(accent))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.10f), radius = size.width * 0.34f, center = Offset(size.width * 0.96f, 0f))
                drawCircle(Color.White.copy(alpha = 0.07f), radius = size.width * 0.22f, center = Offset(0f, size.height))
            }
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ProfileAvatar(
                profile.avatar,
                Modifier
                    .size(92.dp)
                    .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Zamenjaj avatar", onClick = onAvatarClick),
            )
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = accent.first(), modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            profile.displayName.ifBlank { "Študent" },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("Raven $level", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f))
                .semantics { contentDescription = "Do ravni ${level + 1} še ${XP_PER_LEVEL - intoLevel} XP" }
        ) {
            Box(
                Modifier
                    .fillMaxWidth(intoLevel / XP_PER_LEVEL.toFloat())
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("$intoLevel / $XP_PER_LEVEL XP", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.weight(1f))
            Text("do ravni ${level + 1}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

/** Kartica s številko (Niz dni, Skupni XP, Lekcije, Zvezdice). */
@Composable
private fun StatTile(icon: ImageVector, tint: List<Color>, value: String, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$label: $value" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** Zavihek Nastavitve: račun, nastavitve v skupinah in odjava; poudarki v prelivu izbranega predmeta ([accent]). */
@Composable
fun SettingsScreen(
    profile: UserProfile,
    settings: AppSettings,
    accent: List<Color>,
    onSettingsChange: (AppSettings) -> Unit,
    onProfileChange: (UserProfile) -> Unit,
    onSignOut: () -> Unit = {},
) {
    var confirmSignOut by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            "Nastavitve",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp),
        )
        Spacer(Modifier.height(16.dp))
        AccountCard(profile)
        Spacer(Modifier.height(24.dp))

        SettingsGroup("UČENJE") {
            SettingRow(Icons.Rounded.Flag, accent, "Dnevni cilj", "Koliko časa na dan") {
                ChoiceChip(
                    value = "${profile.dailyGoal} min",
                    options = DAILY_GOAL_OPTIONS.map { "$it min" },
                    description = "Dnevni cilj ${profile.dailyGoal} minut, spremeni",
                    checkTint = accent.last(),
                ) { onProfileChange(profile.copy(dailyGoal = DAILY_GOAL_OPTIONS[it])) }
            }
            GroupDivider()
            SwitchRow(Icons.Rounded.Notifications, accent, "Dnevni opomnik", "Da ne izgubiš niza", settings.reminders) {
                onSettingsChange(settings.copy(reminders = it))
            }
            AnimatedVisibility(settings.reminders) {
                Column {
                    GroupDivider()
                    SettingRow(Icons.Rounded.Schedule, accent, "Ura opomnika") {
                        ChoiceChip(
                            value = settings.reminderTime,
                            options = REMINDER_TIMES,
                            description = "Čas opomnika ${settings.reminderTime}, spremeni",
                            checkTint = accent.last(),
                        ) { onSettingsChange(settings.copy(reminderTime = REMINDER_TIMES[it])) }
                    }
                }
            }
        }

        SettingsGroup("VIDEZ IN ZVOK") {
            SwitchRow(Icons.Rounded.DarkMode, accent, "Temni način", null, settings.darkMode) {
                onSettingsChange(settings.copy(darkMode = it))
            }
            GroupDivider()
            SwitchRow(Icons.Rounded.EmojiEmotions, accent, "Maskota Chadko", "Na učni poti in v lekcijah", settings.showMascot) {
                onSettingsChange(settings.copy(showMascot = it))
            }
            GroupDivider()
            SwitchRow(Icons.AutoMirrored.Rounded.VolumeUp, accent, "Zvok", null, settings.sound) {
                onSettingsChange(settings.copy(sound = it))
            }
        }

        // Samo v debug buildu: za testiranje vsebine brez opravljanja prejšnjih nivojev
        if (BuildConfig.DEBUG) {
            SettingsGroup("RAZVIJALEC") {
                SwitchRow(Icons.Rounded.LockOpen, DevGrey, "Odkleni vse nivoje", "Samo v razvojni različici", settings.devUnlockAll) {
                    onSettingsChange(settings.copy(devUnlockAll = it))
                }
            }
        }

        SettingsGroup(null) {
            SettingRow(
                Icons.AutoMirrored.Rounded.Logout,
                listOf(UckoRed, UckoRed),
                "Odjava",
                titleColor = UckoRed,
                modifier = Modifier.clickable { confirmSignOut = true },
            )
        }
        Text(
            "Chadko ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Odjava") },
            text = { Text("Se res želiš odjaviti? Tvoj napredek ostane shranjen v računu.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    onSignOut()
                }) { Text("Odjavi me", color = UckoRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("Prekliči") }
            },
        )
    }
}

/** Kartica računa na vrhu nastavitev: avatar, ime, raven in XP. */
@Composable
private fun AccountCard(profile: UserProfile) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileAvatar(profile.avatar, Modifier.size(52.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                profile.displayName.ifBlank { "Študent" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Raven ${levelFor(profile.xp)} · ${profile.xp} XP",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

/** Skupina nastavitev: oznaka nad zaobljeno kartico z vrsticami. */
@Composable
private fun SettingsGroup(title: String?, content: @Composable ColumnScope.() -> Unit) {
    if (title != null) SectionLabel(title)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface),
        content = content,
    )
    Spacer(Modifier.height(20.dp))
}

/** Črta med vrsticami, zamaknjena za ikono. */
@Composable
private fun GroupDivider() {
    HorizontalDivider(Modifier.padding(start = 66.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
}

/** Vrstica nastavitve: barvna ikona, naslov z razlago in kontrola na desni. */
@Composable
private fun SettingRow(
    icon: ImageVector,
    tint: List<Color>,
    title: String,
    subtitle: String? = null,
    titleColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint, 36.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (titleColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else titleColor,
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

/** Vrstica s stikalom: dotik kjerkoli v vrstici preklopi stikalo. */
@Composable
private fun SwitchRow(
    icon: ImageVector,
    tint: List<Color>,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingRow(
        icon, tint, title, subtitle,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = tint.first(),
                checkedThumbColor = Color.White,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

/** Izbira vrednosti (dnevni cilj, ura opomnika): tabletka z vrednostjo, ki odpre meni s kljukico pri izbrani. */
@Composable
private fun ChoiceChip(
    value: String,
    options: List<String>,
    description: String,
    checkTint: Color,
    onPick: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { open = true }
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                .semantics(mergeDescendants = true) { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(value, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            options.forEachIndexed { index, option ->
                val selected = option == value
                DropdownMenuItem(
                    text = { Text(option, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                    trailingIcon = if (selected) {
                        { Icon(Icons.Rounded.Check, contentDescription = "izbrano", tint = checkTint) }
                    } else null,
                    onClick = {
                        open = false
                        onPick(index)
                    },
                )
            }
        }
    }
}

/** Bela ikona na zaobljenem kvadratu v prelivu (ali eni barvi, če sta barvi enaki). */
@Composable
private fun IconTile(icon: ImageVector, colors: List<Color>, size: Dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

/**
 * Avatar: Chad iz uvoda ([Avatar]), barvni krog z ikono osebe (id barve iz Figme, npr. "blue")
 * ali emoji živali iz starejših profilov; prazno = moder krog.
 */
@Composable
private fun ProfileAvatar(avatar: String, modifier: Modifier = Modifier) {
    Avatar.byId(avatar)?.let {
        AvatarImage(it, modifier)
        return
    }
    val colorById = mapOf(
        "orange" to Color(0xFFF7A04F), "blue" to UckoBlue, "green" to Color(0xFF4FBF7A),
        "purple" to Color(0xFFA779E0), "pink" to Color(0xFFF48FB1), "teal" to Color(0xFF7FD3C6),
    )
    val circleColor = colorById[avatar]
    val isEmoji = circleColor == null && avatar.isNotBlank()
    Box(
        modifier
            .clip(CircleShape)
            .background(circleColor ?: if (isEmoji) Color(0xFFFFF3E6) else UckoBlue)
            .semantics { contentDescription = "Avatar" },
        contentAlignment = Alignment.Center,
    ) {
        if (isEmoji) {
            Text(avatar, fontSize = 44.sp)
        } else {
            UckoIcon(UckoIconType.PERSON, Modifier.size(52.dp), color = Color.White)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ProfilePreview() {
    var profile by remember { mutableStateOf(UserProfile(displayName = "Maja", avatar = "blue", xp = 560, streak = 4, dailyGoal = 10)) }
    UckoQuizTheme {
        ProfileScreen(profile, ProfileStats(lessonsDone = 12, stars = 27), subjectGradient("bit")) { profile = it }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SettingsPreview() {
    var settings by remember { mutableStateOf(AppSettings()) }
    var profile by remember { mutableStateOf(UserProfile(displayName = "Maja", avatar = "blue", xp = 560, streak = 4, dailyGoal = 10)) }
    UckoQuizTheme(darkTheme = settings.darkMode) {
        SettingsScreen(profile, settings, subjectGradient("bit"), { settings = it }, { profile = it })
    }
}
