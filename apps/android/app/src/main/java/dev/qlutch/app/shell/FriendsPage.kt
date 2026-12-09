package dev.qlutch.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import dev.qlutch.app.ApiConfig
import dev.qlutch.app.relayFailure
import dev.qlutch.app.home.HomeArt
import dev.qlutch.app.home.HomeDockMetrics
import dev.qlutch.app.home.tabScale
import dev.qlutch.app.ui.KnowledgePack
import dev.qlutch.app.ui.PackLayout
import dev.qlutch.app.ui.PackOwner
import dev.qlutch.contract.CatalogPack
import dev.qlutch.contract.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private enum class FriendsSurface {
    Entry,
    Search,
    Create,
    Emoji,
    Find,
    Chat,
    Files,
    Quiz,
    Share,
    Gift,
}

private data class ChatPreview(
    val id: String,
    val name: String,
    val preview: String,
    val time: String,
    val art: String,
    val peerId: String? = null,
)

private data class FriendInvite(val name: String, val mutual: String)

private val invitesCollapsed = listOf(
    FriendInvite("周晚晚", "7 位共同好友"),
    FriendInvite("陈一舟", "7 位共同好友"),
    FriendInvite("苏小北", "6 位共同好友"),
)

private val invitesMore = listOf(
    FriendInvite("何清欢", "5 位共同好友"),
    FriendInvite("顾南山", "5 位共同好友"),
    FriendInvite("叶明亮", "5 位共同好友"),
)

private val topics = listOf(
    "金字塔结构的表达方式",
    "决策中的层级规则",
    "记忆曲线与间隔复习",
    "古代文化中的象征",
    "工具如何接入智能系统",
    "规则系统与自适应架构",
)

private val emojiBoard = listOf(
    "😀", "😁", "😂", "🤣", "😊", "😍", "😘", "😎",
    "🤔", "😴", "🤗", "🤩", "🥳", "😇", "🤓", "😈",
    "👍", "👏", "🙏", "💪", "🔥", "✨", "🎉", "❤️",
    "📚", "✏️", "🧠", "🎯", "🏆", "⭐", "🌈", "🍀",
)

/**
 * Friends frames 01–16. Read-only: no messages, groups, shares, gifts, or friend writes.
 * Demo numbers stay on screen and are not account data.
 */
@Composable
internal fun FriendsPage(bottomInset: Dp, accessToken: String, onLive: () -> Unit, onAuthExpired: (String) -> Unit = {}) {
    var surface by rememberSaveable { mutableStateOf(FriendsSurface.Entry) }
    var query by rememberSaveable { mutableStateOf("") }
    var keyboard by rememberSaveable { mutableStateOf(true) }
    var groupName by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf("😊") }
    var privateGroup by rememberSaveable { mutableStateOf(true) }
    var membersInvite by rememberSaveable { mutableStateOf(true) }
    var membersSpeak by rememberSaveable { mutableStateOf(true) }
    var findExpanded by rememberSaveable { mutableStateOf(false) }
    var quizTopics by rememberSaveable { mutableStateOf(false) }
    var permission by rememberSaveable { mutableStateOf("查看权限") }
    var permissionOpen by rememberSaveable { mutableStateOf(false) }
    var packPicked by rememberSaveable { mutableStateOf(false) }
    var attached by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    var plus by rememberSaveable { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf("") }
        fun flash(text: String) {
            notice = text
            dev.qlutch.app.ui.showCapsule(text)
        }
    var conversationId by rememberSaveable { mutableStateOf("") }
    var conversationTitle by rememberSaveable { mutableStateOf("") }
    var sendKind by rememberSaveable { mutableStateOf("text") }
    var giftQty by rememberSaveable { mutableStateOf(ShellRules.giftStepperStart) }
    var coins by remember { mutableStateOf<Long?>(null) }
    var giftShort by rememberSaveable { mutableStateOf(false) }
    var writeKey by rememberSaveable { mutableStateOf("") }
    var chats by remember { mutableStateOf<List<ChatPreview>>(emptyList()) }
    var packs by remember { mutableStateOf<List<CatalogPack>>(emptyList()) }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var pickedPack by rememberSaveable { mutableStateOf("") }
    var pickedTopic by rememberSaveable { mutableStateOf("") }
    var qr by rememberSaveable { mutableStateOf("") }
    val remote = remember { ShellRemote(ApiConfig.BASE_URL) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val dock = HomeDockMetrics.footerHeight() + bottomInset
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null || conversationId.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val sent = withContext(Dispatchers.IO) { uploadAttachment(context, remote, accessToken, conversationId, uri) }
            if (sent.ok) flash("") else relayFailure(sent.code, sent.message, onAuthExpired) { flash(it) }
        }
    }

    fun reloadChats() {
        if (accessToken.isEmpty()) return
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { remote.chats(accessToken) }
            if (loaded.ok) {
                chats = loaded.value.orEmpty().map {
                    ChatPreview(it.conversation_id, it.title, it.preview, ShellRules.clockLabel(it.updated_at), HomeArt.avatarLin)
                }
            } else relayFailure(loaded.code, loaded.message, onAuthExpired) { flash(it)}
            val catalog = withContext(Dispatchers.IO) { remote.mine(accessToken) }
            if (catalog.ok) packs = catalog.value.orEmpty()
            else if (catalog.code == "AUTH_EXPIRED") onAuthExpired(catalog.message.ifBlank { "登录已失效" })
        }
    }

    LaunchedEffect(accessToken) { reloadChats() }

    fun notStarted() { flash(ShellCopy.notStarted)}

    fun go(next: FriendsSurface) {
        flash("")
        plus = false
        surface = next
    }

    fun openChat(chat: ChatPreview) {
        conversationId = chat.id
        conversationTitle = chat.name
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { remote.messages(accessToken, chat.id) }
            if (loaded.ok) messages = loaded.value.orEmpty() else relayFailure(loaded.code, loaded.message, onAuthExpired) { flash(it)}
        }
        go(FriendsSurface.Chat)
    }

    fun submit(path: String, json: String, onFail: (String, String) -> Unit = { code, message -> relayFailure(code, message, onAuthExpired) { flash(it)} }, onOk: () -> Unit) {
        val key = writeKey.ifBlank { remote.freshKey().also { writeKey = it } }
        scope.launch {
            val result = withContext(Dispatchers.IO) { remote.post(path, key, accessToken, json) }
            if (result.ok) {
                writeKey = ""
                flash("")
                onOk()
            } else onFail(result.code, result.message)
        }
    }

    Box(Modifier.fillMaxSize().background(ShellTone.page)) {
        val entryBehind = surface == FriendsSurface.Entry || surface == FriendsSurface.Create || surface == FriendsSurface.Emoji
        val chatBehind = surface == FriendsSurface.Chat || surface == FriendsSurface.Quiz || surface == FriendsSurface.Share || surface == FriendsSurface.Gift
        when {
            entryBehind -> EntryBody(
                dock = dock,
                chats = chats,
                onLive = onLive,
                onSearch = { keyboard = true; go(FriendsSurface.Search) },
                onChat = { openChat(it) },
                onWave = { peer ->
                    if (!ShellRules.peerSubmittable(peer)) flash("找不到对应内容")
                    else submit("/v1/social/greetings", JSONObject().put("peer_account_id", peer).toString()) {}
                },
                onCreate = { go(FriendsSurface.Create) },
                onFind = { findExpanded = false; go(FriendsSurface.Find) },
                onFab = { go(FriendsSurface.Create) },
            )
            surface == FriendsSurface.Search -> SearchBody(
                dock = dock,
                chats = chats,
                query = query,
                keyboard = keyboard,
                onQuery = { query = it },
                onDone = { keyboard = false },
                onClose = { query = ""; go(FriendsSurface.Entry) },
                onChat = { openChat(it) },
            )
            surface == FriendsSurface.Find -> FindBody(
                dock = dock,
                expanded = findExpanded,
                onBack = { go(FriendsSurface.Entry) },
                onExpand = { findExpanded = true },
                onInviteLink = {
                    scope.launch {
                        val link = withContext(Dispatchers.IO) { remote.inviteLink(accessToken) }
                        if (!link.ok || link.value == null) {
                            relayFailure(link.code, link.message, onAuthExpired) { flash(it)}
                            return@launch
                        }
                        qr = link.value.qr_payload
                    }
                },
                onCopy = {
                    scope.launch {
                        val link = withContext(Dispatchers.IO) { remote.inviteLink(accessToken) }
                        val url = link.value?.url
                        if (!link.ok || url.isNullOrEmpty()) relayFailure(link.code, link.message, onAuthExpired) { flash(it)}
                        else {
                            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("invite", url))
                        }
                    }
                },
                onSms = {
                    scope.launch {
                        val link = withContext(Dispatchers.IO) { remote.inviteLink(accessToken) }
                        val url = link.value?.url
                        if (!link.ok || url.isNullOrEmpty()) relayFailure(link.code, link.message, onAuthExpired) { flash(it)}
                        else context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", url))
                    }
                },
                onShare = {
                    scope.launch {
                        val link = withContext(Dispatchers.IO) { remote.inviteLink(accessToken) }
                        val url = link.value?.url
                        if (!link.ok || url.isNullOrEmpty()) relayFailure(link.code, link.message, onAuthExpired) { flash(it)}
                        else context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url), "分享到"))
                    }
                },
                onPerson = { flash("找不到对应内容")},
            )
            chatBehind -> ChatBody(
                dock = dock,
                title = conversationTitle,
                messages = messages,
                draft = draft,
                attached = attached,
                plus = plus,
                onDraft = { draft = it },
                onSend = {
                    if (draft.isBlank() || conversationId.isEmpty()) return@ChatBody
                    val body = draft
                    val kind = sendKind
                    submit("/v1/chats/$conversationId/messages", JSONObject().put("kind", kind).put("body", body).toString()) {
                        draft = ""
                        sendKind = "text"
                        scope.launch {
                            val loaded = withContext(Dispatchers.IO) { remote.messages(accessToken, conversationId) }
                            if (loaded.ok) messages = loaded.value.orEmpty()
                        }
                    }
                },
                onDetach = { attached = false },
                onBack = { attached = false; plus = false; go(FriendsSurface.Entry) },
                onFiles = { go(FriendsSurface.Files) },
                onQuiz = { go(FriendsSurface.Quiz) },
                onShare = { permissionOpen = false; go(FriendsSurface.Share) },
                onGift = {
                    scope.launch {
                        val wallet = withContext(Dispatchers.IO) { remote.coins(accessToken) }
                        if (!wallet.ok) relayFailure(wallet.code, wallet.message, onAuthExpired) { }
                        coins = if (wallet.ok) wallet.value else null
                        giftShort = false
                        go(FriendsSurface.Gift)
                    }
                },
                onPlus = { plus = !plus; flash("")},
                onNotStarted = { notStarted() },
            )
            surface == FriendsSurface.Files -> FilesBody(
                title = conversationTitle,
                dock = dock,
                onBack = { go(FriendsSurface.Chat) },
                onShare = { go(FriendsSurface.Share) },
                onDaily = {
                    val body = JSONObject().put("enabled", true)
                    if (pickedPack.isNotEmpty()) body.put("pack_id", pickedPack)
                    submit("/v1/chats/$conversationId/daily-quizzes", body.toString()) { go(FriendsSurface.Chat) }
                },
                onFile = { picker.launch("*/*") },
                onImage = { picker.launch("image/*") },
            )
            else -> Unit
        }
        if (surface == FriendsSurface.Create || surface == FriendsSurface.Emoji) {
            CreateSheet(
                name = groupName,
                emoji = emoji,
                privateGroup = privateGroup,
                membersInvite = membersInvite,
                membersSpeak = membersSpeak,
                onName = { groupName = it },
                onPrivate = { privateGroup = it },
                onInvite = { membersInvite = it },
                onSpeak = { membersSpeak = it },
                onEmoji = { go(FriendsSurface.Emoji) },
                onCreate = {
                    val body = JSONObject()
                        .put("private", privateGroup)
                        .put("members_can_invite", membersInvite)
                        .put("members_can_speak", membersSpeak)
                    if (groupName.isNotBlank()) body.put("name", groupName)
                    submit("/v1/social/study-groups", body.toString()) {
                        go(FriendsSurface.Entry)
                        reloadChats()
                    }
                },
                onDismiss = { go(FriendsSurface.Entry) },
            )
        }
        if (surface == FriendsSurface.Emoji) {
            EmojiSheet(onPick = { emoji = it; go(FriendsSurface.Create) }, onDismiss = { go(FriendsSurface.Create) })
        }
        if (surface == FriendsSurface.Quiz) {
            QuizSheet(
                topics = quizTopics,
                onTopics = { quizTopics = it },
                packs = packs,
                pickedPack = pickedPack,
                pickedTopic = pickedTopic,
                onPickPack = { pickedPack = it },
                onPickTopic = { pickedTopic = it },
                onGenerate = {
                    val body = JSONObject()
                    if (quizTopics) {
                        if (pickedTopic.isBlank()) {
                            flash("缺少必填字段")
                            return@QuizSheet
                        }
                        body.put("scope", "topic").put("topic", pickedTopic)
                    } else {
                        if (!ShellRules.canOpenPack(pickedPack)) {
                            flash("缺少必填字段")
                            return@QuizSheet
                        }
                        body.put("scope", "pack").put("pack_id", pickedPack)
                    }
                    submit("/v1/chats/$conversationId/quizzes", body.toString()) { notStarted() }
                },
                onDismiss = { go(FriendsSurface.Chat) },
            )
        }
        if (surface == FriendsSurface.Share) {
            ShareSheet(
                permission = permission,
                open = permissionOpen,
                picked = packPicked,
                onTogglePerm = { permissionOpen = !permissionOpen },
                onPerm = { permission = it; permissionOpen = false },
                packs = packs,
                onPick = { pickedPack = it; packPicked = true },
                onShare = {
                    if (!ShellRules.canOpenPack(pickedPack)) {
                        flash("缺少必填字段")
                        return@ShareSheet
                    }
                    submit(
                        "/v1/chats/$conversationId/pack-shares",
                        JSONObject().put("pack_id", pickedPack).put("permission", ShellRules.permissionCode(permission)).toString(),
                    ) { attached = true; go(FriendsSurface.Chat) }
                },
                onAttach = { attached = true; go(FriendsSurface.Chat) },
                onDismiss = { go(FriendsSurface.Chat) },
            )
        }
        if (surface == FriendsSurface.Gift) {
            GiftSheet(
                title = conversationTitle,
                coins = coins,
                quantity = giftQty,
                insufficient = giftShort,
                onMinus = { giftQty = ShellRules.giftQuantity(giftQty - 1) },
                onPlus = { giftQty = giftQty + 1 },
                onSend = {
                    submit(
                        "/v1/chats/$conversationId/gifts",
                        JSONObject().put("kind", "super_heart").put("quantity", ShellRules.giftQuantity(giftQty)).toString(),
                        onOk = { go(FriendsSurface.Chat) },
                        onFail = { code, message ->
                            giftShort = ShellRules.insufficientCoins(code)
                            if (!giftShort) relayFailure(code, message, onAuthExpired) { flash(it)}
                        },
                    )
                },
                onCancel = { go(FriendsSurface.Chat) },
            )
        }
        if (plus && surface == FriendsSurface.Chat) {
            Box(Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = dock + 72.dp)) {
                ShellActionMenu(listOf("文件", "照片", "知识包", "公式", "生成题目")) { item ->
                    plus = false
                    when (item) {
                        "知识包" -> go(FriendsSurface.Share)
                        "生成题目" -> go(FriendsSurface.Quiz)
                        "公式" -> sendKind = "formula"
                        "文件" -> picker.launch("*/*")
                        "照片" -> picker.launch("image/*")
                        else -> notStarted()
                    }
                }
            }
        }
        if (notice.isNotEmpty()) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = dock + 16.dp)) {
                PendingToast(notice)
            }
        }
        if (qr.isNotEmpty()) {
            Box(Modifier.align(Alignment.Center).padding(24.dp).clip(RoundedCornerShape(16.dp)).background(ShellTone.white).padding(16.dp)) {
                Column {
                    Text("二维码", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
                    Text(qr, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    Text("关闭", color = ShellTone.brand, fontFamily = shellSemi, modifier = rememberQuietClick { qr = "" }.padding(top = 12.dp))
                }
            }
        }
    }
}

@Composable
private fun EntryBody(
    dock: Dp,
    chats: List<ChatPreview>,
    onLive: () -> Unit,
    onSearch: () -> Unit,
    onChat: (ChatPreview) -> Unit,
    onWave: (String?) -> Unit,
    onCreate: () -> Unit,
    onFind: () -> Unit,
    onFab: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = dock + 80.dp),
        ) {
            FriendsHeader(onLive, onSearch)
            chats.forEach { chat ->
                ChatRow(chat, onOpen = { onChat(chat) }, onWave = { onWave(chat.peerId) })
            }
            Hero(onCreate, onFind)
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = dock + 12.dp)) {
            PageFab(onFab)
        }
    }
}

@Composable
private fun FriendsHeader(onLive: () -> Unit, onSearch: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(ShellCopy.friendsTitle, color = ShellTone.ink, fontFamily = shellBold, fontSize = 26.sp, modifier = Modifier.weight(1f))
        LiveChip(ShellCopy.onlinePk, HomeArt.livePk, onLive)
        Spacer(Modifier.size(8.dp))
        IconButton("⌕", onSearch)
    }
}

@Composable
private fun ChatRow(chat: ChatPreview, onOpen: () -> Unit, onWave: () -> Unit) {
    val showWave = ShellRules.peerSubmittable(chat.peerId)
    Row(
        rememberQuietClick(onOpen)
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShellImage(chat.art, Modifier.size(52.dp).clip(CircleShape), crop = true)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(chat.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
            Text(chat.preview, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
        if (showWave) {
            Box(
                rememberQuietClick(onWave)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ShellTone.white)
                    .border(1.5.dp, ShellTone.line, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("打招呼", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 13.sp)
            }
        } else {
            Text(chat.time, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Hero(onCreate: () -> Unit, onFind: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShellImage(ShellArt.dino, Modifier.size(148.dp))
        Text("开个团吧", color = ShellTone.ink, fontFamily = shellBold, fontSize = 22.sp, modifier = Modifier.padding(top = 8.dp))
        Text(
            "你可以与相互关注的好友学习、聊天、PK",
            color = ShellTone.muted,
            fontFamily = shellRegular,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
        )
        ShellPrimaryButton("创建学习组", onCreate)
        Spacer(Modifier.height(12.dp))
        ShellSecondaryButton("查找朋友", onFind)
    }
}

@Composable
private fun SearchBody(
    dock: Dp,
    chats: List<ChatPreview>,
    query: String,
    keyboard: Boolean,
    onQuery: (String) -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit,
    onChat: (ChatPreview) -> Unit,
) {
    val shown = chats.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) || it.preview.contains(query, ignoreCase = true) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ShellSearchField(query, "搜索聊天", onQuery) }
            Text("取消", color = ShellTone.brand, fontFamily = shellSemi, fontSize = 15.sp, modifier = rememberQuietClick(onClose).padding(start = 12.dp))
        }
        shown.forEach { chat -> ChatRow(chat, onOpen = { onChat(chat) }, onWave = {}) }
        Spacer(Modifier.weight(1f))
        if (keyboard) {
            ShellKeyboard(
                onInsert = { onQuery(query + it) },
                onDelete = { if (query.isNotEmpty()) onQuery(query.dropLast(1)) },
                onDone = onDone,
            )
        }
        Spacer(Modifier.height(dock))
    }
}

@Composable
private fun CreateSheet(
    name: String,
    emoji: String,
    privateGroup: Boolean,
    membersInvite: Boolean,
    membersSpeak: Boolean,
    onName: (String) -> Unit,
    onPrivate: (Boolean) -> Unit,
    onInvite: (Boolean) -> Unit,
    onSpeak: (Boolean) -> Unit,
    onEmoji: () -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    ShellSheet(tall = false, onDismiss = onDismiss) {
        SheetTitle("给学习组起个名")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                rememberQuietClick(onEmoji).size(44.dp).clip(CircleShape).background(ShellTone.chip),
                contentAlignment = Alignment.Center,
            ) { Text(emoji, fontSize = 22.sp) }
            Spacer(Modifier.size(10.dp))
            Box(Modifier.weight(1f)) { ShellSearchField(name, "学习组名称（选填）", onName) }
        }
        Spacer(Modifier.height(12.dp))
        ToggleLine("私密小组", "仅受邀的人可加入", privateGroup, onPrivate)
        ToggleLine("成员可邀请", "任意成员都可加人", membersInvite, onInvite)
        ToggleLine("成员可发言", "任何人都可以在群里发消息", membersSpeak, onSpeak)
        Spacer(Modifier.height(16.dp))
        ShellPrimaryButton("创建学习组", onCreate)
    }
}

@Composable
private fun ToggleLine(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
            Text(sub, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
        ShellToggle(on, onChange)
    }
}

@Composable
private fun EmojiSheet(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    ShellSheet(tall = true, onDismiss = onDismiss) {
        SheetTitle("选择表情", onDismiss)
        Column {
            emojiBoard.chunked(8).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { item ->
                        Box(rememberQuietClick { onPick(item) }.size(40.dp), contentAlignment = Alignment.Center) {
                            Text(item, fontSize = 24.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FindBody(
    dock: Dp,
    expanded: Boolean,
    onBack: () -> Unit,
    onExpand: () -> Unit,
    onInviteLink: () -> Unit,
    onCopy: () -> Unit,
    onSms: () -> Unit,
    onShare: () -> Unit,
    onPerson: () -> Unit,
) {
    val people = if (expanded) invitesCollapsed + invitesMore else invitesCollapsed
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = dock + 24.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton("‹", onBack)
            Text("查找朋友", color = ShellTone.ink, fontFamily = shellBold, fontSize = 20.sp, modifier = Modifier.padding(start = 8.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("复制链接" to onCopy, "显示二维码" to onInviteLink, "短信" to onSms, "分享到" to onShare).forEach { (label, action) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = rememberQuietClick(action)) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(ShellTone.white).border(1.5.dp, ShellTone.line, CircleShape), contentAlignment = Alignment.Center) {
                        Text(label.take(1), color = ShellTone.ink, fontFamily = shellBold)
                    }
                    Text(label, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Text("查找好友", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        Text("剩余邀请 3/3", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
        people.forEach { person ->
            Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(ShellTone.chip), contentAlignment = Alignment.Center) {
                    Text(person.name.take(1), color = ShellTone.ink, fontFamily = shellBold)
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(person.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
                    Text(person.mutual, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
                }
                Box(
                    rememberQuietClick(onPerson).height(32.dp).clip(RoundedCornerShape(16.dp)).background(ShellTone.brand).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("邀请", color = ShellTone.white, fontFamily = shellSemi, fontSize = 13.sp) }
            }
        }
        if (!expanded) {
            Text(
                "查看另外 12 人",
                color = ShellTone.brand,
                fontFamily = shellSemi,
                fontSize = 14.sp,
                modifier = rememberQuietClick(onExpand).padding(16.dp),
            )
        }
    }
}

@Composable
private fun ChatBody(
    dock: Dp,
    title: String,
    messages: List<ChatMessage>,
    draft: String,
    attached: Boolean,
    plus: Boolean,
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
    onDetach: () -> Unit,
    onBack: () -> Unit,
    onFiles: () -> Unit,
    onQuiz: () -> Unit,
    onShare: () -> Unit,
    onGift: () -> Unit,
    onPlus: () -> Unit,
    onNotStarted: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton("‹", onBack)
            ShellImage(HomeArt.avatarLin, Modifier.padding(start = 8.dp).size(36.dp).clip(CircleShape), crop = true)
            Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
            IconButton("+", onNotStarted)
            Spacer(Modifier.size(8.dp))
            IconButton("▤", onFiles)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("2026年11月21日", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text("13:54", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
            Text("今天", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), textAlign = TextAlign.Center)
            messages.forEach { message ->
                Column(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(ShellTone.white).padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(message.body, color = ShellTone.ink, fontFamily = shellRegular, fontSize = 16.sp)
                }
                Text(ShellRules.clockLabel(message.sent_at), color = ShellTone.muted, fontSize = 11.sp, fontFamily = shellRegular, modifier = Modifier.padding(top = 4.dp))
            }
            Text("15:05", color = ShellTone.muted, fontSize = 11.sp, fontFamily = shellRegular, modifier = Modifier.padding(top = 4.dp))
            Text("15:09", color = ShellTone.muted, fontSize = 11.sp, fontFamily = shellRegular)
        }
        Column(Modifier.fillMaxWidth().padding(bottom = dock).background(ShellTone.page).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill("出题", onQuiz)
                Pill("分享", onShare)
                Spacer(Modifier.weight(1f))
                IconButton("🎁", onGift)
                IconButton("♡", onNotStarted)
            }
            if (attached) {
                KnowledgePack(
                    layout = PackLayout.ChatPreview,
                    owner = PackOwner.Mine,
                    title = "金字塔原理",
                    meta = "71 张卡片",
                    accent = ShellTone.greenBar,
                    onOpen = {},
                    onClose = onDetach,
                    scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat()),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(if (plus) "×" else "+", onPlus)
                Spacer(Modifier.size(8.dp))
                Box(Modifier.weight(1f)) { ShellSearchField(draft, "输入消息", onDraft, onDone = onSend) }
            }
        }
    }
}

@Composable
private fun Pill(label: String, onClick: () -> Unit) {
    Box(
        rememberQuietClick(onClick).height(36.dp).clip(RoundedCornerShape(18.dp)).background(ShellTone.white).border(1.5.dp, ShellTone.line, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp) }
}

@Composable
private fun FilesBody(
    title: String,
    dock: Dp,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onDaily: () -> Unit,
    onFile: () -> Unit,
    onImage: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = dock).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton("‹", onBack)
            Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.padding(start = 8.dp))
        }
        FileBlock("每日测验", "设置每日测验", "设置", onDaily)
        FileBlock("共享知识包", "暂无共享知识包", "分享知识包", onShare)
        FileBlock("文件", "暂无文件", "上传文件", onFile)
        FileBlock("图片", "暂无图片", "添加图片", onImage)
    }
}

@Composable
private fun FileBlock(title: String, empty: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(16.dp)).background(ShellTone.white).padding(16.dp)) {
        Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
        Text(empty, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
        Text(action, color = ShellTone.brand, fontFamily = shellSemi, fontSize = 14.sp, modifier = rememberQuietClick(onAction))
    }
}

@Composable
private fun QuizSheet(
    topics: Boolean,
    packs: List<CatalogPack>,
    pickedPack: String,
    pickedTopic: String,
    onPickPack: (String) -> Unit,
    onPickTopic: (String) -> Unit,
    onTopics: (Boolean) -> Unit,
    onGenerate: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    ShellSheet(tall = true, onDismiss = onDismiss) {
        SheetTitle("生成题目", onDismiss)
        Text("出题范围", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp)
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("知识包") { onTopics(false) }
            Pill("主题") { onTopics(true) }
        }
        if (!topics) {
            ShellSearchField(query, "搜索你的知识包", { query = it })
            Spacer(Modifier.height(8.dp))
            packs.filter { query.isBlank() || it.title.contains(query) }.forEach { pack ->
                Text(
                    pack.title,
                    color = if (pack.pack_id == pickedPack) ShellTone.brand else ShellTone.ink,
                    fontFamily = shellSemi,
                    fontSize = 16.sp,
                    modifier = rememberQuietClick { onPickPack(pack.pack_id) }.fillMaxWidth().padding(vertical = 12.dp),
                )
            }
        } else {
            Text("推荐主题", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp)
            topicsList().forEach { topic ->
                Text(
                    topic,
                    color = if (topic == pickedTopic) ShellTone.brand else ShellTone.ink,
                    fontFamily = shellRegular,
                    fontSize = 15.sp,
                    modifier = rememberQuietClick { onPickTopic(topic) }.fillMaxWidth().padding(vertical = 10.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        ShellPrimaryButton("生成", onGenerate)
    }
}

private fun topicsList() = topics

@Composable
private fun ShareSheet(
    permission: String,
    open: Boolean,
    picked: Boolean,
    packs: List<CatalogPack>,
    onTogglePerm: () -> Unit,
    onPerm: (String) -> Unit,
    onPick: (String) -> Unit,
    onShare: () -> Unit,
    onAttach: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    ShellSheet(tall = true, onDismiss = onDismiss) {
        SheetTitle("选择知识包", onDismiss)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("以", color = ShellTone.ink, fontFamily = shellRegular, fontSize = 15.sp)
            Spacer(Modifier.size(8.dp))
            Pill(permission, onTogglePerm)
            Spacer(Modifier.weight(1f))
            Text("分享", color = ShellTone.brand, fontFamily = shellSemi, fontSize = 15.sp, modifier = rememberQuietClick(onShare))
        }
        if (open) {
            Column(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(ShellTone.chip)) {
                listOf("查看权限", "编辑权限").forEach { item ->
                    Text(item, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 15.sp, modifier = rememberQuietClick { onPerm(item) }.fillMaxWidth().padding(14.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ShellSearchField(query, "搜索我的知识包", { query = it })
        packs.filter { query.isBlank() || it.title.contains(query) }.forEach { pack ->
            val chosen = picked && pack.pack_id.isNotEmpty()
            Row(
                rememberQuietClick { onPick(pack.pack_id) }.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(pack.title, color = if (chosen) ShellTone.brand else ShellTone.ink, fontFamily = shellSemi, fontSize = 16.sp, modifier = Modifier.weight(1f))
                if (chosen) Text("✓", color = ShellTone.brand)
            }
        }
        ShellPrimaryButton("分享知识包", onShare)
    }
}

@Composable
private fun GiftSheet(
    title: String,
    coins: Long?,
    quantity: Int,
    insufficient: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    ShellSheet(tall = false, onDismiss = onCancel) {
        Text(coins?.toString().orEmpty(), color = ShellTone.ink, fontFamily = shellBold, fontSize = 28.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text("给${title}送超级小心心！", color = ShellTone.ink, fontFamily = shellBold, fontSize = 18.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("−", color = ShellTone.ink, fontFamily = shellBold, fontSize = 22.sp, modifier = rememberQuietClick(onMinus).padding(12.dp))
            Text(ShellRules.giftQuantity(quantity).toString(), color = ShellTone.brand, fontFamily = shellBold, fontSize = 32.sp, modifier = Modifier.padding(horizontal = 16.dp))
            Text("+", color = ShellTone.ink, fontFamily = shellBold, fontSize = 22.sp, modifier = rememberQuietClick(onPlus).padding(12.dp))
        }
        if (insufficient) {
            Text("金币不足", color = ColorCoin, fontFamily = shellSemi, fontSize = 15.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        } else {
            ShellPrimaryButton("赠送", onSend)
        }
        Spacer(Modifier.height(16.dp))
        ShellSecondaryButton("取消", onCancel)
    }
}

private val ColorCoin = ShellTone.muted

private fun uploadAttachment(
    context: android.content.Context,
    remote: ShellRemote,
    bearer: String,
    conversationId: String,
    uri: Uri,
): ShellLoad<Unit> {
    val resolver = context.contentResolver
    val type = resolver.getType(uri) ?: return ShellLoad(ok = false, message = "服务暂时不可用")
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return ShellLoad(ok = false, message = "服务暂时不可用")
    if (bytes.isEmpty()) return ShellLoad(ok = false, message = "服务暂时不可用")
    val kind = if (type.startsWith("image/")) "image" else "file"
    val ticket = remote.post(
        "/v1/chats/$conversationId/attachments/upload-url",
        remote.freshKey(),
        bearer,
        JSONObject().put("kind", kind).put("content_type", type).put("byte_size", bytes.size).toString(),
    )
    if (!ticket.ok || ticket.value.isNullOrEmpty()) return ShellLoad(ok = false, code = ticket.code, message = ticket.message)
    val json = JSONObject(ticket.value)
    val headers = json.optJSONObject("upload_headers")
    val map = mutableMapOf<String, String>()
    headers?.keys()?.forEach { name -> map[name] = headers.optString(name) }
    if (!remote.putBytes(json.optString("upload_url"), map, bytes)) return ShellLoad(ok = false, message = "服务暂时不可用")
    return remote.post(
        "/v1/chats/$conversationId/attachments",
        remote.freshKey(),
        bearer,
        JSONObject().put("attachment_id", json.optString("attachment_id")).toString(),
    ).let { attached ->
        if (attached.ok) ShellLoad(Unit, true) else ShellLoad(ok = false, code = attached.code, message = attached.message)
    }
}
