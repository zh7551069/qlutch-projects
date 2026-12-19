package cn.com.qlutch.app.home

internal data class SolutionTurn(val question: String, val reply: String)

internal data class SolutionLayout(
    val paragraphs: List<String>,
    val points: List<String>,
    val turns: List<SolutionTurn>,
)

internal object PracticeRules {
    const val LOADING = "加载中"
    const val MODE = "强化记忆"
    /** 刷题页顶栏展示名。不改变开局模式，服务端 mode_label 仍是「强化记忆」。 */
    const val DISPLAY = "记忆模式"
    const val LOADING_HOLD_MS = 800L
    const val ACTIVE_ELAPSED_CAP_MS = 12L * 60L * 60L * 1000L
    const val ELAPSED_SYNC_SLACK_MS = 5_000L
    const val KEY_POINTS = "核心要点"
    const val SOLUTION_AUTHOR = "Qlutch"
    const val DETAIL = "详解"
    const val NEXT = "下一题"
    const val REVEAL = "答案"
    const val ASK_FRIEND_TOAST = "即将开放"
    const val SUBMIT = "提交"
    const val PENDING = "功能待开始"
    const val COOLDOWN = "专注恢复中，大约每 10 分钟回 1 颗"
    const val FOCUS_TITLE = "专注心耗尽"
    const val SKIP_COINS = "花费2000金币跳过"
    const val OPEN_VIP = "✦ 开通VIP"
    const val CONTINUE = "继续"
    const val HARD = "来一轮艰难模式"
    const val SPEED = "来一轮竞速模式"
    const val CHALLENGE = "用这套卡组挑战好友"
    const val HINT = "提示"
    const val ANSWER = "答案"
    const val SOLUTION = "解答"
    const val ASK_FRIEND = "求助好友"
    const val SHARE = "分享"
    const val FOLLOW = "追问"
    const val ASK_PLACEHOLDER = "输入你的问题..."
    const val PLAIN = "小白解答"
    const val PLAIN_BUBBLE = "用更简单的话说一遍，像讲给小朋友听。"
    const val PLAIN_TITLE = "用更简单的话来说"
    const val EXPERIENCE = "经验"
    const val ALPHA_FAILED = "无法解出奔跑动画的透明通道"
    const val NO_CURRENT = "当前没有要攻克的知识点"

    fun cardLine(count: Int): String = "$count 张题卡"

    fun primaryLabel(isLast: Boolean): String = NEXT

    fun primaryEnabled(selectedCount: Int): Boolean = true

    fun showConfetti(reduceMotion: Boolean): Boolean = !reduceMotion

    fun progress(answered: Int, total: Int): String = "$answered / $total"

    fun progressFraction(answered: Int, total: Int): Float {
        if (total <= 0) return 0f
        return answered.coerceIn(0, total).toFloat() / total.toFloat()
    }

    /** 服务端旧计时把离开期间按墙钟算进 elapsed_ms。超过本轮合理上限的值不拿来当本轮用时。 */
    fun activeElapsedBase(serverMs: Long): Long {
        if (serverMs <= 0L) return 0L
        if (serverMs > ACTIVE_ELAPSED_CAP_MS) return 0L
        return serverMs
    }

    /** 前台计时为准。服务端若把离开期间加进去，会一下子超前，这时保留本地用时。 */
    fun mergeActiveElapsed(localMs: Long, serverMs: Long): Long {
        if (serverMs <= 0L || serverMs > ACTIVE_ELAPSED_CAP_MS) return localMs
        if (serverMs > localMs + ELAPSED_SYNC_SLACK_MS) return localMs
        return maxOf(localMs, serverMs)
    }

    fun layoutSolution(body: String): SolutionLayout {
        // 服务端把追问历史追加在解答正文后面。输出解答稿没有这些块，打开时不画出来。
        val main = body.substringBefore("\n\n追问：").trim()
        val history = body.substringAfter("\n\n追问：", "").trim()
        val paragraphs = mutableListOf<String>()
        val points = mutableListOf<String>()
        val marker = "小松鼠把这题摊开："
        if (main.contains(marker)) {
            val after = main.substringAfter(marker)
            val clausePart = after.substringBefore("。")
            val tail = after.substringAfter("。", "").trim()
            points += clausePart.split("；").map { it.trim().trimEnd('。') }.filter { it.isNotEmpty() }
            if (tail.isNotEmpty()) paragraphs += tail
        }
        if (paragraphs.isEmpty() && main.isNotEmpty()) paragraphs += main
        if (points.isEmpty() && main.isNotEmpty()) points += main
        val turns = if (history.isEmpty()) {
            emptyList()
        } else {
            history.split("\n\n追问：").map { chunk ->
                val question = chunk.substringBefore("\n小松鼠：").trim()
                val reply = chunk.substringAfter("\n小松鼠：", "").trim()
                SolutionTurn(question, reply)
            }.filter { it.question.isNotEmpty() || it.reply.isNotEmpty() }
        }
        return SolutionLayout(paragraphs, points, turns)
    }

    /** 已存选项把知识点名写进了正文。展示时拿掉名称和包着它的引号，判断句留下。判题仍用 option id。 */
    fun displayOption(text: String, pointTitle: String): String {
        val raw = text.trim()
        if (raw == "正确" || raw == "错误") return raw
        val title = pointTitle.trim()
        if (title.isEmpty() || !raw.contains(title)) return raw
        var next = raw
        listOf("「" to "」", "“" to "”", "\"" to "\"", "'" to "'").forEach { (open, close) ->
            next = next.replace(open + title + close, "")
        }
        next = next.replace(title, "")
        listOf("「」", "“”", "\"\"", "''").forEach { next = next.replace(it, "") }
        next = next.replace(Regex("\\s+"), "")
        next = next.trim { it.isWhitespace() || it in "、，,；;：:·" }
        if (next.isEmpty()) return raw
        return when (next) {
            "要掌握里的" -> "要掌握的内容"
            "和无关" -> "和本知识点无关"
            else -> next
        }
    }

    /** 已存题干把同一个知识点名写了两遍。clause 与 title 相同时只留一次，句子仍通顺。两者不同则原样留下。 */
    
    
    data class CardLearningUi(val key: String, val label: String, val iconName: String, val colorArgb: Long)

    /**
     * 答题卡学习状态（附件3 预览，待辉确认中文与颜色）。
     * 当前会话契约只有 needs_recall，完整 New/Learning/Mastered/Forgotten 服务端字段尚未下发。
     * 能确定：needs_recall/判错 -> Retry；其余默认 New。颜色暂用附件1/2 可见样例（绿/红），Mastered/Forgotten 未接到数据。
     */
    fun cardLearningState(
        browsing: Boolean,
        showOptions: Boolean,
        needsRecall: Boolean,
        judgedWrong: Boolean,
    ): CardLearningUi {
        return when {
            browsing -> CardLearningUi("learning", "学习中", "GraduationCap", 0xFF0F9F6E)
            needsRecall || judgedWrong -> CardLearningUi("retry", "重做", "ArrowsCounterClockwise", 0xFFE11D48)
            !showOptions -> CardLearningUi("new", "新题", "Plant", 0xFF0F9F6E)
            else -> CardLearningUi("new", "新题", "Plant", 0xFF0F9F6E)
        }
    }

    fun stripTypePrefix(stem: String): String {
        var next = stem.trim()
        listOf("单选题：", "多选题：", "判断题：", "单选：", "多选：", "判断：").forEach { prefix ->
            if (next.startsWith(prefix)) next = next.removePrefix(prefix).trim()
        }
        return next
    }

        fun displayStem(stem: String, pointTitle: String): String {
        val raw = stem.trim()
        val title = pointTitle.trim()
        val deduped = if (title.isEmpty()) {
            raw
        } else {
            val quoted = "「$title」"
            when (raw) {
                "多选题：关于${quoted}的${quoted}，哪些说法站得住？" -> "多选题：关于${quoted}，哪些说法站得住？"
                "关于${quoted}，哪一项是在考查${quoted}？" -> "关于${quoted}，哪一项是在考查这个知识点？"
                "${quoted}是${quoted}里需要掌握的内容。" -> "${quoted}是需要掌握的内容。"
                "${quoted}和${quoted}毫无关系。" -> "${quoted}和本知识点毫无关系。"
                else -> raw
            }
        }
        return stripTypePrefix(deduped)
    }

    fun elapsedLabel(ms: Long): String {
        val seconds = (ms / 1000L).coerceAtLeast(0L)
        return "%d:%02d".format(seconds / 60L, seconds % 60L)
    }

    fun crystalLabel(state: String): String = when (state) {
        "mastered" -> "掌握"
        "half_cleared" -> "擦到一半"
        else -> state
    }

    fun breadcrumb(pack: String, chapter: String, point: String): String {
        return listOf(pack, chapter, point).filter { it.isNotBlank() }.joinToString(" · ")
    }

    /**
     * 知识点通过：这一组题卡都没有答错过。服务端把这种情况记成 crystal mastered。
     * 做完但有过答错是 half_cleared，会话同样 completed，但不播 success，也不出完成激励。
     */
    fun knowledgePointPassed(crystalState: String?): Boolean = crystalState == "mastered"

    /**
     * 一次答对率：会话内 coins_earned 只累加首答金币（默认 1/题），相对 total_count。
     * floor 百分比，clamp 0…100；total_count≤0 时为 0。
     */
    fun firstTryRatePercent(coinsEarned: Long, totalCount: Long): Int {
        if (totalCount <= 0L) return 0
        val raw = coinsEarned * 100L / totalCount
        return raw.coerceIn(0L, 100L).toInt()
    }

    fun firstTryRatePercent(coinsEarned: Int, totalCount: Int): Int =
        firstTryRatePercent(coinsEarned.toLong(), totalCount.toLong())

    /** 与服务端 practiceSolutionText 同口径。完成页讲解在会话已结束后可作本地回退。 */
    fun solutionBody(correctOptionTexts: Collection<String>): String {
        val parts = correctOptionTexts.map { it.trim() }.filter { it.isNotEmpty() }
        return "小松鼠把这题摊开：" + parts.joinToString("；") + "。其余说法把范围说窄、说反，或和这个知识点无关。"
    }


    /**
     * 客户端实时判定：题卡已带 correct_option_ids 时，点击当下即可出对错与音效。
     * 多选完成口径对齐服务端：点错则停留；已选正确项覆盖全部正确答案且此前没有错选，才算完成并前进。
     */
    data class LocalOptionClickResult(
        val optionId: String,
        val optionCorrect: Boolean,
        val selectedIds: List<String>,
        val correctIds: List<String>,
        val cardComplete: Boolean,
        val stayOnCard: Boolean,
        val autoAdvance: Boolean,
        val progressAdvances: Boolean,
        val verdicts: List<Pair<String, Boolean>>,
    )

    fun evaluateOptionClick(
        cardType: String,
        correctIds: Collection<String>?,
        previouslySelected: Collection<String>,
        previouslyWrongSettled: Boolean,
        clickedId: String,
    ): LocalOptionClickResult? {
        val answers = correctIds?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct().orEmpty()
        if (answers.isEmpty()) return null
        val answerSet = answers.toSet()
        val optionCorrect = clickedId in answerSet
        val selected = LinkedHashSet<String>()
        previouslySelected.forEach { if (it.isNotBlank()) selected.add(it) }
        selected.add(clickedId)
        val wrongSettled = previouslyWrongSettled || !optionCorrect
        val selectedCorrect = selected.count { it in answerSet }
        val multi = cardType == "multiple_choice"
        val cardComplete: Boolean
        val stayOnCard: Boolean
        val progressAdvances: Boolean
        if (multi) {
            if (!optionCorrect) {
                cardComplete = false
                stayOnCard = true
                progressAdvances = false
            } else if (selectedCorrect >= answers.size && !wrongSettled) {
                cardComplete = true
                stayOnCard = false
                progressAdvances = true
            } else {
                cardComplete = false
                stayOnCard = true
                progressAdvances = false
            }
        } else {
            cardComplete = true
            if (optionCorrect) {
                stayOnCard = false
                progressAdvances = !previouslyWrongSettled
            } else {
                stayOnCard = true
                progressAdvances = false
            }
        }
        val verdicts = selected.map { id -> id to (id in answerSet) }
        return LocalOptionClickResult(
            optionId = clickedId,
            optionCorrect = optionCorrect,
            selectedIds = selected.toList(),
            correctIds = answers,
            cardComplete = cardComplete,
            stayOnCard = stayOnCard,
            autoAdvance = cardComplete && !stayOnCard,
            progressAdvances = progressAdvances,
            verdicts = verdicts,
        )
    }

    fun trail(nodes: List<PackNodeView>, nodeId: String): String {
        val point = nodes.firstOrNull { it.id == nodeId } ?: return ""
        val chapter = nodes.firstOrNull { it.id == point.parentId }
        val pack = chapter?.let { node -> nodes.firstOrNull { it.id == node.parentId } }
        return breadcrumb(pack?.title.orEmpty(), chapter?.title.orEmpty(), point.title)
    }
}
