export class PhoneFieldEdit {
  digits: string = ''
  text: string = ''
  cursor: number = 0
}

export class FlowPlace {
  route: string = 'auth'
  step: number = 1
}

export class RegionChoice {
  name: string = ''
  code: string = ''
}

export class LanguageChoice {
  label: string = ''
  locale: string = ''
}

export class AvatarChoice {
  label: string = ''
  slug: string = ''
}

export class QuestionStep {
  stepId: string = ''
  index: number = 1
  title: string = ''
  choices: string[] = []
  finishLabel: string = ''
}

export class FlowLogic {
  static readonly readingLoopMillis: number = 2000
  static readonly jobAccepted: string = 'accepted'
  static readonly jobRunning: string = 'running'
  static readonly jobMapReady: string = 'map_ready'
  static readonly jobFailedRetryable: string = 'failed_retryable'
  static readonly jobFailedTerminal: string = 'failed_terminal'
  /** A4-O2 is still open. This poll interval is an implementation default, not a locked product number. */
  static readonly jobPollIntervalMillis: number = 3000
  static readonly waitMeterHold: number = 99
  static readonly waitMeterTrack: number = 248
  /** Nav / Progress 8. Nickname is 1, the local avatar page is 2, then the six questions. */
  static readonly profileSteps: number = 8
  static readonly zooFaceCount: number = 10
  static readonly regionMainland: string = '+86'
  static readonly regionHongKong: string = '+852'
  static readonly localeHans: string = 'zh-Hans'
  static readonly localeHant: string = 'zh-Hant'
  static readonly purposeRegister: string = 'register'
  static readonly purposeLogin: string = 'login'
  static readonly nextOnboarding: string = 'NEED_ONBOARDING'
  static readonly nextFirstPack: string = 'NEED_FIRST_PACK'
  static readonly nextHome: string = 'READY_HOME'
  static readonly toastClosed: string = '功能尚未开放'
  static readonly waitTitle: string = '正在挖掘知识点'
  static readonly waitCaption: string = '生成知识地图需要一点时间，完成后才会进入首页'
  static readonly waitFootnote: string = '请先在这一页等完，不能提前进入首页'
  static readonly waitFailTitle: string = '挖掘没有完成'
  static readonly waitFailRetryable: string = '地图暂时没有生成，可以用同一份材料再试一次'
  static readonly waitFailTerminal: string = '这份材料已经无法读取，请重新上传'

  static regions(): RegionChoice[] {
    const mainland = new RegionChoice()
    mainland.name = '中国大陆'
    mainland.code = FlowLogic.regionMainland
    const hongKong = new RegionChoice()
    hongKong.name = '香港'
    hongKong.code = FlowLogic.regionHongKong
    return [mainland, hongKong]
  }

  static languages(): LanguageChoice[] {
    const hans = new LanguageChoice()
    hans.label = '简体中文'
    hans.locale = FlowLogic.localeHans
    const hant = new LanguageChoice()
    hant.label = '繁体中文'
    hant.locale = FlowLogic.localeHant
    return [hans, hant]
  }

  static questions(): QuestionStep[] {
    return [
      FlowLogic.step('nickname', 1, '先给自己起个昵称', [], ''),
      FlowLogic.step('age', 2, '你多大啦？', ['18 岁以下', '18–25 岁', '26–35 岁', '35 岁以上'], ''),
      FlowLogic.step('study_or_work', 3, '现在是学生还是在职？', ['在校学生', '在职备考', '自由职业', '待业备考'], ''),
      FlowLogic.step('identity', 4, '你的身份是？', ['本科生', '研究生', '上班族', '其他'], ''),
      FlowLogic.step('how_to_address', 5, '怎么称呼你？', ['叫我同学', '叫我老师', '直接开始吧', '随便'], ''),
      FlowLogic.step('exam_track', 6, '备考方向是？', ['自考专升本', '考研', '公考', '职业资格'], ''),
      FlowLogic.step('daily_time', 7, '每天能投入多久？', ['15 分钟', '30 分钟', '1 小时', '越多越好'], '建档完成，上传第一份材料')
    ]
  }

  /** On-screen name for one zoo face. The written answer is avatarSlug of this label. */
  static zooFaceLabel(index: number): string {
    const choices = FlowLogic.avatarChoices()
    const safe = index < 0 ? 0 : (index >= choices.length ? choices.length - 1 : index)
    return choices[safe].label
  }

  /** Continue stays off until the person swipes or taps. There is no stored default face. */
  static avatarContinueEnabled(chosen: boolean): boolean {
    return chosen
  }

  /** Nickname stays 1/8. Avatar occupies 2/8, so each later question moves one step right. */
  static profileProgress(questionIndex: number): number {
    if (questionIndex <= 1) {
      return 1
    }
    const shifted = questionIndex + 1
    return shifted > FlowLogic.profileSteps ? FlowLogic.profileSteps : shifted
  }

  static question(index: number): QuestionStep {
    const all = FlowLogic.questions()
    for (let i = 0; i < all.length; i++) {
      if (all[i].index === index) {
        return all[i]
      }
    }
    return all[0]
  }

  static newIdempotencyKey(): string {
    return `${Date.now()}-${Math.floor(Math.random() * 1_000_000_000)}`
  }

  static phoneDigits(raw: string): string {
    let out = ''
    for (let i = 0; i < raw.length; i++) {
      const ch = raw.charAt(i)
      if (ch >= '0' && ch <= '9') {
        out += ch
      }
    }
    return out
  }

  static formatPhone(region: string, digits: string): string {
    const body = FlowLogic.phoneDigits(digits)
    if (region === FlowLogic.regionMainland) {
      return FlowLogic.formatMainlandPhone(body)
    }
    let out = ''
    for (let i = 0; i < body.length; i++) {
      if (i > 0 && i % 4 === 0) {
        out += ' '
      }
      out += body.charAt(i)
    }
    return out
  }

  /** +86 stays 3-4-4 for the whole entry, matching the 138 0013 8000 placeholder. */
  private static formatMainlandPhone(digits: string): string {
    if (digits.length <= 3) {
      return digits
    }
    if (digits.length <= 7) {
      return `${digits.substring(0, 3)} ${digits.substring(3)}`
    }
    return `${digits.substring(0, 3)} ${digits.substring(3, 7)} ${digits.substring(7)}`
  }

  static digitsBeforeCursor(text: string, cursor: number): number {
    const end = cursor < 0 ? 0 : (cursor > text.length ? text.length : cursor)
    let count = 0
    for (let i = 0; i < end; i++) {
      const ch = text.charAt(i)
      if (ch >= '0' && ch <= '9') {
        count += 1
      }
    }
    return count
  }

  /** Offset in formatted sitting just after digitCount digits. The full count lands after the last digit. */
  static phoneCursor(formatted: string, digitCount: number): number {
    if (digitCount <= 0) {
      return 0
    }
    let seen = 0
    for (let i = 0; i < formatted.length; i++) {
      const ch = formatted.charAt(i)
      if (ch >= '0' && ch <= '9') {
        seen += 1
        if (seen === digitCount) {
          return i + 1
        }
      }
    }
    return formatted.length
  }

  static editPhoneField(region: string, proposedText: string, proposedCursor: number): PhoneFieldEdit {
    const digits = FlowLogic.phoneDigits(proposedText)
    const text = FlowLogic.formatPhone(region, digits)
    const edit = new PhoneFieldEdit()
    edit.digits = digits
    edit.text = text
    edit.cursor = FlowLogic.phoneCursor(text, FlowLogic.digitsBeforeCursor(proposedText, proposedCursor))
    return edit
  }

  /** Caret in after after one contiguous insert, delete, or replace of before. */
  static cursorAfterReplacement(before: string, after: string): number {
    let prefix = 0
    const shared = before.length < after.length ? before.length : after.length
    while (prefix < shared && before.charAt(prefix) === after.charAt(prefix)) {
      prefix += 1
    }
    let suffix = 0
    while (suffix < before.length - prefix && suffix < after.length - prefix &&
      before.charAt(before.length - 1 - suffix) === after.charAt(after.length - 1 - suffix)) {
      suffix += 1
    }
    return after.length - suffix
  }

  static otpContinueEnabled(code: string): boolean {
    return code.length === 6 && FlowLogic.phoneDigits(code).length === 6
  }

  static phoneContinueEnabled(digits: string): boolean {
    return digits.length > 0 && digits.length <= 32
  }

  static nicknameContinueEnabled(nickname: string): boolean {
    const trimmed = nickname.trim()
    return trimmed.length > 0 && trimmed.length <= 32
  }

  static notesContinueEnabled(notes: string): boolean {
    return notes.trim().length > 0
  }

  static waitReleasesHome(status: string): boolean {
    return status === FlowLogic.jobMapReady
  }

  static waitAllowsRetry(status: string, retryable: boolean): boolean {
    return status === FlowLogic.jobFailedRetryable && retryable
  }

  static waitFailed(status: string): boolean {
    return status === FlowLogic.jobFailedRetryable || status === FlowLogic.jobFailedTerminal
  }

  static isRawJobStatus(value: string): boolean {
    return value === FlowLogic.jobAccepted || value === FlowLogic.jobRunning || value === FlowLogic.jobMapReady ||
      value === FlowLogic.jobFailedRetryable || value === FlowLogic.jobFailedTerminal
  }

  /** Paste, upload, and the other source pages must not render a job status enum. */
  static sourcePageError(raw: string): string {
    return FlowLogic.isRawJobStatus(raw.trim()) ? '' : raw
  }

  /** Sentence shown on the wait page after a failed job. Uses failure_message when present. Never the status enum. */
  static waitFailureMessage(status: string, failureMessage: string): string {
    const message = failureMessage.trim()
    if (message.length > 0 && !FlowLogic.isRawJobStatus(message)) {
      return message
    }
    if (status === FlowLogic.jobFailedRetryable) {
      return FlowLogic.waitFailRetryable
    }
    if (status === FlowLogic.jobFailedTerminal) {
      return FlowLogic.waitFailTerminal
    }
    return ''
  }

  static waitMeterFraction(): number {
    return FlowLogic.waitMeterHold / FlowLogic.waitMeterTrack
  }

  static placeAfterSession(nextStep: string, permissionsSeen: boolean): string {
    if (nextStep === FlowLogic.nextOnboarding) {
      return 'nickname'
    }
    if (nextStep === FlowLogic.nextFirstPack) {
      return permissionsSeen ? 'pack' : 'permissionsContacts'
    }
    if (nextStep === FlowLogic.nextHome) {
      return 'home'
    }
    return 'nickname'
  }

  static avatarChoices(): AvatarChoice[] {
    return [
      FlowLogic.avatar('狮子', 'lion'),
      FlowLogic.avatar('老虎', 'tiger'),
      FlowLogic.avatar('熊猫', 'panda'),
      FlowLogic.avatar('大象', 'elephant'),
      FlowLogic.avatar('长颈鹿', 'giraffe'),
      FlowLogic.avatar('斑马', 'zebra'),
      FlowLogic.avatar('企鹅', 'penguin'),
      FlowLogic.avatar('猴子', 'monkey'),
      FlowLogic.avatar('河马', 'hippo'),
      FlowLogic.avatar('火烈鸟', 'flamingo')
    ]
  }

  static avatarSlug(label: string): string {
    const all = FlowLogic.avatarChoices()
    for (let i = 0; i < all.length; i++) {
      if (all[i].label === label) {
        return all[i].slug
      }
    }
    return ''
  }

  static placeForOnboarding(stepId: string): FlowPlace {
    const place = new FlowPlace()
    if (stepId === 'avatar') {
      place.route = 'avatar'
      place.step = 2
      return place
    }
    const all = FlowLogic.questions()
    for (let i = 0; i < all.length; i++) {
      if (all[i].stepId === stepId) {
        place.step = all[i].index
        place.route = all[i].index === 1 ? 'nickname' : 'question'
        return place
      }
    }
    place.route = 'nickname'
    place.step = 1
    return place
  }

  static sentToLine(hint: string, region: string, digits: string): string {
    const target = hint.length > 0 ? hint : `${region} ${FlowLogic.formatPhone(region, digits)}`
    return `验证码已发送至 ${target}`
  }

  private static avatar(label: string, slug: string): AvatarChoice {
    const choice = new AvatarChoice()
    choice.label = label
    choice.slug = slug
    return choice
  }

  private static step(stepId: string, index: number, title: string, choices: string[], finish: string): QuestionStep {
    const step = new QuestionStep()
    step.stepId = stepId
    step.index = index
    step.title = title
    step.choices = choices
    step.finishLabel = finish
    return step
  }
}
