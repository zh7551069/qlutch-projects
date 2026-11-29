import { getHealth } from '../generated/QlutchClient'
import { API_BASE_URL } from '../config/ApiConfig'
import { font, SafeAreaEdge, SafeAreaType } from '@kit.ArkUI'
import { SplashView } from '../splash/SplashView'
import { WelcomeView } from '../welcome/WelcomeView'
import { FlowHost, NavBus } from '../flow/FlowHost'
import { FlowLogic } from '../flow/FlowLogic'
import { HomeArt } from '../home/HomeRules'
import { BridgeTab, HomePage } from '../home/HomeScreen'

@Entry
@Component
struct Index {
  @State current: number = 0
  @State homeDrawer: boolean = false
  @State health: string = '尚未检查'
  @State phase: string = 'splash'
  @State purpose: string = FlowLogic.purposeRegister
  @State accessToken: string = ''
  private fontsReady: boolean = false

  aboutToAppear(): void {
    if (!this.fontsReady) {
      font.registerFont({ familyName: 'NotoSansSC-Regular', familySrc: $rawfile('fonts/noto_sans_sc_regular.ttf') })
      font.registerFont({ familyName: 'NotoSansSC-Medium', familySrc: $rawfile('fonts/noto_sans_sc_medium.ttf') })
      font.registerFont({ familyName: 'NotoSansSC-SemiBold', familySrc: $rawfile('fonts/noto_sans_sc_semibold.ttf') })
      font.registerFont({ familyName: 'NotoSansSC-ExtraBold', familySrc: $rawfile('fonts/noto_sans_sc_extrabold.ttf') })
      this.fontsReady = true
    }
    getHealth(API_BASE_URL).then((result) => {
      this.health = `${result.statusCode} ${result.body.status}`
    }).catch(() => {
      this.health = '不可达'
    })
  }

  onBackPress(): boolean {
    if (this.phase === 'splash') {
      this.phase = 'welcome'
      return true
    }
    if (this.phase === 'flow') {
      return NavBus.back()
    }
    return false
  }

  @Builder
  pageBody(title: string) {
    Column() {
      Text(title)
        .fontSize(32)
      Text('占位')
        .fontSize(16)
        .fontColor('#6b645c')
      Text(`指向 ${API_BASE_URL}`)
        .fontSize(14)
        .fontFamily('monospace')
      Text(`探针 ${this.health}`)
        .fontSize(14)
        .fontFamily('monospace')
      Text('这里没有进度，也没有业务数据。')
        .fontSize(14)
        .fontColor('#6b645c')
    }
    .width('100%')
    .height('100%')
    .alignItems(HorizontalAlign.Start)
    .padding(24)
  }

  @Builder
  shell() {
    Stack({ alignContent: Alignment.Bottom }) {
      if (this.current === 0) {
        HomePage({
          accessToken: this.accessToken,
          onDrawerChange: (open: boolean): void => {
            this.homeDrawer = open
          }
        })
      } else if (this.current === 1) {
        this.pageBody('做题')
      } else if (this.current === 2) {
        this.pageBody('PK')
      } else if (this.current === 3) {
        this.pageBody('好友')
      } else {
        this.pageBody('我的')
      }
      if (!this.homeDrawer) {
        this.tabFooter()
      }
    }
    .width('100%')
    .height('100%')
    .backgroundColor('#F2F5F7')
    .clip(false)
    .expandSafeArea([SafeAreaType.SYSTEM], [SafeAreaEdge.BOTTOM])
  }

  @Builder
  tabFooter() {
    Stack({ alignContent: Alignment.TopStart }) {
      Column()
        .width(358)
        .height(68)
        .borderRadius(34)
        .backgroundColor('#FFFFFF')
        .shadow({ radius: 20, color: 'rgba(15, 23, 42, 0.08)', offsetX: 0, offsetY: 6 })
        .position({ x: 0, y: 18 })
      BridgeTab({
        title: '首页',
        art: HomeArt.tabHome,
        selected: this.current === 0,
        kind: 0,
        onPick: (): void => { this.current = 0 }
      }).position({ x: 24, y: 18 })
      BridgeTab({
        title: '做题',
        art: HomeArt.tabPractice,
        selected: this.current === 1,
        kind: 1,
        onPick: (): void => { this.current = 1 }
      }).position({ x: 84, y: 18 })
      BridgeTab({
        title: 'PK',
        art: HomeArt.tabPk,
        selected: this.current === 2,
        kind: 2,
        onPick: (): void => { this.current = 2 }
      }).position({ x: 144, y: -2 })
      BridgeTab({
        title: '好友',
        art: HomeArt.tabFriends,
        selected: this.current === 3,
        kind: 3,
        onPick: (): void => { this.current = 3 }
      }).position({ x: 238, y: 18 })
      BridgeTab({
        title: '我的',
        art: HomeArt.tabMe,
        selected: this.current === 4,
        kind: 4,
        onPick: (): void => { this.current = 4 }
      }).position({ x: 298, y: 18 })
    }
    .width(358)
    .height(102)
    .clip(false)
  }

  build() {
    if (this.phase === 'splash') {
      SplashView({ onDone: () => { this.phase = 'welcome' } })
    } else if (this.phase === 'welcome') {
      WelcomeView({
        onStart: () => {
          this.purpose = FlowLogic.purposeRegister
          this.phase = 'flow'
        },
        onExisting: () => {
          this.purpose = FlowLogic.purposeLogin
          this.phase = 'flow'
        }
      })
    } else if (this.phase === 'flow') {
      FlowHost({
        purpose: this.purpose,
        onHome: (token: string) => {
          this.accessToken = token
          this.phase = 'home'
        },
        onLeave: () => { this.phase = 'welcome' }
      })
    } else {
      this.shell()
    }
  }
}
