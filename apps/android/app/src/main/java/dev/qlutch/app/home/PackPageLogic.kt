package dev.qlutch.app.home

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class PackTab { MAP, MATERIALS, LEADERBOARD }

internal enum class PackOpen { Ready, Missing, Failed, AuthExpired }

internal data class PackOpenDecision(val kind: PackOpen, val message: String = "")

internal enum class MapMode { PROGRESS, LIST }

internal data class PackNodeView(
    val id: String,
    val kind: String,
    val title: String,
    val position: Int,
    val crystal: String?,
    val cardCount: Int,
    val isCurrent: Boolean,
    val parentId: String = "",
)

internal object PackPageLogic {
    const val TOAST_CLOSED = "功能尚未开放"
    const val OWNED = "由我创建"
    const val TAB_MAP = "知识地图"
    const val TAB_MATERIALS = "材料原件"
    const val TAB_BOARD = "好友排行榜"
    const val MANUAL_TITLE = "手动新增知识点"
    const val MANUAL_META = "加到这条学习路径"
    const val BACK_CURRENT = "回到当前"
    const val NOTES_TITLE = "把刷题卡生成学习笔记"
    const val NOTES_BODY = "用本包里的刷题卡，整理一份可阅读、可编辑的学习笔记。"
    const val GENERATE_NOTES = "生成学习笔记"
    const val ADD_IMPORT = "添加导入"
    const val ADD_NOTE = "添加笔记"
    const val SHARE = "分享知识包"
    const val SHARE_HINT = "邀请好友一起来练这个知识包"
    const val CARD_HINT = "点按并拖选，可标出关键词"
    const val PRIVACY = "教材不用于训练模型"
    const val PK_TITLE = "与好友 PK"
    const val PK_HINT = "邀请好友一起抢答这包"
    const val PK_START = "开始"
    const val INVITE_TITLE = "想让好友也出现在这里？"
    const val INVITE_BODY = "把这个知识包分享给他们"
    const val READING_QUOTA = "阅读原件不消耗练习额度；额度用尽时仍可进入本页。本页不覆盖付费锁。"
    const val PREV_PAGE = "上一页"
    const val NEXT_PAGE = "下一页"
    const val NOT_FOUND = "找不到对应内容"
    const val LOAD_FAILED = "暂时无法打开这个知识包"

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
    const val MARK = "49de48c16b816206a89237b46541430db82d6b7e"
    const val GEM_MASTERED = "16a7aa4d138db9897ed2b60afe244b6c5f0badbc"
    const val GEM_HALF = "8fda5b37ab4cea088a3bb278ff101b75efbcfa91"
    const val GEM_DUSTY = "8e27e2bc92a59d61ae581f6988f90af1c493646c"
    const val GEM_UNLEARNED = "3ea142dc40242a577b46c4465802706f11820e7e"
    const val GEM_MANUAL = "52078e624ed6385c80d42b9e92cb295efe46ef1a"
    const val COVER = "5fbf44f2a55c27fde4cb27d9fe346937efaea3f7"
    const val ICON_IMPORT = "bfca002b9216dfb7c7d467e84b85deec3abe5be8"
    const val ICON_NOTE = "7cbf160fbc17345ed41cec7bc83ba20703b656a2"
    const val ICON_SHARE = "39c2e44eaa789c72289aea0e185702ddc750a606"

    val progressPads = intArrayOf(4, 48, 86, 104, 64, 12)
    val listPads = intArrayOf(4, 60, 86, 104, 64, 12)

    fun parsePackId(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val prefix = "qlutch://pack/"
        if (!raw.startsWith(prefix)) return null
        val id = raw.removePrefix(prefix).substringBefore('?').substringBefore('#').trim('/')
        if (id.isEmpty() || id.contains("/")) return null
        return id
    }

    fun pad(mode: MapMode, index: Int): Int {
        val table = if (mode == MapMode.PROGRESS) progressPads else listPads
        return table[index.mod(table.size)]
    }

    fun gemSize(mode: MapMode, isCurrent: Boolean): Int {
        if (mode == MapMode.PROGRESS && isCurrent) return 80
        return 56
    }

    fun currentNode(nodes: List<PackNodeView>): PackNodeView? {
        return nodes.firstOrNull { it.kind == "point" && it.isCurrent }
    }

    fun buttonLabel(current: PackNodeView?): String {
        val title = current?.title?.trim().orEmpty()
        if (title.isEmpty()) return "开始刷题"
        return "攻克「$title」· 开始刷题"
    }

    fun cardLine(count: Int): String = "$count 张题卡"

    fun experienceLine(experience: Int): String = "$experience 经验"

    fun gemAsset(crystal: String?): String = when (crystal) {
        "mastered" -> GEM_MASTERED
        "half_cleared" -> GEM_HALF
        "dusty" -> GEM_DUSTY
        else -> GEM_UNLEARNED
    }

    fun usesExistingPack(appendPackId: String): Boolean = appendPackId.isNotEmpty()

    fun sheetPacks(packId: String, title: String): List<KnownPack> {
        if (packId.isBlank()) return emptyList()
        return listOf(KnownPack(packId, title))
    }
}

internal object PackLink {
    var packId by mutableStateOf<String?>(null)
        private set

    fun offer(intent: Intent?) {
        val id = PackPageLogic.parsePackId(intent?.data?.toString())
        if (!id.isNullOrEmpty()) packId = id
    }

    fun clear() {
        packId = null
    }
}
