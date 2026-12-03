package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.model.*
import com.example.ui.components.SoftConfirmDialog
import com.example.ui.components.SoftSegmentedTabs
import com.example.ui.components.WeeklyDateStrip
import com.example.ui.navigation.Routes
import com.example.ui.screens.ChallengeScreen
import com.example.ui.screens.HomeAddPriorityDialog
import com.example.ui.screens.HomeScreenContent
import com.example.ui.screens.MimiActionProposalCard
import com.example.ui.screens.MimiCompanionHeader
import com.example.ui.screens.MimiMessageBubble
import com.example.ui.screens.MimiTypingIndicator
import com.example.ui.screens.MoreSpacesContent
import com.example.ui.screens.QuickCaptureDialog
import com.example.ui.screens.QuranTabContent
import com.example.ui.theme.SoftHotterTheme
import com.example.ui.viewmodel.SoftHotterAppData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches Soft and Hotter`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Soft & Hotter", appName)
    }

    @Test
    fun `challenge screen renders real stats and handles navigation`() {
        val today = LocalDate.now()
        val data = SoftHotterAppData(
            profile = UserProfile(
                displayName = "Hannah",
                challengeName = "75-Day Soft & Hotter Challenge",
                challengeStartDate = today.minusDays(4).toString(),
                challengeEndDate = today.plusDays(70).toString()
            ),
            habitLogs = listOf(
                HabitLog(id = "h1", date = today.toString(), habitId = "habit_1", completed = true)
            ),
            workoutLogs = listOf(
                WorkoutLog(id = "w1", date = today.toString(), routineTitle = "Workout A", completed = true)
            ),
            studyLogs = listOf(
                StudyLog(id = "s1", date = today.toString(), topicTitle = "Python", hours = 1.5)
            ),
            chapters = listOf(
                Chapter(id = "chapter_foundation_era", title = "Soft & Hotter: The Foundation Era", status = "ACTIVE")
            )
        )

        var navigatedRoute: String? = null
        composeTestRule.setContent {
            SoftHotterTheme(darkTheme = false) {
                ChallengeScreen(
                    data = data,
                    onNavigate = { navigatedRoute = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("challenge_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Day 5 of 75").assertIsDisplayed()
        composeTestRule.onNodeWithText("1.5 hrs").performScrollTo().assertIsDisplayed()
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Beyond 75"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Beyond 75").performClick()
        assertEquals(Routes.BEYOND_75, navigatedRoute)
    }

    @Test
    fun `seed defaults json encode and decode roundtrip preserves data`() {
        val exercises = listOf(
            WorkoutExercise("e1", "Glute bridges", 3, "15 reps", "Controlled")
        )
        val decodedExercises = com.example.domain.SeedDefaults.decodeExercises(
            com.example.domain.SeedDefaults.encodeExercises(exercises)
        )
        assertEquals(exercises, decodedExercises)

        val plan = listOf(
            MimiPlanCategory("Priorities", listOf(MimiPlanItem("i1", "Finish Linear Algebra", "ACCEPTED")))
        )
        val decodedPlan = com.example.domain.SeedDefaults.decodeMimiPlan(
            com.example.domain.SeedDefaults.encodeMimiPlan(plan)
        )
        assertEquals(plan, decodedPlan)
    }

    @Test
    fun `mimi chat json codec preserves messages actions and memory suggestions`() {
        val original = listOf(
            MimiChatMessage(
                id = "m1",
                isUser = false,
                text = "Want me to add a 45-min AI study block today?",
                timestampMs = 1700000000000L,
                mode = MimiMode.STUDY_BUDDY.id,
                actions = listOf(
                    MimiProposedAction(
                        id = "act_1",
                        actionType = MimiActionType.ADD_PLANNER_TASK.name,
                        title = "45m PyTorch Tensors block",
                        details = "Stage 1 Foundations",
                        priority = true,
                        status = "PENDING"
                    )
                ),
                memorySuggestions = listOf(
                    MimiMemorySuggestion(
                        id = "mem_1",
                        category = "STYLE",
                        content = "Prefers gentle 45-minute study blocks",
                        reason = "Helps pace study sessions",
                        status = "PENDING"
                    )
                )
            )
        )

        val encoded = MimiChatJsonCodec.encodeMessages(original)
        val decoded = MimiChatJsonCodec.decodeMessages(encoded)

        assertEquals(1, decoded.size)
        assertEquals(MimiMode.STUDY_BUDDY.id, decoded[0].mode)
        assertEquals("45m PyTorch Tensors block", decoded[0].actions[0].title)
        assertEquals("Prefers gentle 45-minute study blocks", decoded[0].memorySuggestions[0].content)
        assertEquals(MimiMode.STUDY_BUDDY, MimiMode.fromId("STUDY_BUDDY"))
        assertEquals(MimiMode.BESTIE, MimiMode.fromId("nonexistent"))
    }

    @Test
    fun `mimi companion header typing indicator and action card respond to interaction`() {
        var openedHistory = false
        var startedNew = false
        var confirmedAction = false
        var dismissedAction = false

        val action = MimiProposedAction(
            id = "a42",
            actionType = MimiActionType.ADD_PLANNER_TASK.name,
            title = "Evening stretch & magnesium",
            details = "Added for today",
            status = "PENDING"
        )

        composeTestRule.setContent {
            SoftHotterTheme {
                androidx.compose.foundation.layout.Column {
                    MimiCompanionHeader(
                        displayName = "Hannah",
                        activeMode = MimiMode.WELLNESS,
                        onOpenHistory = { openedHistory = true },
                        onStartNewChat = { startedNew = true }
                    )
                    MimiTypingIndicator()
                    MimiActionProposalCard(
                        action = action,
                        onConfirm = { confirmedAction = true },
                        onDismiss = { dismissedAction = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Wellness", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("mimi_typing_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mimi_history_button").performClick()
        composeTestRule.onNodeWithTag("mimi_new_chat_button").performClick()
        composeTestRule.onNodeWithTag("mimi_action_confirm_a42").performClick()
        composeTestRule.onNodeWithTag("mimi_action_dismiss_a42").performClick()

        assertTrue(openedHistory)
        assertTrue(startedNew)
        assertTrue(confirmedAction)
        assertTrue(dismissedAction)
    }

    @Test
    fun `weekly date strip selects clicked date in dark theme`() {
        val today = LocalDate.of(2026, 12, 2)
        val week = (0..6).map { today.plusDays(it.toLong()) }
        var selected = today

        composeTestRule.setContent {
            SoftHotterTheme(darkTheme = true) {
                WeeklyDateStrip(
                    weekDates = week,
                    selectedDate = selected,
                    today = today,
                    activeDates = setOf(today.toString()),
                    onSelectDate = { selected = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        val targetDate = today.plusDays(2)
        composeTestRule.onNodeWithTag("week_strip_day_$targetDate").performClick()
        assertEquals(targetDate, selected)
    }

    @Test
    fun `quick capture dialog validates blank input before saving`() {
        var savedContent: String? = null
        var savedType: String? = null

        composeTestRule.setContent {
            SoftHotterTheme {
                QuickCaptureDialog(
                    onDismiss = {},
                    onSave = { content, type ->
                        savedContent = content
                        savedType = type
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Please write something first").assertIsDisplayed()
        assertEquals(null, savedContent)

        composeTestRule.onNodeWithText("Write a thought, task, or idea...").performTextInput("Practice PyTorch tensors")
        composeTestRule.onNodeWithText("Idea").performClick()
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Practice PyTorch tensors", savedContent)
        assertEquals("Idea", savedType)
    }

    @Test
    fun `confirm dialog triggers accept and cancel callbacks`() {
        var accepted = false
        var dismissed = false

        composeTestRule.setContent {
            SoftHotterTheme {
                SoftConfirmDialog(
                    title = "Delete Habit?",
                    message = "This will remove it.",
                    onConfirm = { accepted = true },
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("confirm_dialog_accept").performClick()
        assertTrue(accepted)

        composeTestRule.onNodeWithTag("confirm_dialog_cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp-420dpi")
    fun `home screen redmi 13 large font scale renders badge habits salah quran and navigation`() {
        val today = LocalDate.now()
        val data = SoftHotterAppData(
            profile = UserProfile(
                displayName = "Hannah",
                challengeName = "75-Day Soft & Hotter Challenge",
                challengeStartDate = today.minusDays(4).toString(),
                challengeEndDate = today.plusDays(70).toString(),
                locationName = "Alexandria, Egypt"
            ),
            habits = listOf(
                Habit(id = "h1", title = "Morning Hydration", category = "Health", active = true)
            ),
            habitLogs = listOf(
                HabitLog(id = "hl1", date = today.toString(), habitId = "h1", completed = true)
            ),
            salahLogs = listOf(
                SalahLog(id = today.toString(), date = today.toString(), fajr = true, dhuhr = true)
            ),
            quranProgress = QuranProgress(
                dailyPagesGoal = 4,
                pagesReadToday = 2,
                totalPagesRead = 18,
                currentSurah = "Al-Baqarah",
                currentAyah = 142,
                currentJuz = 2,
                lastReadDate = today.toString(),
                completedDaysCount = 3
            ),
            chapters = listOf(
                Chapter(id = "chapter_foundation_era", title = "Soft & Hotter: The Foundation Era", status = "ACTIVE")
            )
        )

        var toggledHabitId: String? = null
        var navigatedRoute: String? = null
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f)
            ) {
                SoftHotterTheme(darkTheme = false) {
                    HomeScreenContent(
                        data = data,
                        onToggleHabit = { id, _, _ -> toggledHabitId = id },
                        onToggleSelfCare = { _, _, _ -> },
                        onTogglePlannerTask = {},
                        onAddPriorityTask = { _, _, _, _ -> },
                        onAddQuickCapture = { _, _ -> },
                        onNavigate = { navigatedRoute = it }
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithTag("home_day_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("DAY 5/75", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("HABITS 1/1", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("SALAH 2/5", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("QURAN 2/4P", ignoreCase = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_habit_toggle_h1").performScrollTo().performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        assertEquals("h1", toggledHabitId)

        composeTestRule.onNodeWithTag("home_prayer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Al-Baqarah", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_challenge_card").performScrollTo().performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        assertEquals(Routes.CHALLENGE, navigatedRoute)
    }

    @Test
    @Config(sdk = [36])
    fun `home add priority dialog validates blank input and saves at large font scale`() {
        var savedTitle: String? = null
        var savedPriority: Boolean? = null

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f)
            ) {
                SoftHotterTheme {
                    HomeAddPriorityDialog(
                        onDismiss = {},
                        onSave = { title, isPriority ->
                            savedTitle = title
                            savedPriority = isPriority
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_priority_save").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Please write a task title").assertIsDisplayed()
        assertEquals(null, savedTitle)

        composeTestRule.onNodeWithText("Priority task").performTextInput("Finish PyTorch notes")
        composeTestRule.onNodeWithTag("home_priority_save").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Finish PyTorch notes", savedTitle)
        assertEquals(true, savedPriority)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp-420dpi")
    fun `quran tab logs pages and updates progress cleanly on redmi 13`() {
        val todayStr = LocalDate.now().toString()

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            var progress by remember {
                mutableStateOf(
                    QuranProgress(
                        dailyPagesGoal = 4,
                        pagesReadToday = 0,
                        totalPagesRead = 10,
                        currentSurah = "Al-Baqarah",
                        currentAyah = 1,
                        currentJuz = 1,
                        lastReadDate = todayStr,
                        completedDaysCount = 2
                    )
                )
            }
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f)
            ) {
                SoftHotterTheme {
                    QuranTabContent(
                        quranProgress = progress,
                        onLogPages = { delta ->
                            val nextPages = (progress.effectivePagesToday(todayStr) + delta).coerceAtLeast(0)
                            val applied = nextPages - progress.effectivePagesToday(todayStr)
                            progress = progress.copy(
                                pagesReadToday = nextPages,
                                totalPagesRead = (progress.totalPagesRead + applied).coerceAtLeast(0),
                                lastReadDate = todayStr
                            )
                        },
                        onSaveProgress = { updated -> progress = updated }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quran_add_1_page").performClick()
        composeTestRule.onNodeWithTag("quran_add_2_pages").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("3 of 4 pages today").assertIsDisplayed()
        composeTestRule.onNodeWithText("3/4 PAGES TODAY", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Surah Al-Baqarah • Ayah 1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Daily Goal: 4 pages").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36])
    fun `quran bookmark editor dialog validates and saves surah ayah and goal`() {
        var savedProgress: QuranProgress? = null
        val initial = QuranProgress(
            dailyPagesGoal = 4,
            pagesReadToday = 2,
            totalPagesRead = 12,
            currentSurah = "Al-Baqarah",
            currentAyah = 1,
            currentJuz = 1
        )

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f)
            ) {
                SoftHotterTheme {
                    com.example.ui.screens.QuranEditorDialog(
                        initial = initial,
                        onDismiss = {},
                        onSave = { savedProgress = it }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Current Surah").performTextReplacement("Al-Kahf")
        composeTestRule.onNodeWithText("Daily pages goal").performTextReplacement("6")
        composeTestRule.onNodeWithTag("quran_editor_save").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Al-Kahf", savedProgress?.currentSurah)
        assertEquals(6, savedProgress?.dailyPagesGoal)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp-420dpi")
    fun `dark plum theme segmented tabs mimi bubble and more spaces render cleanly on redmi 13`() {
        var selectedTabIndex = 0
        var navigatedRoute: String? = null

        val sampleMsg = MimiChatMessage(
            id = "m_dark_1",
            isUser = false,
            text = "Take a soft breath, Hannah. You logged 2 prayers today.",
            timestampMs = 1700000000000L,
            mode = MimiMode.BESTIE.id
        )

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f)
            ) {
                SoftHotterTheme(darkTheme = true) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        SoftSegmentedTabs(
                            tabs = listOf("Chat", "Daily & Plans", "Memory & Privacy"),
                            selectedIndex = selectedTabIndex,
                            onSelectTab = { selectedTabIndex = it },
                            testTagPrefix = "test_seg"
                        )
                        MimiMessageBubble(
                            message = sampleMsg,
                            onRequestConfirmAction = {},
                            onDismissAction = {},
                            onApproveMemory = {},
                            onDismissMemory = {}
                        )
                        MoreSpacesContent(onNavigate = { navigatedRoute = it })
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("test_seg_1").performClick()
        assertEquals(1, selectedTabIndex)
        composeTestRule.onNodeWithText("Take a soft breath, Hannah. You logged 2 prayers today.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("more_space_${Routes.JOURNAL}").performScrollTo().performClick()
        assertEquals(Routes.JOURNAL, navigatedRoute)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp-420dpi")
    fun `home screen keeps progress consistent with selected date without mixing today quran`() {
        val today = LocalDate.now()
        val otherDate = if (today.dayOfWeek == java.time.DayOfWeek.MONDAY) {
            today.plusDays(1)
        } else {
            today.minusDays(1)
        }
        val otherShort = otherDate.format(java.time.format.DateTimeFormatter.ofPattern("MMM d"))

        val data = SoftHotterAppData(
            profile = UserProfile(
                displayName = "Hannah",
                challengeStartDate = today.minusDays(10).toString(),
                challengeEndDate = today.plusDays(64).toString(),
                locationName = "Alexandria, Egypt"
            ),
            habits = listOf(
                Habit(id = "h1", title = "Morning Hydration", category = "Health", active = true)
            ),
            habitLogs = listOf(
                HabitLog(id = "hl_today", date = today.toString(), habitId = "h1", completed = true)
            ),
            salahLogs = listOf(
                SalahLog(id = today.toString(), date = today.toString(), fajr = true),
                SalahLog(
                    id = otherDate.toString(),
                    date = otherDate.toString(),
                    fajr = true,
                    dhuhr = true,
                    asr = true,
                    maghrib = true
                )
            ),
            quranProgress = QuranProgress(
                dailyPagesGoal = 4,
                pagesReadToday = 2,
                totalPagesRead = 20,
                currentSurah = "Al-Baqarah",
                currentAyah = 45,
                lastReadDate = today.toString()
            )
        )

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f)
            ) {
                SoftHotterTheme(darkTheme = false) {
                    HomeScreenContent(
                        data = data,
                        onToggleHabit = { _, _, _ -> },
                        onToggleSelfCare = { _, _, _ -> },
                        onTogglePlannerTask = {},
                        onAddPriorityTask = { _, _, _, _ -> },
                        onAddQuickCapture = { _, _ -> },
                        onNavigate = {}
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()

        // Switch to another date in the weekly strip
        composeTestRule.onNodeWithTag("week_strip_day_$otherDate").performScrollTo().performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()

        // Progress reflects selected date's habits (0/1) & salah (4/5 -> 40%) without mixing today's Quran
        composeTestRule.onNodeWithText("40%").assertIsDisplayed()
        composeTestRule.onNodeWithText("HABITS 0/1", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("SALAH 4/5", ignoreCase = true).assertIsDisplayed()

        // Faith card explicitly distinguishes today's live prayer & Quran from selectedDate salah
        composeTestRule.onNodeWithTag("home_prayer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("$otherShort: 4/5").assertIsDisplayed()
        composeTestRule.onNodeWithText("TODAY 2/4P", ignoreCase = true).assertIsDisplayed()
    }
}
