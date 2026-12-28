package cn.com.qlutch.app.home

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeRulesTest {
    @Test
    fun primaryAdvancesAfterStay() {
        assertTrue(PracticeRules.primaryEnabled(0))
        assertTrue(PracticeRules.primaryEnabled(1))
        assertEquals("下一题", PracticeRules.primaryLabel(false))
        assertEquals("下一题", PracticeRules.primaryLabel(true))
    }

    @Test
    fun copyStaysOnTheLockedWords() {
        assertEquals("3 张题卡", PracticeRules.cardLine(3))
        assertEquals("1:05", PracticeRules.elapsedLabel(65_000))
        assertEquals("2 / 16", PracticeRules.progress(2, 16))
        assertTrue(PracticeRules.COOLDOWN.contains("10 分钟"))
        assertFalse(PracticeRules.COOLDOWN.contains("30 分钟"))
        assertEquals("功能待开始", PracticeRules.PENDING)
        assertFalse(PracticeRules.PENDING.contains("待开放"))
        assertEquals("经验", PracticeRules.EXPERIENCE)
        assertEquals("强化记忆", PracticeRules.MODE)
        assertEquals("记忆模式", PracticeRules.DISPLAY)
        assertEquals(0.3f, PracticeRules.progressFraction(3, 10), 0.001f)
        assertEquals(0L, PracticeRules.activeElapsedBase(9284L * 60L * 1000L))
        assertEquals(65_000L, PracticeRules.activeElapsedBase(65_000L))
        assertEquals(12_000L, PracticeRules.mergeActiveElapsed(12_000L, 9284L * 60L * 1000L))
        assertEquals(15_000L, PracticeRules.mergeActiveElapsed(12_000L, 15_000L))
        val laid = PracticeRules.layoutSolution("小松鼠把这题摊开：「甲」属于「乙」要记住的范围；考查「乙」时要看清「甲」。其余说法把范围说窄、说反，或和这个知识点无关。")
        assertEquals(listOf("其余说法把范围说窄、说反，或和这个知识点无关。"), laid.paragraphs)
        assertEquals(2, laid.points.size)
        assertTrue(laid.points[0].contains("要记住的范围"))
        assertTrue(laid.turns.isEmpty())
        val reopened = PracticeRules.layoutSolution(
            "小松鼠把这题摊开：「甲」属于「乙」要记住的范围；考查「乙」时要看清「甲」。其余说法把范围说窄、说反，或和这个知识点无关。" +
                "\n\n追问：小白解答\n小松鼠：还是抓住同一处，用更直白的话说，上面要记的内容不变。".repeat(2),
        )
        assertEquals(laid.paragraphs, reopened.paragraphs)
        assertEquals(laid.points, reopened.points)
        assertTrue(reopened.paragraphs.none { it.contains("追问：") })
        assertEquals(2, reopened.turns.size)
        assertEquals(PracticeRules.PLAIN, reopened.turns[0].question)
        assertEquals(reopened.turns[0].reply, reopened.turns[1].reply)
        val title = "1.1.1 数据库系统概述"
        assertEquals("属于要记住的范围", PracticeRules.displayOption("「$title」属于「$title」要记住的范围", title))
        assertEquals("可以整段忽略", PracticeRules.displayOption("「$title」可以整段忽略", title))
        assertEquals("考查时要看清", PracticeRules.displayOption("考查「$title」时要看清「$title」", title))
        assertEquals("和本知识点相反", PracticeRules.displayOption("「$title」和本知识点相反", title))
        assertEquals("不是这个知识点的内容", PracticeRules.displayOption("「$title」不是这个知识点的内容", title))
        assertEquals("要掌握的内容", PracticeRules.displayOption("要掌握「$title」里的「$title」", title))
        assertEquals("和本知识点无关", PracticeRules.displayOption("「$title」和「$title」无关", title))
        assertEquals("可以跳过", PracticeRules.displayOption("可以跳过「$title」", title))
        assertEquals("要掌握里的「波粒二象性」", PracticeRules.displayOption("要掌握「波粒二象性、光电效应」里的「波粒二象性」", "波粒二象性、光电效应"))
        assertEquals("和「波粒二象性」无关", PracticeRules.displayOption("「波粒二象性、光电效应」和「波粒二象性」无关", "波粒二象性、光电效应"))
        val same = "1.1.1 数据库系统概述"
        assertEquals("关于「$same」，哪些说法站得住？", PracticeRules.displayStem("多选题：关于「$same」的「$same」，哪些说法站得住？", same))
        assertEquals("关于「$same」，哪一项是在考查这个知识点？", PracticeRules.displayStem("关于「$same」，哪一项是在考查「$same」？", same))
        assertEquals("「$same」是需要掌握的内容。", PracticeRules.displayStem("「$same」是「$same」里需要掌握的内容。", same))
        assertEquals("「$same」和本知识点毫无关系。", PracticeRules.displayStem("「$same」和「$same」毫无关系。", same))
        val split = "波粒二象性、光电效应"
        assertEquals("关于「$split」的「波粒二象性」，哪些说法站得住？", PracticeRules.displayStem("多选题：关于「$split」的「波粒二象性」，哪些说法站得住？", split))
        assertEquals("关于「$split」，哪一项是在考查「波粒二象性」？", PracticeRules.displayStem("关于「$split」，哪一项是在考查「波粒二象性」？", split))
        assertEquals("「波粒二象性」是「$split」里需要掌握的内容。", PracticeRules.displayStem("「波粒二象性」是「$split」里需要掌握的内容。", split))
        assertEquals("正确", PracticeRules.displayOption("正确", title))
        assertEquals("错误", PracticeRules.displayOption("错误", title))
        assertEquals("「波粒二象性」属于要记住的范围", PracticeRules.displayOption("「波粒二象性」属于「波粒二象性、光电效应」要记住的范围", "波粒二象性、光电效应"))
        assertFalse(PracticeRules.displayOption("「$title」属于「$title」要记住的范围", title).contains(title))
        assertEquals("掌握", PracticeRules.crystalLabel("mastered"))
        assertEquals("擦到一半", PracticeRules.crystalLabel("half_cleared"))
        assertEquals("包 · 章 · 点", PracticeRules.breadcrumb("包", "章", "点"))
        assertFalse(PracticeRules.showConfetti(true))
        assertTrue(PracticeRules.showConfetti(false))
    }

    @Test
    fun questionCardWrapsTheStemAndTheKeyboardDoesNotPan() {
        val source = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt").readText()
        val question = source.substringAfter("private fun QuestionPage(").substringBefore("private fun answerLabelFor")
        val stem = question.indexOf("card.stem")
        val card = question.indexOf("color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A))")
        assertTrue(card in 0 until stem)
        assertTrue(question.contains("RoundedCornerShape(d(24f))"))
        assertTrue(question.contains("先想出答案，再看选项"))
        assertTrue(question.contains("Color(0xFFE4E8F5)"))
        val solution = source.substringAfter("private fun SolutionPage(").substringBefore("private fun FocusSheet")
        assertTrue(solution.contains("imePadding()"))
        assertTrue(solution.contains("记忆模式") || source.contains("PracticeRules.DISPLAY"))
        assertTrue(source.contains("SOFT_INPUT_ADJUST_NOTHING"))
        val ios = repoFile("apps/ios/Qlutch/Home/PracticeFlow.swift").readText()
        val iosQuestion = ios.substringAfter("private func questionPage").substringBefore("private func badgeText")
        val iosStem = iosQuestion.indexOf("card.stem")
        val iosCard = iosQuestion.indexOf("opacity(0.06)")
        assertTrue(iosCard > iosStem)
        assertTrue(iosQuestion.contains("cornerRadius: 24 * scale"))
    }

    @Test
    fun runFramesKeepTheFirstVersionWebmAndAnAlphaFlag() {
        val webm = repoFile("apps/android/app/src/main/assets/practice/run-loop-2s-alpha.webm").readBytes()
        val source = repoFile("design/bridge-export/小松鼠奔跑-2s-20261202/run-loop-2s-alpha.webm").readBytes()
        assertTrue(webm.contentEquals(source))
        assertEquals(924694, webm.size)
        val frame = repoFile("apps/android/app/src/main/assets/practice/run/frame-01.webp").readBytes()
        assertEquals("RIFF", String(frame.copyOfRange(0, 4)))
        assertEquals("WEBP", String(frame.copyOfRange(8, 12)))
        assertEquals("VP8X", String(frame.copyOfRange(12, 16)))
        assertTrue(frame[20].toInt() and 0x10 != 0)
        assertEquals(50, repoFile("apps/android/app/src/main/assets/practice/run").listFiles { file -> file.extension == "webp" }!!.size)
        val bridgeCandidates = listOf(
            "design/bridge-export/practice-redesign-20261212/code/index.html",
            "figma-files/刷题卡/code/index.html",
            "design/bridge-export/刷题卡/index.html",
        )
        val bridge = bridgeCandidates.map { repoFile(it) }.firstOrNull { it.exists() }
        assertTrue(bridge != null && bridge!!.length() > 1000)
    }

    @Test
    fun knowledgePointPassesOnlyWhenNothingWasMissed() {
        assertTrue(PracticeRules.knowledgePointPassed("mastered"))
        assertFalse(PracticeRules.knowledgePointPassed("half_cleared"))
        assertFalse(PracticeRules.knowledgePointPassed(null))
        assertFalse(PracticeRules.knowledgePointPassed(""))
    }

    @Test
    fun firstTryRatePercentMatchesCoinsOverTotal() {
        assertEquals(50, PracticeRules.firstTryRatePercent(5, 10))
        assertEquals(100, PracticeRules.firstTryRatePercent(10, 10))
        assertEquals(100, PracticeRules.firstTryRatePercent(12, 10))
        assertEquals(0, PracticeRules.firstTryRatePercent(0, 10))
        assertEquals(0, PracticeRules.firstTryRatePercent(5, 0))
        assertEquals(0, PracticeRules.firstTryRatePercent(5, -1))
        assertEquals(33, PracticeRules.firstTryRatePercent(1, 3))
        assertEquals(0, PracticeRules.firstTryRatePercent(-3, 10))
    }

    @Test
    fun celebrationVisualsKeepApprovedWiring() {
        val source = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt").readText()
        assertTrue(source.contains("PublicRewardCardOverlay"))
        assertTrue(source.contains("PublicRewardCardFactory"))
        assertTrue(source.contains("runAfterReward"))
        assertTrue(source.contains("-90f"))
        assertTrue(source.contains("ActionButtonType.Primary"))
    }


    @Test
    fun solutionBodyMatchesServerTemplate() {
        val body = PracticeRules.solutionBody(listOf("要掌握的内容", "考查时要看清"))
        assertTrue(body.startsWith("小松鼠把这题摊开："))
        assertTrue(body.contains("要掌握的内容"))
        assertTrue(body.contains("考查时要看清"))
        assertTrue(body.contains("其余说法把范围说窄、说反，或和这个知识点无关。"))
    }


    @Test
    fun localJudgePlaysCorrectForMultiFirstRightOption() {
        val result = PracticeRules.evaluateOptionClick(
            cardType = "multiple_choice",
            correctIds = listOf("a", "c"),
            previouslySelected = emptyList(),
            previouslyWrongSettled = false,
            clickedId = "a",
        )
        assertNotNull(result)
        assertTrue(result!!.optionCorrect)
        assertFalse(result.cardComplete)
        assertTrue(result.stayOnCard)
        assertFalse(result.progressAdvances)
        assertFalse(result.autoAdvance)
    }

    @Test
    fun localJudgeAdvancesWhenMultiAllCorrect() {
        val result = PracticeRules.evaluateOptionClick(
            cardType = "multiple_choice",
            correctIds = listOf("a", "c"),
            previouslySelected = listOf("a"),
            previouslyWrongSettled = false,
            clickedId = "c",
        )
        assertNotNull(result)
        assertTrue(result!!.optionCorrect)
        assertTrue(result.cardComplete)
        assertFalse(result.stayOnCard)
        assertTrue(result.progressAdvances)
        assertTrue(result.autoAdvance)
    }

    @Test
    fun localJudgeReturnsNullWithoutCorrectIds() {
        val result = PracticeRules.evaluateOptionClick(
            cardType = "single_choice",
            correctIds = emptyList(),
            previouslySelected = emptyList(),
            previouslyWrongSettled = false,
            clickedId = "a",
        )
        assertNull(result)
    }

    @Test
    fun multiChoiceClicksDoNotWaitForPreviousJudgeReply() {
        // 多选连点：本地判定即时生效，judge 请求串行发送，不再用 busy 拦住下一次点击。
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt").readText()
        assertTrue(android.contains("val queueJudge = multi && local != null"))
        assertTrue(android.contains("if (queueJudge) judgePending.incrementAndGet() else busy = true"))
        assertTrue(android.contains("judgeGate.withLock"))
        assertTrue(android.contains("if (judgePending.decrementAndGet() > 0)"))
        val ios = repoFile("apps/ios/Qlutch/Home/PracticeFlow.swift").readText()
        assertTrue(ios.contains("let queueJudge = multi && local != nil"))
        assertTrue(ios.contains("if queueJudge { judgePending += 1 } else { busy = true }"))
        assertTrue(ios.contains("await judgeGate.acquire()"))
        assertTrue(ios.contains("if judgePending > 0"))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("Missing $relative")
    }
}