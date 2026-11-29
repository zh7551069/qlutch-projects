import {
  ConversationItem,
  FriendPkItem,
  FriendsRecentItem,
  HomeSnapshot,
  KnowledgePackSummary,
  OnlineChallengeItem,
  StudyContinueItem
} from '../generated/QlutchClient'

export class ContinueCard {
  title: string = ''
  activity: string = ''
  percent: number = 0
  state: string = ''
  image: string = ''
}

export class InviteCard {
  name: string = ''
  title: string = ''
  fill: number = 0
  avatar: string = ''
}

export class PkCard {
  name: string = ''
  title: string = ''
  avatar: string = ''
}

export class RecentCard {
  title: string = ''
  name: string = ''
  avatar: string = ''
}

export class PackCard {
  title: string = ''
  points: string = ''
  mapReady: boolean = false
  image: string = ''
}

export class TalkCard {
  title: string = ''
  whenLabel: string = ''
  image: string = ''
}

@Observed
export class HomePresentation {
  origin: string = 'unavailable'
  banner: string = ''
  coins: string = '占位'
  practice: string = '占位'
  friends: string = '占位'
  continues: Array<ContinueCard> = []
  continueEmpty: string = ''
  showOnline: boolean = false
  invites: Array<InviteCard> = []
  pk: Array<PkCard> = []
  pkEmpty: string = ''
  recent: Array<RecentCard> = []
  recentEmpty: string = ''
  recentSeeAll: boolean = false
  packs: Array<PackCard> = []
  packsEmpty: string = ''
  talks: Array<TalkCard> = []
  talksEmpty: string = ''
  talksSeeAll: boolean = false
  continueOffset: number = 0
  drawer: boolean = false
  userLabel: string = '当前用户'
  frameId: string = 'unavailable'
}

export class HomeArt {
  static readonly coin: string = '82df80522c20b06fd7988e3da2e4c2ec4d78f139'
  static readonly character: string = 'fee2c25673144a8c1bc2932d290a132de415697c'
  static readonly lettering: string = 'f11531856037986e6a614d743e06c457965813d9'
  static readonly crystalQuantum: string = '97641af6a8dd95a41dd81cdee52837f8d46b1225'
  static readonly crystalVocab: string = 'f1eed52a46d70ccba7077bea639c23d90cbaf277'
  static readonly avatarAnan: string = 'f6e3537bc60f2c3496ebba88a5c7294ee1bdc27a'
  static readonly joystick: string = '7dd9771bb137758099adc74ad2c5accc148c7ce8'
  static readonly avatarLin: string = '462e1707b824012d5a551e5295da2c21475360a9'
  static readonly avatarZhou: string = '8ba9bd54ced9c250776c8d22fedc215cf13d8231'
  static readonly pack: string = 'eb337d8e347cf13157181645938a8b3f4affba08'
  static readonly chat: string = '81e5b41a6107990cdf25f88f3132f891cb630b8f'
  static readonly tabHome: string = '1cbe315c9ad18d4b4b48eb45ebabb3f41d01b90a'
  static readonly tabPractice: string = '014eb2025aafe9adf122ce75b292de0fe966130e'
  static readonly tabPk: string = '6a573e2bfae477d986b3cb18a5c54b29fa96cbdc'
  static readonly tabFriends: string = '81e5b41a6107990cdf25f88f3132f891cb630b8f'
  static readonly tabMe: string = '0439dfd9f8b0a8991894aea6a213f010515d6eee'
  static readonly wordmark: string = '7866c0fdad9eb55d70e77d4196b111c998fb6d18'
}

export class HomeRules {
  static readonly placeholder: string = '占位'
  static readonly bannerUnavailable: string = '占位：首页接口不可用，这些数字不是账户结算'
  static readonly bannerBridge: string = '稿面对照，不是账户结算'
  static readonly emptyContinue: string = '还没有进行中的练习'
  static readonly emptyPk: string = '还没有好友，邀请后就可以一起 PK'
  static readonly emptyRecent: string = '好友还没有最近练习'
  static readonly emptyPacks: string = '还没有知识包，先导入一份教材'
  static readonly emptyTalks: string = '还没有对话'
  static readonly titleOnline: string = '线上挑战'
  static readonly titlePk: string = '向好友发起 PK'
  static readonly ctaPreview: string = '接受邀约'
  static readonly fillDefault: number = 232.7 / 358
  static readonly fillMid: number = 179 / 358

  static inviteFill(remainingSeconds: number): number {
    const left = remainingSeconds < 0 ? 0 : remainingSeconds
    const ratio = 1 - left / 10
    if (ratio < 0) {
      return 0
    }
    if (ratio > 1) {
      return 1
    }
    return ratio
  }

  static inviteVisible(remainingSeconds: number, expiresAt: string, serverTime: string): boolean {
    if (remainingSeconds <= 0) {
      return false
    }
    const expires = Date.parse(expiresAt)
    const server = Date.parse(serverTime)
    if (Number.isNaN(expires) || Number.isNaN(server)) {
      return true
    }
    return expires > server
  }

  static floatOffset(elapsedMs: number): number {
    const t = (elapsedMs % 4000) / 4000
    return -20 * (0.5 - 0.5 * Math.cos(2 * Math.PI * t))
  }

  static crystalColor(state: string, percent: number): string {
    let resolved = state
    if (resolved !== 'unlearned' && resolved !== 'dusty' && resolved !== 'half_cleared' && resolved !== 'mastered') {
      if (percent <= 0) {
        resolved = 'unlearned'
      } else if (percent < 40) {
        resolved = 'dusty'
      } else if (percent < 100) {
        resolved = 'half_cleared'
      } else {
        resolved = 'mastered'
      }
    }
    if (resolved === 'dusty') {
      return '#8E84B8'
    }
    if (resolved === 'half_cleared') {
      return '#6C5CE7'
    }
    if (resolved === 'mastered') {
      return '#00BFA6'
    }
    return ''
  }

  static unavailable(): HomePresentation {
    const view = new HomePresentation()
    view.origin = 'unavailable'
    view.banner = HomeRules.bannerUnavailable
    view.coins = HomeRules.placeholder
    view.practice = HomeRules.placeholder
    view.friends = HomeRules.placeholder
    view.continueEmpty = HomeRules.emptyContinue
    view.pkEmpty = HomeRules.emptyPk
    view.recentEmpty = HomeRules.emptyRecent
    view.recentSeeAll = true
    view.packsEmpty = HomeRules.emptyPacks
    view.talksEmpty = HomeRules.emptyTalks
    view.talksSeeAll = true
    view.userLabel = '当前用户'
    view.frameId = 'unavailable'
    return view
  }

  static fromSnapshot(snapshot: HomeSnapshot): HomePresentation {
    const view = new HomePresentation()
    view.origin = 'server'
    view.banner = ''
    view.coins = `${snapshot.wallet.coins}`
    view.practice = `还可练 ${snapshot.practice.remaining_today}`
    view.friends = `${snapshot.social.friend_count} 好友`
    view.continues = HomeRules.continueCards(snapshot)
    view.continueEmpty = view.continues.length === 0 ? HomeRules.emptyContinue : ''
    view.invites = HomeRules.inviteCards(snapshot)
    view.showOnline = view.invites.length > 0
    view.pk = HomeRules.pkCards(snapshot)
    view.pkEmpty = view.pk.length === 0 ? HomeRules.emptyPk : ''
    view.recent = HomeRules.recentCards(snapshot)
    view.recentEmpty = view.recent.length === 0 ? HomeRules.emptyRecent : ''
    view.recentSeeAll = view.recent.length === 0
    view.packs = HomeRules.packCards(snapshot)
    view.packsEmpty = view.packs.length === 0 ? HomeRules.emptyPacks : ''
    view.talks = HomeRules.talkCards(snapshot)
    view.talksEmpty = view.talks.length === 0 ? HomeRules.emptyTalks : ''
    view.talksSeeAll = view.talks.length === 0
    view.userLabel = '当前用户'
    view.frameId = 'server'
    return view
  }

  static bridgeFrames(): Array<HomePresentation> {
    const populated = HomeRules.populated('default', HomeRules.fillDefault, true, 0)
    const empty = HomeRules.unavailable()
    empty.origin = 'bridge'
    empty.banner = HomeRules.bannerBridge
    empty.coins = '1280'
    empty.practice = '还可练 3'
    empty.friends = '0 好友'
    empty.frameId = 'empty'
    const sidebar = HomeRules.populated('sidebar', HomeRules.fillDefault, true, 0)
    sidebar.drawer = true
    sidebar.userLabel = '小树'
    const mid = HomeRules.populated('invite-50', HomeRules.fillMid, true, 0)
    const full = HomeRules.populated('invite-100', 1, true, 0)
    const gone = HomeRules.populated('invite-gone', HomeRules.fillDefault, false, 0)
    const shifted = HomeRules.populated('continue-second', HomeRules.fillDefault, true, 198)
    const frames: Array<HomePresentation> = []
    frames.push(populated)
    frames.push(empty)
    frames.push(sidebar)
    frames.push(mid)
    frames.push(full)
    frames.push(gone)
    frames.push(shifted)
    return frames
  }

  private static populated(id: string, fill: number, showOnline: boolean, shift: number): HomePresentation {
    const view = new HomePresentation()
    view.origin = 'bridge'
    view.banner = HomeRules.bannerBridge
    view.coins = '1280'
    view.practice = '还可练 3'
    view.friends = '1 好友'
    const first = new ContinueCard()
    first.title = '量子力学入门'
    first.activity = '练习 · 力学'
    first.percent = 55
    first.state = 'half_cleared'
    first.image = HomeArt.crystalQuantum
    const second = new ContinueCard()
    second.title = '英语词汇'
    second.activity = '练习 · 词汇'
    second.percent = 20
    second.state = 'dusty'
    second.image = HomeArt.crystalVocab
    view.continues = [first, second]
    view.showOnline = showOnline
    if (showOnline) {
      view.invites = [HomeRules.sampleInvite(fill)]
    }
    const lin = new PkCard()
    lin.name = '小林'
    lin.title = '英语词汇'
    lin.avatar = HomeArt.avatarLin
    const zhou = new PkCard()
    zhou.name = '小周'
    zhou.title = '量子力学入门'
    zhou.avatar = HomeArt.avatarZhou
    view.pk = [lin, zhou]
    const recent = new RecentCard()
    recent.title = '碳水化合物与脂质'
    recent.name = '小周'
    recent.avatar = HomeArt.avatarZhou
    view.recent = [recent]
    const pack = new PackCard()
    pack.title = '量子力学入门'
    pack.points = '18 考点'
    pack.mapReady = true
    pack.image = HomeArt.pack
    view.packs = [pack]
    const talk = new TalkCard()
    talk.title = '讲解「量子力学入门」'
    talk.whenLabel = '2天前'
    talk.image = HomeArt.chat
    view.talks = [talk]
    view.continueOffset = shift
    view.userLabel = '小树'
    view.frameId = id
    return view
  }

  private static sampleInvite(fill: number): InviteCard {
    const card = new InviteCard()
    card.name = '阿南'
    card.title = '金字塔原理'
    card.fill = fill
    card.avatar = HomeArt.avatarAnan
    return card
  }

  private static continueCards(snapshot: HomeSnapshot): Array<ContinueCard> {
    const cards: Array<ContinueCard> = []
    snapshot.study_continue.items.forEach((item: StudyContinueItem) => {
      const card = new ContinueCard()
      card.title = item.title
      card.activity = item.activity_label
      card.percent = item.progress_percent
      card.state = item.crystal_state
      card.image = HomeArt.crystalQuantum
      cards.push(card)
    })
    return cards
  }

  private static inviteCards(snapshot: HomeSnapshot): Array<InviteCard> {
    const cards: Array<InviteCard> = []
    snapshot.online_challenges.items.forEach((item: OnlineChallengeItem) => {
      if (HomeRules.inviteVisible(item.remaining_seconds, item.expires_at, snapshot.server_time)) {
        const card = new InviteCard()
        card.name = item.initiator.display_name
        card.title = item.title
        card.fill = HomeRules.inviteFill(item.remaining_seconds)
        card.avatar = HomeArt.avatarAnan
        cards.push(card)
      }
    })
    return cards
  }

  private static pkCards(snapshot: HomeSnapshot): Array<PkCard> {
    const cards: Array<PkCard> = []
    snapshot.friend_pk.items.forEach((item: FriendPkItem) => {
      const card = new PkCard()
      card.name = item.peer.display_name
      card.title = item.title
      card.avatar = HomeArt.avatarLin
      cards.push(card)
    })
    return cards
  }

  private static recentCards(snapshot: HomeSnapshot): Array<RecentCard> {
    const cards: Array<RecentCard> = []
    snapshot.friends_recent.items.forEach((item: FriendsRecentItem) => {
      const card = new RecentCard()
      card.title = item.title
      card.name = item.peer.display_name
      card.avatar = HomeArt.avatarZhou
      cards.push(card)
    })
    return cards
  }

  private static packCards(snapshot: HomeSnapshot): Array<PackCard> {
    const cards: Array<PackCard> = []
    snapshot.knowledge_packs.items.forEach((item: KnowledgePackSummary) => {
      const card = new PackCard()
      card.title = item.title.length === 0 ? '未命名知识包' : item.title
      card.points = `${item.exam_point_count} 考点`
      card.mapReady = item.map_ready
      card.image = HomeArt.pack
      cards.push(card)
    })
    return cards
  }

  private static talkCards(snapshot: HomeSnapshot): Array<TalkCard> {
    const cards: Array<TalkCard> = []
    snapshot.conversations.items.forEach((item: ConversationItem) => {
      const card = new TalkCard()
      card.title = item.title
      card.whenLabel = HomeRules.relativeLabel(item.last_activity_at, snapshot.server_time)
      card.image = HomeArt.chat
      cards.push(card)
    })
    return cards
  }

  private static relativeLabel(lastIso: string, nowIso: string): string {
    const last = Date.parse(lastIso)
    const now = Date.parse(nowIso)
    if (Number.isNaN(last) || Number.isNaN(now)) {
      return '时间待定'
    }
    const seconds = Math.max(0, Math.floor((now - last) / 1000))
    if (seconds < 60) {
      return '刚刚'
    }
    if (seconds < 3600) {
      return `${Math.floor(seconds / 60)}分钟前`
    }
    if (seconds < 86400) {
      return `${Math.floor(seconds / 3600)}小时前`
    }
    return `${Math.floor(seconds / 86400)}天前`
  }
}
