package com.gearui.components.aiblocks

import com.gearui.components.aicomposer.canSuggest
import com.gearui.components.aicomposer.isSuggestedDraft
import com.gearui.components.aicomposer.composerActionEnabled
import com.gearui.components.aicomposer.composerNearLimit
import com.gearui.components.aicomposer.composerSuggestions
import com.gearui.components.suggestion.Suggestion
import com.gearui.components.artifactpreview.artifactSummary
import com.gearui.components.agenttrace.AgentStep
import com.gearui.components.agenttrace.traceWindow
import com.gearui.components.agenttrace.traceOutcome
import com.gearui.components.agenttrace.traceSummary
import com.gearui.components.codeblock.DiffLineKind
import com.gearui.components.codeblock.diffLineKind
import com.gearui.components.codeblock.visibleLineCount
import com.gearui.components.codeblock.preserveSpaces
import com.gearui.components.codeblock.codeWidthEm
import com.gearui.components.reasoning.reasoningTitle
import com.gearui.foundation.status.ActivityStatus
import com.gearui.foundation.status.isFinished
import com.gearui.i18n.ActionStringsPatch
import com.gearui.i18n.ExtendedStringPacks
import com.gearui.i18n.merge
import com.gearui.i18n.resolveExtendedPatch
import com.gearui.i18n.resolveLanguagePack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AiBlocksLogicTest {
    @Test fun attachmentOnlySendStillRequiresPermissionAndIdleState() {
        assertTrue(composerActionEnabled("", false, false, false, true, 3, hasAttachment = true))
        assertFalse(composerActionEnabled("", false, true, false, true, 3, hasAttachment = true))
        assertFalse(composerActionEnabled("", false, false, false, false, 3, hasAttachment = true))
        assertFalse(composerActionEnabled("long", false, false, false, true, 3, hasAttachment = true))
    }

    @Test
    fun onlyAnUneditedSelectedSuggestionOffersClear() {
        val items = listOf(Suggestion("a", "summary", prompt = "Summarize"))
        assertTrue(isSuggestedDraft("Summarize", "Summarize", items))
        assertFalse(isSuggestedDraft("Summarize", null, items))
        assertFalse(isSuggestedDraft("Summarize progress", "Summarize", items))
        assertFalse(isSuggestedDraft("Summarize", "Summarize", emptyList()))
    }

    @Test
    fun suggestOnlyOnIdleEmptyInput() {
        assertTrue(canSuggest("", true, false, false, false))
        assertFalse(canSuggest(" ", true, false, false, false))
        assertFalse(canSuggest("draft", true, false, false, false))
        assertFalse(canSuggest("", false, false, false, false))
        assertFalse(canSuggest("", true, true, false, false))
        assertFalse(canSuggest("", true, false, true, false))
        assertFalse(canSuggest("", true, false, false, true))
    }

    @Test
    fun suggestionsPreserveEditablePromptsAndStableKeys() {
        val summary = Suggestion("summary", "摘要", prompt = "总结进度")
        val next = Suggestion("next", "下一步")
        val items = listOf(Suggestion("", "x"), summary, Suggestion("summary", "x"),
            Suggestion("blank", " "), Suggestion("empty", "x", prompt = " "), next)
        assertEquals(listOf(summary, next), composerSuggestions(items, null))
        assertEquals(listOf(next), composerSuggestions(items, 3))
        assertFalse(isSuggestedDraft("总结进度", "总结进度", composerSuggestions(items, 3)))
        assertFalse(isSuggestedDraft("x", "x", composerSuggestions(items, null)))
        assertEquals("下一步", next.prompt)
        assertTrue(composerSuggestions(items, 0).isEmpty())
    }

    @Test
    fun lengthHintUsesTheFieldLimit() {
        assertFalse(composerNearLimit(7799, 8000))
        assertTrue(composerNearLimit(7800, 8000))
        assertFalse(composerNearLimit(8, 10))
        assertTrue(composerNearLimit(9, 10))
        assertTrue(composerNearLimit(11, 10))
        assertFalse(composerNearLimit(0, 0))
    }

    @Test fun composerGuardsBothBusyStatesAndSendOnlyLimits() {
        fun send(text: String, sending: Boolean = false, stopping: Boolean = false, enabled: Boolean = true) =
            composerActionEnabled(text, false, sending, stopping, enabled, 3)
        assertTrue(send("a\nb"))
        assertFalse(send(" "))
        assertFalse(send("abcd"))
        assertFalse(send("abc", enabled = false))
        assertFalse(send("abc", sending = true))
        assertFalse(send("abc", stopping = true))
        assertTrue(composerActionEnabled("", true, false, false, false, 3))
        assertFalse(composerActionEnabled("", true, false, true, true, 3))
    }

    @Test fun artifactUsesFirstNonBlankLineWithoutRepeatingTheTitle() {
        assertEquals("Artifact", artifactSummary("Artifact", "  "))
        assertEquals("Report", artifactSummary("Report", "Report\nnotes"))
        assertEquals("File · draft.md", artifactSummary("File", "\n  draft.md  \nsecond line"))
    }

    @Test
    fun previewPreservesFullRunOutcomeAndOrder() {
        val steps = (1..6).map {
            AgentStep("$it", "step", if (it == 1) ActivityStatus.Failed else ActivityStatus.Succeeded)
        }
        assertEquals(listOf("3", "4", "5", "6"), traceWindow(steps, false, 4).map { it.id })
        assertEquals(ActivityStatus.Failed, traceOutcome(steps))
        assertEquals(steps, traceWindow(steps, true, 4))
        assertTrue(traceWindow(steps.take(4), false, 4).isEmpty())
        assertTrue(traceWindow(steps, false, 0).isEmpty())
        assertTrue(traceWindow(emptyList(), true, 4).isEmpty())
    }

    @Test
    fun aLongBlockIsCutUntilExpanded() {
        assertEquals(12, visibleLineCount(total = 40, collapsedLines = 12, expanded = false))
        assertEquals(40, visibleLineCount(total = 40, collapsedLines = 12, expanded = true))
        assertEquals(5, visibleLineCount(total = 5, collapsedLines = 12, expanded = false))
        // Zero means never cut.
        assertEquals(40, visibleLineCount(total = 40, collapsedLines = 0, expanded = false))
    }

    @Test
    fun tabsExpandForDisplay() {
        assertEquals("    x", preserveSpaces("\tx"))
    }

    @Test
    fun codeWidthCountsWideCharactersFull() {
        assertEquals(0f, codeWidthEm(emptyList()))
        assertEquals(6.2f, codeWidthEm(listOf("ab", "abcdefghij")), 0.001f)
        // Two CJK characters weigh about as much as three and a half ASCII ones.
        assertEquals(2.1f, codeWidthEm(listOf("第行")), 0.001f)
    }

    @Test
    fun diffLinesAreClassifiedLikeAUnifiedDiff() {
        assertEquals(DiffLineKind.Added, diffLineKind("+ val x = 1"))
        assertEquals(DiffLineKind.Removed, diffLineKind("-val x = 0"))
        assertEquals(DiffLineKind.Hunk, diffLineKind("@@ -1,3 +1,4 @@"))
        // File headers are not changes.
        assertEquals(DiffLineKind.Context, diffLineKind("+++ b/Main.kt"))
        assertEquals(DiffLineKind.Context, diffLineKind("--- a/Main.kt"))
        assertEquals(DiffLineKind.Context, diffLineKind(" unchanged"))
    }

    @Test
    fun reasoningTitleFollowsTheModel() {
        val zh = ExtendedStringPacks.activityZhHans
        assertEquals("思考中", reasoningTitle(zh, thinking = true, durationSeconds = 9))
        assertEquals("已思考 9 秒", reasoningTitle(zh, thinking = false, durationSeconds = 9))
        assertEquals("思考过程", reasoningTitle(zh, thinking = false, durationSeconds = null))
    }

    private fun steps(vararg s: ActivityStatus) = s.mapIndexed { i, status -> AgentStep("$i", "step $i", status) }

    @Test
    fun aTraceReportsOneOutcome() {
        assertEquals(ActivityStatus.Pending, traceOutcome(emptyList()))
        assertEquals(ActivityStatus.Pending, traceOutcome(steps(ActivityStatus.Pending, ActivityStatus.Pending)))
        assertEquals(ActivityStatus.Running, traceOutcome(steps(ActivityStatus.Succeeded, ActivityStatus.Pending)))
        assertEquals(ActivityStatus.Running, traceOutcome(steps(ActivityStatus.Failed, ActivityStatus.Running)))
        assertEquals(ActivityStatus.Failed, traceOutcome(steps(ActivityStatus.Succeeded, ActivityStatus.Failed)))
        assertEquals(ActivityStatus.Succeeded, traceOutcome(steps(ActivityStatus.Succeeded, ActivityStatus.Cancelled)))
        assertEquals(ActivityStatus.Cancelled, traceOutcome(steps(ActivityStatus.Cancelled)))
    }

    @Test
    fun finishedMeansOverWhateverTheOutcome() {
        assertFalse(ActivityStatus.Pending.isFinished)
        assertFalse(ActivityStatus.Running.isFinished)
        assertTrue(ActivityStatus.Failed.isFinished)
    }

    @Test
    fun aTraceSummaryCountsSteps() {
        val en = ExtendedStringPacks.activityEnUs
        assertEquals("5 steps", traceSummary(en, null, 5))
        assertEquals("Plan · 5 steps", traceSummary(en, "Plan", 5))
    }

    @Test
    fun extendedStringsResolveLikeTheKitsOwn() {
        assertEquals("複製", resolveLanguagePack("zh-Hant-HK", ExtendedStringPacks.actions, "en-US").copy)
        assertEquals("Copy", resolveLanguagePack("fr-FR", ExtendedStringPacks.actions, "en-US").copy)
        val patch = ActionStringsPatch().apply { copy = "拷贝" }
        val overrides = mapOf("zh-Hans" to patch)
        val resolved = resolveLanguagePack("zh-Hans-CN", ExtendedStringPacks.actions, "en-US")
            .merge(resolveExtendedPatch("zh-Hans-CN", "en-US", overrides))
        assertEquals("拷贝", resolved.copy)
        // Unset fields keep the built-in copy.
        assertEquals("已复制", resolved.copied)
        assertNull(resolveExtendedPatch("ja", "en-US", overrides))
    }
}
