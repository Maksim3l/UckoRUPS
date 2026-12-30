package si.uckoquiz.app.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import si.uckoquiz.app.domain.AdaptiveRules
import si.uckoquiz.app.domain.Chapter
import si.uckoquiz.app.domain.ContentRepository
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.LessonProgress
import si.uckoquiz.app.domain.Subject
import si.uckoquiz.app.domain.SubjectPlan
import si.uckoquiz.app.domain.UserProfile
import si.uckoquiz.app.ui.components.UckoIcon
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.components.UckoMascot
import si.uckoquiz.app.ui.components.mascotEnabled
import si.uckoquiz.app.ui.plan.PlanCard
import si.uckoquiz.app.ui.plan.StudyPlanStore
import si.uckoquiz.app.ui.sample.SampleContent
import si.uckoquiz.app.ui.settings.LocalAppSettings
import si.uckoquiz.app.ui.theme.LockedGrey
import si.uckoquiz.app.ui.theme.UckoGold
import si.uckoquiz.app.ui.theme.UckoOrange
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.ui.theme.UckoRed
import si.uckoquiz.app.ui.theme.subjectColor
import si.uckoquiz.app.ui.theme.subjectGradient

private val XpText = Color(0xFFD99A00)

// Drevo raste v desno: stolpec je korak na poti, lekcije z isto zahtevo stojijo v istem stolpcu ena pod drugo.
private val CardWidth = 148.dp
private val CardHeight = 76.dp
private val ColumnGap = 36.dp
private val ChapterGap = 28.dp
private val LaneGap = 18.dp
private val BandHeight = 58.dp
private val LanesTop = BandHeight + 18.dp
private val EdgePad = 20.dp
private val MascotSize = 72.dp
private val GateWidth = 44.dp
private val GateHeight = 26.dp

/** Učna pot predmeta, ponovitev napak in izpitni načrt, vse iz istega branja napredka. */
data class HomeData(
    val sections: List<PathSection>,
    val repeat: AdaptiveRules.RepeatSession?,
    val plan: SubjectPlan? = null,
)

/** Lekcije, ki na učni poti še niso opravljene. */
fun remainingLessons(sections: List<PathSection>): Int = sections.sumOf { s -> s.nodes.count { it.state != NodeState.DONE } }

/** Prva odklenjena lekcija, ki še ni opravljena; odpre jo gumb v izpitnem načrtu. */
fun nextLesson(sections: List<PathSection>): String? =
    sections.flatMap { it.nodes }.firstOrNull { it.state == NodeState.CURRENT }?.lessonId

@Composable
fun HomeRoute(
    profile: UserProfile,
    repository: ContentRepository,
    subjectId: String,
    onSelectSubject: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenRepeat: (AdaptiveRules.RepeatSession) -> Unit = {},
    onStartExam: (String) -> Unit = {},
    planStore: StudyPlanStore? = null,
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
            val sections = buildPath(chapters, lessons, progress, unlockAll)
            HomeData(
                sections = sections,
                repeat = AdaptiveRules.repeatSession(subjectId, lessons.values.flatten(), progress),
                plan = planStore?.startDay(subjectId, LocalDate.now(), remainingLessons(sections)),
            )
        }.getOrDefault(HomeData(emptyList(), null))
    }

    // Datum izpita se pokaže takoj, brez ponovnega branja vsebine.
    var editedPlan by remember(data) { mutableStateOf<SubjectPlan?>(null) }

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
        plan = editedPlan ?: data?.plan,
        onSetExamDate = { editedPlan = planStore?.setExamDate(subjectId, it) },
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
    plan: SubjectPlan? = null,
    onSetExamDate: (LocalDate?) -> Unit = {},
) {
    val color = subjectColor(selectedSubjectId)
    val gradient = subjectGradient(selectedSubjectId)
    Column(Modifier.fillMaxSize()) {
        StatsBar(profile)
        // Gumb za test je pri vsakem predmetu; brez nalog uvod v test to pove, glava pa ne skače.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SubjectPicker(subjects, selectedSubjectId, onSelectSubject, Modifier.weight(1f))
            ExamButton(gradient, onStartExam)
        }
        if (plan != null && !sections.isNullOrEmpty()) {
            PlanCard(
                plan = plan,
                remaining = remainingLessons(sections),
                color = color,
                onSetDate = onSetExamDate,
                onStartLesson = { nextLesson(sections)?.let(onOpenLesson) },
                onStartExam = onStartExam,
            )
        }
        if (repeat != null) RepeatCard(repeat.lesson.tasks.size, color) { onOpenRepeat(repeat) }
        when {
            sections == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = color)
            }
            sections.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Za ta predmet še ni lekcij.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> TechTree(sections, color, gradient, onOpenLesson)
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
        Stat(UckoIconType.BOLT, UckoGold, XpText, profile.xp.toString(), "Točke XP")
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

/** Gumb "Priprava na test": mešan test iz vseh poglavij izbranega predmeta z oceno od 5 do 10. */
@Composable
private fun ExamButton(gradient: List<Color>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .clip(shape)
            .background(Brush.linearGradient(gradient))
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

/** Ena lekcija na drevesu: kje stoji njena kartica in kateremu poglavju pripada. */
private data class TreeNode(val node: PathNode, val chapterIndex: Int, val x: Dp, val y: Dp)

/** Črta od zahtevane lekcije do lekcije, ki jo ta odklene. */
private data class TreeLink(val from: TreeNode, val to: TreeNode)

/** Pas z naslovom poglavja nad stolpci njegovih lekcij. */
private data class TreeBand(val number: Int, val chapter: Chapter, val x: Dp, val width: Dp)

private data class TreeLayout(
    val nodes: List<TreeNode>,
    val links: List<TreeLink>,
    val bands: List<TreeBand>,
    val width: Dp,
    val height: Dp,
    val mascotY: Dp,
)

/**
 * Razporedi lekcije v stolpce od leve proti desni. Lekcija stoji en stolpec desno od najbolj desne lekcije,
 * ki jo zahteva, zato lekcije z isto zahtevo pristanejo v istem stolpcu, ena pod drugo.
 * Vsako poglavje se začne desno od prejšnjega, poglavja loči večji razmik.
 */
private fun layoutTree(sections: List<PathSection>): TreeLayout {
    val column = mutableMapOf<String, Int>()
    val chapterColumns = mutableListOf<IntRange>()
    var nextColumn = 0
    sections.forEach { section ->
        val first = nextColumn
        section.nodes.forEach { node ->
            val afterRequired = (node.requires.mapNotNull { column[it] }.maxOrNull() ?: -1) + 1
            column[node.lessonId] = maxOf(first, afterRequired)
        }
        // Poglavje brez lekcij vseeno dobi svoj stolpec, da se številke poglavij ne zamaknejo.
        val last = section.nodes.maxOfOrNull { column.getValue(it.lessonId) } ?: first
        chapterColumns += first..last
        nextColumn = last + 1
    }

    val columnX = mutableMapOf<Int, Dp>()
    var x = EdgePad
    chapterColumns.forEachIndexed { index, range ->
        if (index > 0) x += ChapterGap
        range.forEach { c ->
            columnX[c] = x
            x += CardWidth + ColumnGap
        }
    }

    // Stolpec z več lekcijami je navpično sredinjen, tako da se veje razprejo in spet zberejo okoli sredine.
    val stacks = sections.flatMap { it.nodes }.groupBy { column.getValue(it.lessonId) }
    val tallest = stacks.values.maxOfOrNull { it.size } ?: 1
    val stackHeight = CardHeight * tallest + LaneGap * (tallest - 1)
    val middleTop = LanesTop + (stackHeight - CardHeight) / 2
    val nodes = sections.flatMapIndexed { index, section ->
        section.nodes.map { node ->
            val c = column.getValue(node.lessonId)
            val stack = stacks.getValue(c)
            val shift = stack.indexOf(node) - (stack.size - 1) / 2f
            TreeNode(node, index, columnX.getValue(c), middleTop + (CardHeight + LaneGap) * shift)
        }
    }

    val byId = nodes.associateBy { it.node.lessonId }
    val links = nodes.flatMap { to ->
        to.node.requires.mapNotNull { byId[it] }.filter { it.x < to.x }.map { from -> TreeLink(from, to) }
    }
    val bands = sections.mapIndexed { index, section ->
        val range = chapterColumns[index]
        val start = columnX.getValue(range.first)
        TreeBand(index + 1, section.chapter, start, columnX.getValue(range.last) + CardWidth - start)
    }
    val mascotY = LanesTop + stackHeight + 12.dp
    return TreeLayout(nodes, links, bands, width = x - ColumnGap + EdgePad, height = mascotY + MascotSize, mascotY = mascotY)
}

/** Učna pot kot drevo, ki raste v desno: poglavja so pasovi na vrhu, lekcije kartice, povezane s črtami. */
@Composable
private fun TechTree(sections: List<PathSection>, color: Color, gradient: List<Color>, onOpenLesson: (String) -> Unit) {
    val layout = remember(sections) { layoutTree(sections) }
    // Učko in "Začni" samo pri prvi lekciji na vrsti; vzporedne lekcije so odprte tudi brez tega.
    val highlighted = remember(layout) { layout.nodes.firstOrNull { it.node.state == NodeState.CURRENT } }
    // En prehod med poglavji na lekcijo, iz katere vodijo črte v naslednje poglavje.
    val gates = remember(layout) {
        layout.links.filter { it.from.chapterIndex != it.to.chapterIndex }.groupBy { it.from }.map { (from, out) ->
            ChapterGateSpot(
                x = (from.x + CardWidth + out.minOf { it.to.x }) / 2,
                y = from.y + CardHeight / 2,
                open = out.any { it.to.node.state != NodeState.LOCKED },
            )
        }
    }
    val horizontal = rememberScrollState()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewportWidth = maxWidth
        val viewportHeight = maxHeight
        // Ob odprtju se drevo pomakne tako, da je lekcija na vrsti na sredini zaslona.
        LaunchedEffect(layout, viewportWidth) {
            val target = highlighted ?: return@LaunchedEffect
            val offset = target.x + CardWidth / 2 - viewportWidth / 2
            horizontal.scrollTo(with(density) { offset.roundToPx() }.coerceAtLeast(0))
        }
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().heightIn(min = viewportHeight), contentAlignment = Alignment.Center) {
                Box(Modifier.horizontalScroll(horizontal).padding(vertical = 12.dp)) {
                    Box(Modifier.size(layout.width, layout.height)) {
                        TreeLinks(layout, color)
                        layout.bands.forEach { ChapterBand(it, gradient, scrollX = { horizontal.value }) }
                        gates.forEach { ChapterGate(it) }
                        layout.nodes.forEach { item ->
                            LessonCard(
                                item = item,
                                color = color,
                                gradient = gradient,
                                highlighted = item.node.lessonId == highlighted?.node?.lessonId,
                                onClick = { onOpenLesson(item.node.lessonId) },
                            )
                        }
                        if (highlighted != null && mascotEnabled()) {
                            UckoMascot(
                                Modifier
                                    .offset(highlighted.x + (CardWidth - MascotSize) / 2, layout.mascotY)
                                    .size(MascotSize)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Črte od zahtevanih lekcij: polne do odklenjenih lekcij, črtkane do zaklenjenih.
 * Črte iz iste lekcije si delijo začetek (veja se razpre), črte v isto lekcijo konec (veje se zberejo).
 */
@Composable
private fun BoxScope.TreeLinks(layout: TreeLayout, color: Color) {
    val lockedColor = LockedGrey.copy(alpha = 0.6f)
    // Najprej črtkane, nato polne, da skupni del veje ostane poln, če vodi vsaj v eno odklenjeno lekcijo.
    val links = remember(layout) { layout.links.sortedBy { it.to.node.state != NodeState.LOCKED } }
    Canvas(Modifier.matchParentSize()) {
        val corner = PathEffect.cornerPathEffect(14.dp.toPx())
        val dashed = PathEffect.chainPathEffect(
            outer = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 9.dp.toPx())),
            inner = corner,
        )
        links.forEach { (from, to) ->
            val startX = (from.x + CardWidth).toPx()
            val startY = (from.y + CardHeight / 2).toPx()
            val endX = to.x.toPx()
            val endY = (to.y + CardHeight / 2).toPx()
            val midX = (startX + endX) / 2
            val path = Path().apply {
                moveTo(startX, startY)
                lineTo(midX, startY)
                lineTo(midX, endY)
                lineTo(endX, endY)
            }
            val open = to.node.state != NodeState.LOCKED
            drawPath(
                path,
                if (open) color else lockedColor,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, pathEffect = if (open) corner else dashed),
            )
        }
    }
}

/** Pas poglavja. Naslov ostane na levem robu zaslona, dokler je pas viden, tudi ko se drevo pomakne. */
@Composable
private fun ChapterBand(band: TreeBand, gradient: List<Color>, scrollX: () -> Int) {
    var titleWidth by remember { mutableStateOf(0) }
    Box(
        Modifier
            .offset(x = band.x)
            .size(band.width, BandHeight)
            .clip(MaterialTheme.shapes.medium)
            .background(Brush.linearGradient(gradient))
            .semantics(mergeDescendants = true) { heading() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(
            Modifier
                .offset {
                    val room = (band.width - 28.dp).roundToPx() - titleWidth
                    IntOffset((scrollX() - band.x.roundToPx()).coerceIn(0, room.coerceAtLeast(0)), 0)
                }
                .onSizeChanged { titleWidth = it.width },
        ) {
            Text(
                "POGLAVJE ${band.number}",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
            Text(
                band.chapter.title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Kje stoji prehod v naslednje poglavje in ali je že odprt. */
private data class ChapterGateSpot(val x: Dp, val y: Dp, val open: Boolean)

/** Prehod v naslednje poglavje: koliko zvezdic potrebuje zadnja lekcija prejšnjega poglavja. */
@Composable
private fun ChapterGate(spot: ChapterGateSpot) {
    val shape = RoundedCornerShape(50)
    val content = if (spot.open) Color.White else LockedGrey
    Row(
        Modifier
            .offset(spot.x - GateWidth / 2, spot.y - GateHeight / 2)
            .size(GateWidth, GateHeight)
            .clip(shape)
            .background(if (spot.open) UckoGold else MaterialTheme.colorScheme.surface)
            .border(2.dp, if (spot.open) UckoGold else LockedGrey.copy(alpha = 0.6f), shape)
            .clearAndSetSemantics {
                contentDescription =
                    "Za naslednje poglavje potrebuješ ${starsText(STARS_TO_UNLOCK_CHAPTER)} v zadnji lekciji"
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UckoIcon(UckoIconType.STAR, Modifier.size(14.dp), color = content)
        Spacer(Modifier.width(2.dp))
        Text("$STARS_TO_UNLOCK_CHAPTER", color = content, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

/** Tožilnik: 1 zvezdico, 2 zvezdici, 3 zvezdice, 5 zvezdic. */
private fun starsText(count: Int): String = "$count " + when (count % 100) {
    1 -> "zvezdico"
    2 -> "zvezdici"
    3, 4 -> "zvezdice"
    else -> "zvezdic"
}

@Composable
private fun LessonCard(item: TreeNode, color: Color, gradient: List<Color>, highlighted: Boolean, onClick: () -> Unit) {
    val node = item.node
    // Zlato samo, če je bila lekcija rešena brez napake; sicer barva predmeta.
    val accent = if (node.perfect) UckoGold else color
    val icon = when {
        node.kind == NodeKind.BOSS -> UckoIconType.CASTLE
        node.kind == NodeKind.GAME -> UckoIconType.GAMEPAD
        node.state == NodeState.LOCKED -> UckoIconType.LOCK
        node.state == NodeState.CURRENT -> UckoIconType.PLAY
        else -> UckoIconType.CHECK
    }
    val stateText = when (node.state) {
        NodeState.LOCKED -> "zaklenjeno"
        NodeState.CURRENT -> "na vrsti"
        NodeState.DONE -> "opravljeno, ${node.stars} od 3 zvezdic"
    }
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outlineVariant
    val background: Brush
    val edge: Color
    val iconFill: Color
    val iconColor: Color
    val titleColor: Color
    when (node.state) {
        NodeState.LOCKED -> {
            background = SolidColor(surface)
            edge = outline
            iconFill = LockedGrey
            iconColor = Color.White
            titleColor = MaterialTheme.colorScheme.onSurfaceVariant
        }
        NodeState.CURRENT -> {
            background = Brush.linearGradient(gradient)
            edge = gradient.last().darker()
            iconFill = Color.White
            iconColor = color
            titleColor = Color.White
        }
        NodeState.DONE -> {
            background = SolidColor(surface)
            edge = accent
            iconFill = accent
            iconColor = Color.White
            titleColor = MaterialTheme.colorScheme.onSurface
        }
    }
    val shape = RoundedCornerShape(18.dp)

    if (highlighted) {
        Box(
            Modifier
                .offset(item.x - 6.dp, item.y - 6.dp)
                .size(CardWidth + 12.dp, CardHeight + 15.dp)
                .border(3.dp, color.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
        )
    }
    Box(Modifier.offset(item.x, item.y).size(CardWidth, CardHeight + 3.dp)) {
        // Temnejši spodnji rob da kartici videz gumba.
        Box(Modifier.offset(y = 3.dp).size(CardWidth, CardHeight).clip(shape).background(edge))
        Row(
            Modifier
                .size(CardWidth, CardHeight)
                .clip(shape)
                .background(background)
                .then(if (node.state == NodeState.CURRENT) Modifier else Modifier.border(2.dp, edge, shape))
                .clickable(enabled = node.state != NodeState.LOCKED, onClickLabel = "Odpri lekcijo", onClick = onClick)
                .semantics { contentDescription = "${node.title}, $stateText" }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(iconFill),
                contentAlignment = Alignment.Center,
            ) {
                UckoIcon(icon, Modifier.size(20.dp), color = iconColor, cutout = iconFill)
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f).clearAndSetSemantics { }) {
                Text(
                    node.title,
                    color = titleColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (node.state == NodeState.DONE) {
                    Spacer(Modifier.height(4.dp))
                    StarRow(node.stars)
                } else if (highlighted) {
                    Spacer(Modifier.height(4.dp))
                    Text("ZAČNI", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 1.sp)
                }
            }
        }
    }
}

@Composable
private fun StarRow(stars: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) { index ->
            UckoIcon(
                UckoIconType.STAR,
                Modifier.size(14.dp),
                color = if (index < stars) UckoGold else LockedGrey.copy(alpha = 0.4f),
            )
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

@Preview(showBackground = true, widthDp = 412, heightDp = 520)
@Composable
private fun TechTreeTwoChaptersPreview() {
    val first = SampleContent.chapters.first { it.subjectId == "bit" }
    val second = first.copy(id = "bit_sestevalniki", order = 2, title = "Seštevalniki")
    val lessons = SampleContent.lessons.groupBy { it.chapterId } + (
        second.id to listOf(
            Lesson(id = "bit_sestevalniki_01", subjectId = "bit", chapterId = second.id, order = 1, title = "Polovični seštevalnik"),
            Lesson(id = "bit_sestevalniki_02", subjectId = "bit", chapterId = second.id, order = 2, title = "Polni seštevalnik"),
        )
    )
    val progress = SampleContent.lessons.filter { it.chapterId == first.id }.associate { it.id to LessonProgress(stars = 3) }
    UckoQuizTheme {
        TechTree(buildPath(listOf(first, second), lessons, progress), subjectColor("bit"), subjectGradient("bit"), onOpenLesson = {})
    }
}
