package si.uckoquiz.app.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.AdaptiveRules
import si.uckoquiz.app.domain.Chapter
import si.uckoquiz.app.domain.ContentRepository
import si.uckoquiz.app.domain.Subject
import si.uckoquiz.app.domain.UserProfile
import si.uckoquiz.app.ui.components.UckoIcon
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.components.UckoMascot
import si.uckoquiz.app.ui.components.mascotEnabled
import si.uckoquiz.app.ui.sample.SampleContent
import si.uckoquiz.app.ui.settings.LocalAppSettings
import si.uckoquiz.app.ui.theme.LockedGrey
import si.uckoquiz.app.ui.theme.UckoGold
import si.uckoquiz.app.ui.theme.UckoHighSchool
import si.uckoquiz.app.ui.theme.UckoOrange
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.ui.theme.UckoRed
import si.uckoquiz.app.ui.theme.subjectColor

//cik-cak prikaz na krugovi
private val ZIGZAG = listOf(0, 40, 70, 40, 0, -40, -70, -40)

private val StarText = Color(0xFFD99A00)
private val NodeSize = 64.dp
private val BossSize = 80.dp
private val SideSlot = 64.dp

/** Učna pot predmeta in ponovitev napak, oboje iz istega branja napredka. */
data class HomeData(val sections: List<PathSection>, val repeat: AdaptiveRules.RepeatSession?)

@Composable
fun HomeRoute(
    profile: UserProfile,
    repository: ContentRepository,
    subjectId: String,
    onSelectSubject: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenRepeat: (AdaptiveRules.RepeatSession) -> Unit = {},
    onStartExam: (String) -> Unit = {},
) {

    val subjects by produceState(initialValue = emptyList<Subject>(), repository) {
        value = runCatching { repository.getSubjects() }.getOrDefault(emptyList())
    }
    val unlockAll = LocalAppSettings.current.devUnlockAll
    val data by produceState<HomeData?>(initialValue = null, repository, subjectId, unlockAll) {
        value = null
        value = runCatching {
            val chapters = repository.getChapters(subjectId)
            val lessons = chapters.associate { it.id to repository.getLessons(it.id) }
            val progress = repository.getProgress()
            HomeData(
                sections = buildPath(chapters, lessons, progress, unlockAll),
                repeat = AdaptiveRules.repeatSession(subjectId, lessons.values.flatten(), progress),
            )
        }.getOrDefault(HomeData(emptyList(), null))
    }

    HomeScreen(
        profile = profile,
        subjects = subjects,
        selectedSubjectId = subjectId,
        onSelectSubject = onSelectSubject,
        sections = data?.sections,
        onOpenLesson = onOpenLesson,
        repeat = data?.repeat,
        onOpenRepeat = onOpenRepeat,
        onStartExam = { onStartExam(subjectId) },
    )
}

@Composable
fun HomeScreen(
    profile: UserProfile,
    subjects: List<Subject>,
    selectedSubjectId: String,
    onSelectSubject: (String) -> Unit,
    sections: List<PathSection>?,
    onOpenLesson: (String) -> Unit,
    repeat: AdaptiveRules.RepeatSession? = null,
    onOpenRepeat: (AdaptiveRules.RepeatSession) -> Unit = {},
    onStartExam: () -> Unit = {},
) {
    val color = subjectColor(selectedSubjectId)
    Column(Modifier.fillMaxSize()) {
        StatsBar(profile)
        // Gumb za test je pri vsakem predmetu; brez nalog uvod v test to pove, glava pa ne skače.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SubjectPicker(subjects, selectedSubjectId, onSelectSubject, Modifier.weight(1f))
            ExamButton(color, onStartExam)
        }
        if (repeat != null) RepeatCard(repeat.lesson.tasks.size, color) { onOpenRepeat(repeat) }
        when {
            sections == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = color)
            }
            sections.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Za ta predmet še ni lekcij.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> LearningPathList(sections, color, onOpenLesson)
        }
    }
}

/** Vabilo k ponovitvi nalog, ki jih je učenec zgrešil; pokaže se samo, kadar je kaj ponavljati. */
@Composable
private fun RepeatCard(taskCount: Int, color: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.12f))
            .border(2.dp, color.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UckoMascot(Modifier.size(40.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Ponovi, kar ti ne gre", fontWeight = FontWeight.Bold)
            Text(
                if (taskCount == 1) "1 naloga iz tvojih napak" else "$taskCount nalog iz tvojih napak",
                fontSize = 13.sp,
                color = LockedGrey,
            )
        }
        Text("PONOVI", color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun RepeatCardPreview() {
    UckoQuizTheme {
        RepeatCard(taskCount = 5, color = UckoOrange, onClick = {})
    }
}

@Composable
private fun StatsBar(profile: UserProfile) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Stat(UckoIconType.DROP, UckoOrange, UckoOrange, profile.streak.toString(), "Dnevni niz")
        Stat(UckoIconType.STAR, UckoGold, StarText, profile.xp.toString(), "Točke XP")
        Stat(UckoIconType.HEART, UckoRed, UckoRed, profile.hearts.toString(), "Srčki")
    }
}

@Composable
private fun Stat(icon: UckoIconType, iconColor: Color, textColor: Color, value: String, description: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$description: $value" },
    ) {
        UckoIcon(icon, Modifier.size(22.dp), color = iconColor)
        Spacer(Modifier.width(4.dp))
        Text(value, color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

/** Izbira predmeta: kartica čez širino vrstice; meni ima enako širino in kljukico pri izbranem predmetu. */
@Composable
private fun SubjectPicker(subjects: List<Subject>, selectedId: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    var width by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    val selectedName = subjects.firstOrNull { it.id == selectedId }?.name ?: ""
    val shape = RoundedCornerShape(16.dp)
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { width = with(density) { it.width.toDp() } }
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .clickable(onClickLabel = "Izberi predmet") { expanded = true }
                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(subjectColor(selectedId)))
            Spacer(Modifier.width(10.dp))
            Text(
                selectedName,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(arrow),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(width),
            offset = DpOffset(0.dp, 6.dp),
            shape = shape,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            subjects.forEach { subject ->
                val selected = subject.id == selectedId
                DropdownMenuItem(
                    text = {
                        Text(
                            subject.name,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = { Box(Modifier.size(12.dp).clip(CircleShape).background(subjectColor(subject.id))) },
                    trailingIcon = if (selected) {
                        { Icon(Icons.Rounded.Check, contentDescription = "izbrano", tint = subjectColor(subject.id)) }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelect(subject.id)
                    },
                )
            }
        }
    }
}

/** Gumb "Priprava na test": mešan test iz vseh poglavij izbranega predmeta z oceno 1–5. */
@Composable
private fun ExamButton(color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .clip(shape)
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Priprava na test" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Test", fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
    }
}

private sealed interface PathRow {
    data class Header(val number: Int, val chapter: Chapter) : PathRow
    data class Node(val node: PathNode, val position: Int) : PathRow
}

@Composable
private fun LearningPathList(sections: List<PathSection>, color: Color, onOpenLesson: (String) -> Unit) {
    val rows = remember(sections) {
        buildList<PathRow> {
            var position = 0
            sections.forEachIndexed { index, section ->
                add(PathRow.Header(index + 1, section.chapter))
                section.nodes.forEach { add(PathRow.Node(it, position++)) }
            }
        }
    }
    val listState = rememberLazyListState()
    // Ob odprtju se pot pomakne do lekcije ki je na vrsti.
    LaunchedEffect(rows) {
        val current = rows.indexOfFirst { it is PathRow.Node && it.node.state == NodeState.CURRENT }
        if (current > 0) listState.scrollToItem(current - 1)
    }
    // Učko in "ZAČNI" samo pri prvi lekciji na vrsti (v razvijalskem načinu je odklenjenih več hkrati).
    val highlightedId = remember(rows) {
        rows.firstNotNullOfOrNull { row -> (row as? PathRow.Node)?.node?.takeIf { it.state == NodeState.CURRENT }?.lessonId }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
    ) {
        items(rows, key = { row ->
            when (row) {
                is PathRow.Header -> "h_${row.chapter.id}"
                is PathRow.Node -> row.node.lessonId
            }
        }) { row ->
            when (row) {
                is PathRow.Header -> ChapterHeader(row.number, row.chapter.title, color, row.chapter.highSchool)
                is PathRow.Node -> PathNodeItem(
                    node = row.node,
                    offsetDp = ZIGZAG[row.position % ZIGZAG.size],
                    color = color,
                    highlighted = row.node.lessonId == highlightedId,
                    onClick = { onOpenLesson(row.node.lessonId) },
                )
            }
        }
    }
}

@Composable
private fun ChapterHeader(number: Int, title: String, color: Color, highSchool: Boolean = false) {
    val background = if (highSchool) UckoHighSchool else color
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (highSchool) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.22f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    "SREDNJA ŠOLA",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        Text("POGLAVJE $number", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
        Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun PathNodeItem(node: PathNode, offsetDp: Int, color: Color, highlighted: Boolean = true, onClick: () -> Unit) {
    val fill = when (node.state) {
        NodeState.LOCKED -> LockedGrey
        NodeState.CURRENT -> color
        // Zlato samo, če je bila lekcija rešena brez napake; sicer barva predmeta.
        NodeState.DONE -> if (node.perfect) UckoGold else color
    }
    val icon = when {
        node.kind == NodeKind.BOSS -> UckoIconType.CASTLE
        node.kind == NodeKind.GAME -> UckoIconType.GAMEPAD
        node.state == NodeState.LOCKED -> UckoIconType.LOCK
        node.state == NodeState.CURRENT -> UckoIconType.STAR
        else -> UckoIconType.CHECK
    }
    val size = if (node.kind == NodeKind.BOSS) BossSize else NodeSize
    val stateText = when (node.state) {
        NodeState.LOCKED -> "zaklenjeno"
        NodeState.CURRENT -> "na vrsti"
        NodeState.DONE -> "opravljeno, ${node.stars} od 3 zvezdic"
    }
    val isCurrent = node.state == NodeState.CURRENT && highlighted
    // "ZAČNI" je na strani, ki je bližje sredini; Učko pa na nasprotni strani zaslona.
    val bubbleOnRight = offsetDp >= 0

    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        if (isCurrent && mascotEnabled()) {
            UckoMascot(
                Modifier
                    .align(if (bubbleOnRight) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 16.dp)
                    .size(72.dp)
            )
        }
        Row(
            Modifier
                .offset(x = offsetDp.dp)
                .semantics(mergeDescendants = true) { contentDescription = "${node.title}, $stateText" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(SideSlot), contentAlignment = Alignment.CenterEnd) {
                if (isCurrent && !bubbleOnRight) StartBubble(color)
            }
            Spacer(Modifier.width(6.dp))
            if (isCurrent) {
                Box(Modifier.border(3.dp, color.copy(alpha = 0.45f), CircleShape).padding(5.dp)) {
                    NodeCircle(fill, icon, size, enabled = true, onClick = onClick)
                }
            } else {
                NodeCircle(fill, icon, size, enabled = node.state != NodeState.LOCKED, onClick = onClick)
            }
            Spacer(Modifier.width(6.dp))
            Box(Modifier.width(SideSlot), contentAlignment = Alignment.CenterStart) {
                if (isCurrent && bubbleOnRight) StartBubble(color)
            }
        }
    }
}

@Composable
private fun StartBubble(color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text("Začni", color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun NodeCircle(fill: Color, icon: UckoIconType, size: Dp, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(width = size, height = size + 3.dp)) {
        Box(
            Modifier
                .size(size)
                .offset(y = 3.dp)
                .clip(CircleShape)
                .background(fill.darker())
        )
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(fill)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            UckoIcon(icon, Modifier.size(size * 0.5f), color = Color.White, cutout = fill)
        }
    }
}

private fun Color.darker(factor: Float = 0.8f) = Color(red * factor, green * factor, blue * factor, alpha)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeScreenPreview() {
    val chapters = SampleContent.chapters.filter { it.subjectId == "bit" }
    val lessons = SampleContent.lessons.groupBy { it.chapterId }
    UckoQuizTheme {
        HomeScreen(
            profile = UserProfile(displayName = "Maja", avatar = "blue", xp = 120, streak = 4, hearts = 5),
            subjects = SampleContent.subjects,
            selectedSubjectId = "bit",
            onSelectSubject = {},
            sections = buildPath(chapters, lessons, SampleContent.demoProgress),
            onOpenLesson = {},
        )
    }
}
