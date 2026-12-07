package si.uckoquiz.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import si.uckoquiz.app.data.FirebaseAuthRepository
import si.uckoquiz.app.data.FirestoreProfileRepository
import si.uckoquiz.app.domain.AdaptiveRules
import si.uckoquiz.app.domain.AuthRepository
import si.uckoquiz.app.domain.ContentRepository
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.UserProfile
import si.uckoquiz.app.domain.newerProfile
import si.uckoquiz.app.ui.auth.SignInRoute
import si.uckoquiz.app.ui.exam.ExamRoute
import si.uckoquiz.app.ui.home.HomeRoute
import si.uckoquiz.app.ui.lesson.LessonOutcome
import si.uckoquiz.app.ui.lesson.LessonRoute
import si.uckoquiz.app.ui.onboarding.LocalProfileStore
import si.uckoquiz.app.ui.onboarding.OnboardingScreen
import si.uckoquiz.app.ui.profile.ProfileRoute
import si.uckoquiz.app.ui.profile.SettingsScreen
import si.uckoquiz.app.ui.progress.NoHeartsScreen
import si.uckoquiz.app.ui.progress.ProgressRules
import si.uckoquiz.app.ui.result.ResultScreen
import si.uckoquiz.app.ui.result.ReviewItem
import si.uckoquiz.app.ui.result.reviewItems
import si.uckoquiz.app.ui.components.UckoIcon
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.sample.SampleContentRepository
import si.uckoquiz.app.ui.settings.AppSettings
import si.uckoquiz.app.ui.settings.LocalAppSettings
import si.uckoquiz.app.ui.settings.SettingsStore
import si.uckoquiz.app.ui.subjects.SubjectsRoute
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.data.FirestoreContentRepository
import si.uckoquiz.app.ui.settings.ReminderEffect
import java.time.LocalDate


// Zavihki z narisanimi ikonami (namesto emojijev): enoten, bolj umirjen videz za srednješolce.
enum class Tab(val label: String, val icon: UckoIconType) {
    HOME("Domov", UckoIconType.HOME),
    SUBJECTS("Predmeti", UckoIconType.BOOK),
    PROFILE("Profil", UckoIconType.PERSON),
    SETTINGS("Nastavitve", UckoIconType.GEAR),
}

// Vstop v aplikacijo: prijava, ob prvem zagonu uvod, nato zavihki. Nastavitve (temni način, zvok) veljajo za vse zaslone.
@Composable
fun UckoApp() {
    val context = LocalContext.current
    val auth: AuthRepository = remember { FirebaseAuthRepository() }
    // Anonimen uporabnik (starejše namestitve) se mora prijaviti; z registracijo obdrži svoj napredek.
    var user by remember { mutableStateOf(auth.currentUser?.takeUnless { it.isAnonymous }) }
    // Vsak prijavljen uporabnik ima svoj profil na telefonu.
    val uid = user?.uid
    val store = remember(uid) { uid?.let { LocalProfileStore(context, it) } }
    val settingsStore = remember { SettingsStore(context) }
    val cloud = remember(uid) { uid?.let { FirestoreProfileRepository(it) } }
    val scope = rememberCoroutineScope()
    // Ob odprtju: nov dan napolni srčke, niz se prekine, če včeraj ni bilo učenja (UQ-38).
    var profile by remember(uid) {
        mutableStateOf(store?.load()?.let { ProgressRules.refreshForToday(it, LocalDate.now()) }?.also { store?.save(it) })
    }
    // Profil je tudi v oblaku (users/{uid}), da ga uporabnik ima na vsakem telefonu.
    // Brez profila na telefonu se uvod pokaže šele, ko je jasno, da ga ni niti v oblaku.
    var cloudChecked by remember(uid) { mutableStateOf(false) }
    LaunchedEffect(uid) {
        if (cloud == null) return@LaunchedEffect
        val remote = runCatching { cloud.load() }
        val chosen = newerProfile(profile, remote.getOrNull())?.let { ProgressRules.refreshForToday(it, LocalDate.now()) }
        if (chosen != null) {
            store?.save(chosen)
            profile = chosen
            // Če branje ni uspelo (brez povezave), telefon ne sme prepisati morda novejšega profila v oblaku.
            if (remote.isSuccess && chosen != remote.getOrNull()) runCatching { cloud.save(chosen) }
        }
        cloudChecked = true
    }
    fun saveProfile(newProfile: UserProfile) {
        store?.save(newProfile)
        profile = newProfile
        scope.launch { runCatching { cloud?.save(newProfile) } }
    }
    var settings by remember { mutableStateOf(settingsStore.load()) }
    ReminderEffect(profileReady = user != null && profile != null, settings = settings)

    UckoQuizTheme(darkTheme = settings.darkMode) {
        CompositionLocalProvider(LocalAppSettings provides settings) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val current = profile
                if (user == null) {
                    SignInRoute(auth, onSignedIn = { user = it })
                } else if (current == null && !cloudChecked) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (current == null) {
                    OnboardingScreen(onFinish = { saveProfile(it) })
                } else {
                    MainTabs(
                        profile = current,
                        settings = settings,
                        onSettingsChange = {
                            settingsStore.save(it)
                            settings = it
                        },
                        onProfileChange = { saveProfile(it) },
                        // Odjava: profil in stanje zavihkov sta vezana na uid, zato se ob tem pozabita.
                        onSignOut = {
                            auth.signOut()
                            user = null
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun MainTabs(
    profile: UserProfile,
    settings: AppSettings = AppSettings(),
    onSettingsChange: (AppSettings) -> Unit = {},
    onProfileChange: (UserProfile) -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    var currentTab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var openLessonId by rememberSaveable { mutableStateOf<String?>(null) }
    // Izbrani predmet si delita Domov in Predmeti (dotik kartice odpre pot tega predmeta).
    var subjectId by rememberSaveable { mutableStateOf("mat") }

    val repository: ContentRepository = remember { FirestoreContentRepository() }
    val scope = rememberCoroutineScope()

    // Izid zadnje lekcije (id lekcije in izid); dokler ni null, se kaže zaslon rezultata.
    var result by remember { mutableStateOf<Pair<String, LessonOutcome>?>(null) }
    // Vaja = ponavljanje že opravljene lekcije (srčki iz profila se ne porabijo).
    var practice by rememberSaveable { mutableStateOf(false) }
    var noHearts by remember { mutableStateOf(false) }
    // Ponovitev napak (UQ-xx): lekcija, sestavljena iz nalog, ki jih je učenec zgrešil.
    var repeat by remember { mutableStateOf<AdaptiveRules.RepeatSession?>(null) }
    // Priprava na test: id predmeta, dokler je test odprt.
    var examSubjectId by rememberSaveable { mutableStateOf<String?>(null) }

    // Odpre lekcijo, če ima učenec srčke ali če lekcijo samo ponavlja.
    val openLesson: (String) -> Unit = { id ->
        scope.launch {
            val done = (repository.getProgress()[id]?.stars ?: 0) > 0
            // Razvijalski način: lekcija se odpre vedno in ne porabi srčkov (kot vaja).
            if (settings.devUnlockAll || ProgressRules.canStart(profile, lessonAlreadyDone = done)) {
                practice = done || settings.devUnlockAll
                openLessonId = id
            } else {
                noHearts = true
            }
        }
    }

    val lessonId = openLessonId
    val finished = result
    val repeatSession = repeat
    val examSubject = examSubjectId
    if (noHearts) {
        NoHeartsScreen(onBack = { noHearts = false })
    } else if (examSubject != null) {
        ExamRoute(subjectId = examSubject, repository = repository, onClose = { examSubjectId = null })
    } else if (finished != null) {
        // Pregled napak: naloge iz lekcije, ki so bile v prvem poskusu napačne.
        val review by produceState(emptyList<ReviewItem>(), finished) {
            value = if (finished.second.mistakes.isEmpty()) emptyList() else runCatching {
                reviewItems(repository.getLesson(finished.first), finished.second.mistakes)
            }.getOrDefault(emptyList())
        }
        ResultScreen(
            outcome = finished.second,
            streak = profile.streak,
            review = review,
            onContinue = { result = null },
            onRetry = {
                result = null
                if (finished.first != AdaptiveRules.REPEAT_LESSON_ID) openLesson(finished.first)
            },
        )
    } else if (repeatSession != null) {
        // Ponovitev je vaja: srčki se ne porabijo in zvezdice se ne shranjujejo,
        // posodobi se samo seznam napak izvornih lekcij.
        LessonRoute(
            lesson = repeatSession.lesson,
            startHearts = ProgressRules.startHearts(profile, practice = true),
            onClose = { repeat = null },
            onFinished = { outcome ->
                scope.launch {
                    val progress = runCatching { repository.getProgress() }.getOrDefault(emptyMap())
                    val missedAgain = outcome.mistakes.toSet()
                    repeatSession.lessonByTask.entries
                        .groupBy({ it.value }, { it.key })
                        .forEach { (sourceId, taskIds) ->
                            val old = progress[sourceId]?.mistakes.orEmpty()
                            val left = AdaptiveRules.remainingMistakes(old, taskIds.toSet(), missedAgain)
                            if (left != old) runCatching { repository.saveMistakes(sourceId, left) }
                        }
                    onProfileChange(ProgressRules.afterLesson(profile, outcome, LocalDate.now(), practice = true))
                    result = AdaptiveRules.REPEAT_LESSON_ID to outcome
                    repeat = null
                }
            },
        )
    } else if (lessonId != null) {
        LessonRoute(
            lessonId = lessonId,
            repository = repository,
            startHearts = ProgressRules.startHearts(profile, practice),
            onClose = { openLessonId = null },
            onFinished = { outcome ->
                scope.launch {
                    // Zvezdice in XP izračuna LessonEngine (UQ-34); nato zaslon rezultata (UQ-35).
                    repository.saveResult(lessonId, outcome.stars, outcome.xp, outcome.mistakes, outcome.perfect)
                    // UQ-38: XP, niz in srčki se shranijo v profil, zato jih Domov, Rezultat in Profil pokažejo.
                    onProfileChange(ProgressRules.afterLesson(profile, outcome, LocalDate.now(), practice))
                    result = lessonId to outcome
                    openLessonId = null
                }
            },
        )
    } else {
        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Tab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val primary = MaterialTheme.colorScheme.primary
                        val muted = MaterialTheme.colorScheme.onSurfaceVariant
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { UckoIcon(tab.icon, Modifier.size(22.dp), color = if (selected) primary else muted) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = primary,
                                unselectedTextColor = muted,
                                indicatorColor = primary.copy(alpha = 0.12f),
                            ),
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                when (currentTab) {
                    Tab.HOME -> HomeRoute(
                        profile = profile,
                        repository = repository,
                        subjectId = subjectId,
                        onSelectSubject = { subjectId = it },
                        onOpenLesson = openLesson,
                        onOpenRepeat = { repeat = it },
                        onStartExam = { examSubjectId = it },
                    )
                    Tab.SUBJECTS -> SubjectsRoute(
                        repository = repository,
                        onOpenSubject = {
                            subjectId = it
                            currentTab = Tab.HOME
                        },
                    )
                    Tab.PROFILE -> ProfileRoute(profile, settings, repository, onSettingsChange, onProfileChange)
                    Tab.SETTINGS -> SettingsScreen(profile, settings, onSettingsChange, onProfileChange, onSignOut)
                }
            }
        }
    }
}

/** Začasni zaslon, dokler pravi zaslon ni narejen. */
@Composable
fun PlaceholderScreen(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MainTabsPreview() {
    var settings by remember { mutableStateOf(AppSettings()) }
    var profile by remember { mutableStateOf(UserProfile(displayName = "Maja", avatar = "blue", dailyGoal = 10)) }
    UckoQuizTheme(darkTheme = settings.darkMode) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MainTabs(
                profile = profile,
                settings = settings,
                onSettingsChange = { settings = it },
                onProfileChange = { profile = it },
            )
        }
    }
}