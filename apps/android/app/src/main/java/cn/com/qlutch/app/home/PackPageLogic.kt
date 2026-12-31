package cn.com.qlutch.app.home

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class PackTab { PATH, MATERIALS, BOARD }

internal enum class PackOpen { Ready, Missing, Failed, AuthExpired }

internal data class PackOpenDecision(val kind: PackOpen, val message: String = "")

internal enum class PathFace { PROGRESS, DONE, SPROUT, SPROUT_MUTED }

internal data class PackNodeView(
    val id: String,
    val kind: String,
    val title: String,
    val position: Int,
    val crystal: String?,
    val cardCount: Int,
    val isCurrent: Boolean,
    val parentId: String = "",
    val progress: Int? = null,
    /** "waiting"/"generating" while practice cards for this point are being generated; null otherwise. */
    val cardGeneration: String? = null,
)

internal object PackPageLogic {
    const val TOAST_CLOSED = "功能尚未开放"
    const val TOAST_CARDS_GENERATING = "题卡正在生成，请稍后重试"
    const val TAB_PATH = "学习路径"
    const val TAB_MATERIALS = "学习材料"
    const val TAB_BOARD = "排行榜"
    const val START = "开始学习"
    const val CURRENT_STEP = "当前进度"
    const val ADD_POINT = "添加知识点"
    const val OWNED = "自己"
    const val EARN_TITLE = "分享知识包，赚金币"
    const val EARN_SUB = "每次保存 +250 金币"
    const val ADD_IMPORT = "添加导入"
    const val ADD_NOTE = "添加笔记"
    const val CARDS = "题卡"
    const val NOTES = "笔记"
    const val IMPORTS = "导入"
    const val VIEW_ALL = "查看全部"
    const val HIGHLIGHT = "按住拖动以划选关键词"
    const val LIVE_TITLE = "Qlutch Live"
    const val LIVE_SUB = "和好友一起玩"
    const val LIVE_START = "开始"
    const val YOU = "你"
    const val EMPTY_TITLE = "想让好友出现在这里？"
    const val EMPTY_BODY = "把知识包分享给他们"
    const val SHARE = "分享知识包"
    const val ROW_IMPORT = "导入"
    const val ROW_CARDS = "题卡"
    const val ROW_COURSE = "课程"
    const val ROW_NOTES = "笔记"
    const val SUB_IMPORT = "Notes, YouTube, PDF..."
    const val SUB_CARDS = "Write your own cards"
    const val SUB_COURSE = "Make a step-by-step lesson"
    const val SUB_NOTES = "Create freeform notes"
    const val UNNAMED = "未命名"
    const val NOT_FOUND = "找不到对应内容"
    const val LOAD_FAILED = "暂时无法打开这个知识包"
    const val CARD_PREVIEW = 3
    const val NOTE_SOURCE = "paste_note"
    const val PROGRESS_RING = "progress-ring"

    private val progressTiers = intArrayOf(0, 25, 50, 75, 90)

    private val pathIndents = intArrayOf(0, 24, 73, 93, 73, 24)

    /** Manuscript positions on the 390 frame. Callers scale these once. */
    const val LOGIC_RELATION_LEFT = 177f
    const val LOGIC_RELATION_TOP = 704.48f
    const val ADD_POINT_LEFT = 137.52f
    const val ADD_POINT_TOP = 799.38f

    private const val PATH_EDGE = 16f
    private const val NODE_ICON = 68.4f
    private const val TITLE_GAP = 12f
    private const val ADD_POINT_TOP_WAS = 792.38f
    private const val ADD_ICON_TOP = 771.33f

    /**
     * Only a real 404 / NOT_FOUND, or a parsed pack the learner does not own, is missing.
     * A request that never completes, a parse failure, and any other status stay off that copy.
     * 401 AUTH_EXPIRED keeps the login-expired line.
     */
    fun decidePackOpen(
        status: Int?,
        code: String,
        serverMessage: String,
        parsed: Boolean,
        owned: Boolean,
    ): PackOpenDecision {
        if (status == null) return PackOpenDecision(PackOpen.Failed, LOAD_FAILED)
        if (status == 401 && code == "AUTH_EXPIRED") {
            return PackOpenDecision(PackOpen.AuthExpired, serverMessage.ifBlank { "登录已失效" })
        }
        if (status == 404 || code == "NOT_FOUND") return PackOpenDecision(PackOpen.Missing)
        if (status != 200) return PackOpenDecision(PackOpen.Failed, serverMessage.ifBlank { LOAD_FAILED })
        if (!parsed) return PackOpenDecision(PackOpen.Failed, LOAD_FAILED)
        if (!owned) return PackOpenDecision(PackOpen.Missing)
        return PackOpenDecision(PackOpen.Ready)
    }

    fun parseLiveJoinCode(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val text = raw.trim()
        val prefix = "qlutch://live/join"
        if (!text.startsWith(prefix, ignoreCase = true)) return null
        val rest = text.substring(prefix.length)
        if (rest.startsWith("?")) {
            val q = rest.removePrefix("?").substringBefore('#').split('&')
                .mapNotNull { part ->
                    val kv = part.split('=', limit = 2)
                    if (kv.size == 2 && kv[0] == "code") kv[1].trim().ifEmpty { null } else null
                }.firstOrNull()
            return q?.uppercase()
        }
        val code = rest.trimStart('/').substringBefore('?').substringBefore('#').trim()
        return code.takeIf { it.isNotEmpty() }?.uppercase()
    }

    fun parsePackId(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val prefix = "qlutch://pack/"
        if (!raw.startsWith(prefix)) return null
        val id = raw.removePrefix(prefix).substringBefore('?').substringBefore('#').trim('/')
        if (id.isEmpty() || id.contains("/")) return null
        return id
    }

    fun pathIndent(index: Int): Int = pathIndents[index.mod(pathIndents.size)]

    /**
     * Gap after the node icon. The fifth sample title lands on [LOGIC_RELATION_LEFT].
     * Its top stays [LOGIC_RELATION_TOP]; [logicRelationTitleDrop] is zero.
     */
    fun nodeTitleGap(index: Int): Float {
        if (index != 4) return TITLE_GAP
        return LOGIC_RELATION_LEFT - PATH_EDGE - pathIndent(4) - NODE_ICON
    }

    /** Gap that places 「添加知识点」 on [ADD_POINT_LEFT] beside the sample plus frame. */
    fun addPointTitleGap(): Float = ADD_POINT_LEFT - PATH_EDGE - pathIndent(5) - NODE_ICON

    /** Manuscript moved 792.38 → [ADD_POINT_TOP], a 7px drop. */
    fun addPointTitleDrop(): Float = ADD_POINT_TOP - ADD_POINT_TOP_WAS

    /** Top of 「添加知识点」 measured from the plus frame at 771.33. */
    fun addPointTitleTopInset(): Float = ADD_POINT_TOP - ADD_ICON_TOP

    /** 「纵向与横向逻辑关系」 keeps manuscript top [LOGIC_RELATION_TOP]. */
    fun logicRelationTitleDrop(): Float = LOGIC_RELATION_TOP - 704.48f

    fun currentNode(nodes: List<PackNodeView>): PackNodeView? {
        return nodes.firstOrNull { it.kind == "point" && it.isCurrent }
    }

    /**
     * Current wins over the ring and the check. Half-cleared and dusty nodes
     * that are not current use the ring. Unlearned stays the muted sprout.
     * The trailing plus node is not a face.
     */
    fun pathFace(crystal: String?, isCurrent: Boolean): PathFace = when {
        // 验收：进行中与待开始都用立体进度环；mastered 仍为完成勾。isCurrent 另驱动波纹。
        crystal == "mastered" -> PathFace.DONE
        else -> PathFace.PROGRESS
    }

    /** Highest tier that does not exceed the server percent. Missing stays on the 0 tier. */
    fun progressTier(percent: Int?): Int {
        val value = (percent ?: 0).coerceIn(0, 100)
        var chosen = 0
        for (step in progressTiers) {
            if (step <= value) chosen = step
        }
        return chosen
    }

    /** Dev stage: every tier shares the one sample ring. */
    fun progressRingAsset(tier: Int): String = when (tier) {
        0, 25, 50, 75, 90 -> PROGRESS_RING
        else -> PROGRESS_RING
    }

    /** Null means the map omitted the field: draw the ring and leave the center blank. */
    fun ringLabel(progress: Int?): String? {
        val value = progress ?: return null
        return "${value.coerceIn(0, 100)}%"
    }

    fun questionLine(count: Int): String = "$count 题"

    fun xpLine(experience: Long): String = "$experience XP"

    fun counted(label: String, count: Int): String = "$label ($count)"

    fun visibleCardCount(total: Int, expanded: Boolean): Int {
        if (total <= 0) return 0
        if (expanded) return total
        return minOf(CARD_PREVIEW, total)
    }

    fun hasFriends(selfFlags: List<Boolean>): Boolean = selfFlags.any { !it }

    fun selfExperience(rows: List<Pair<Boolean, Long>>): Long =
        rows.firstOrNull { it.first }?.second ?: 0L

    fun usesExistingPack(appendPackId: String): Boolean = appendPackId.isNotEmpty()

    fun sheetPacks(packId: String, title: String): List<KnownPack> {
        if (packId.isBlank()) return emptyList()
        return listOf(KnownPack(packId, title))
    }
}

internal object PackLink {
    var packId by mutableStateOf<String?>(null)
        private set
    var liveJoinCode by mutableStateOf<String?>(null)
        private set

    fun offer(intent: Intent?) {
        val raw = intent?.data?.toString()
        val live = PackPageLogic.parseLiveJoinCode(raw)
        if (!live.isNullOrEmpty()) {
            liveJoinCode = live
            return
        }
        val id = PackPageLogic.parsePackId(raw)
        if (!id.isNullOrEmpty()) packId = id
    }

    fun clear() {
        packId = null
    }

    fun clearLiveJoin() {
        liveJoinCode = null
    }
}
