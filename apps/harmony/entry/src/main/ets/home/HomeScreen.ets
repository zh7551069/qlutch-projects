import { getHome, GetHomeResult } from '../generated/QlutchClient'
import { API_BASE_URL } from '../config/ApiConfig'
import {
  ContinueCard,
  HomeArt,
  HomePresentation,
  HomeRules,
  InviteCard,
  PackCard,
  PkCard,
  RecentCard,
  TalkCard
} from './HomeRules'

@Component
export struct HomePage {
  accessToken: string = ''
  onDrawerChange: (open: boolean) => void = (_open: boolean): void => {}
  @State live: HomePresentation = HomeRules.unavailable()
  @State preview: number = -1
  @State @Watch('publishDrawer') drawer: boolean = false
  @State notice: string = ''
  @State floatY: number = 0
  private frames: Array<HomePresentation> = HomeRules.bridgeFrames()
  private floatTimer: number = -1
  private continueScroller: Scroller = new Scroller()

  aboutToAppear(): void {
    const started = Date.now()
    this.floatTimer = setInterval(() => {
      this.floatY = HomeRules.floatOffset(Date.now() - started)
    }, 32)
    this.load()
  }

  aboutToDisappear(): void {
    if (this.floatTimer >= 0) {
      clearInterval(this.floatTimer)
    }
    this.onDrawerChange(false)
  }

  private publishDrawer(): void {
    this.onDrawerChange(this.drawer)
  }

  private current(): HomePresentation {
    if (this.preview >= 0 && this.preview < this.frames.length) {
      return this.frames[this.preview]
    }
    return this.live
  }

  private load(): void {
    if (this.accessToken.length === 0) {
      this.live = HomeRules.unavailable()
      return
    }
    getHome(API_BASE_URL, '', this.accessToken).then((result: GetHomeResult) => {
      if (result.statusCode === 200) {
        this.live = HomeRules.fromSnapshot(result.body)
      } else {
        this.live = HomeRules.unavailable()
      }
    }).catch(() => {
      this.live = HomeRules.unavailable()
    })
  }

  @Builder
  art(name: string, w: number, h: number) {
    if (name === HomeArt.coin) {
      Image($rawfile('home/82df80522c20b06fd7988e3da2e4c2ec4d78f139.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.character) {
      Image($rawfile('home/fee2c25673144a8c1bc2932d290a132de415697c.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.lettering) {
      Image($rawfile('home/f11531856037986e6a614d743e06c457965813d9.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.crystalQuantum) {
      Image($rawfile('home/97641af6a8dd95a41dd81cdee52837f8d46b1225.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.crystalVocab) {
      Image($rawfile('home/f1eed52a46d70ccba7077bea639c23d90cbaf277.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.avatarAnan) {
      Image($rawfile('home/f6e3537bc60f2c3496ebba88a5c7294ee1bdc27a.png')).width(w).height(h).objectFit(ImageFit.Cover).borderRadius(h / 2)
    } else if (name === HomeArt.joystick) {
      Image($rawfile('home/7dd9771bb137758099adc74ad2c5accc148c7ce8.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.avatarLin) {
      Image($rawfile('home/462e1707b824012d5a551e5295da2c21475360a9.png')).width(w).height(h).objectFit(ImageFit.Cover).borderRadius(h / 2)
    } else if (name === HomeArt.avatarZhou) {
      Image($rawfile('home/8ba9bd54ced9c250776c8d22fedc215cf13d8231.png')).width(w).height(h).objectFit(ImageFit.Cover).borderRadius(h / 2)
    } else if (name === HomeArt.pack) {
      Image($rawfile('home/eb337d8e347cf13157181645938a8b3f4affba08.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.chat || name === HomeArt.tabFriends) {
      Image($rawfile('home/81e5b41a6107990cdf25f88f3132f891cb630b8f.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.tabHome) {
      Image($rawfile('home/1cbe315c9ad18d4b4b48eb45ebabb3f41d01b90a.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.tabPractice) {
      Image($rawfile('home/014eb2025aafe9adf122ce75b292de0fe966130e.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.tabPk) {
      Image($rawfile('home/6a573e2bfae477d986b3cb18a5c54b29fa96cbdc.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else if (name === HomeArt.tabMe) {
      Image($rawfile('home/0439dfd9f8b0a8991894aea6a213f010515d6eee.png')).width(w).height(h).objectFit(ImageFit.Cover).borderRadius(h / 2)
    } else if (name === HomeArt.wordmark) {
      Image($rawfile('home/7866c0fdad9eb55d70e77d4196b111c998fb6d18.png')).width(w).height(h).objectFit(ImageFit.Contain)
    } else {
      Column().width(w).height(h).backgroundColor('#EEE9FE').borderRadius(8)
    }
  }

  @Builder
  chip(image: string, label: string) {
    Row({ space: 6 }) {
      if (image.length > 0) {
        this.art(image, 18, 18)
      } else {
        Column().width(18).height(18).borderRadius(9).backgroundColor('#EEE9FE')
      }
      Text(label).fontSize(13).fontWeight(FontWeight.Medium).fontColor('#0F172A')
    }
    .padding({ left: 12, right: 12, top: 8, bottom: 8 })
    .backgroundColor('#FFFFFF')
    .borderRadius(25)
  }

  @Builder
  crystal(card: ContinueCard) {
    Stack() {
      Circle().width(48).height(48).fill(Color.Transparent).stroke('#F1F5F9').strokeWidth(6)
      if (card.percent > 0 && HomeRules.crystalColor(card.state, card.percent).length > 0) {
        Progress({ value: card.percent, total: 100, type: ProgressType.Ring })
          .width(48)
          .height(48)
          .color(HomeRules.crystalColor(card.state, card.percent))
          .style({ strokeWidth: 6 })
      }
      this.art(card.image, 28, 28)
    }
    .width(48)
    .height(48)
  }

  @Builder
  continueCard(card: ContinueCard) {
    Row({ space: 12 }) {
      this.crystal(card)
      Column({ space: 4 }) {
        Text(card.title).fontSize(14).fontWeight(FontWeight.Medium).fontColor('#0F172A')
        if (card.activity.length > 0) {
          Text(card.activity).fontSize(12).fontColor('#7C848F')
        }
      }
      .alignItems(HorizontalAlign.Start)
    }
    .width(280)
    .height(80)
    .padding({ left: 12, right: 12 })
    .backgroundColor('#FFFFFF')
    .borderRadius(22)
  }

  @Builder
  inviteCard(card: InviteCard) {
    Column() {
      Column({ space: 12 }) {
        Text('邀请挑战')
          .fontSize(12)
          .fontWeight(FontWeight.Bold)
          .fontColor('#FFFFFF')
          .padding({ left: 12, right: 12, top: 4, bottom: 4 })
          .backgroundColor('#7C38E8')
          .borderRadius(13)
        Row({ space: 12 }) {
          this.art(card.avatar, 48, 48)
          Column({ space: 4 }) {
            Text(card.name).fontSize(16).fontWeight(FontWeight.Bold).fontColor('#0F172A')
            Text(card.title).fontSize(14).fontColor('#64748B')
          }
          .alignItems(HorizontalAlign.Start)
        }
        .width('100%')
        Row({ space: 8 }) {
          this.art(HomeArt.joystick, 40, 40)
          Text(HomeRules.ctaPreview).fontSize(16).fontWeight(FontWeight.Bold).fontColor('#0F172A')
        }
        .width('100%')
        .height(48)
        .justifyContent(FlexAlign.Center)
        .borderRadius(24)
        .border({ width: 1, color: '#E1E8F0' })
        .onClick(() => {
          this.notice = '接受邀约只留入口，应战不在本包'
        })
      }
      .width('100%')
      .padding({ left: 16, right: 16, top: 12 })
      .alignItems(HorizontalAlign.Start)
      Row() {
        Row().width(`${Math.round(card.fill * 100)}%`).height(8).backgroundColor('#6C5CE7')
      }
      .width('100%')
      .height(8)
      .backgroundColor('#EEE9FE')
      .margin({ top: 12 })
    }
    .width('100%')
    .backgroundColor('#FFFFFF')
    .borderRadius(22)
    .clip(true)
  }

  @Builder
  pkCard(card: PkCard) {
    Column({ space: 14 }) {
      Row({ space: 12 }) {
        this.art(card.avatar, 48, 48)
        Column() {
          Text(card.name).fontSize(15).fontWeight(FontWeight.Medium).fontColor('#0F172A')
          Text(card.title).fontSize(13).fontColor('#7C848F')
        }
        .alignItems(HorizontalAlign.Start)
      }
      .width('100%')
      Row({ space: 8 }) {
        Text('开始')
          .fontSize(13)
          .fontWeight(FontWeight.Medium)
          .fontColor('#0F172A')
          .padding({ left: 16, right: 16, top: 8, bottom: 8 })
          .backgroundColor('#F2F5F7')
          .borderRadius(18)
          .onClick(() => {
            this.notice = '开始只留入口，对局页不在本包'
          })
        Text('挥').width(36).height(36).textAlign(TextAlign.Center).borderRadius(18).border({ width: 1, color: '#E1E8F0' }).onClick(() => {
          this.notice = '挥手只留入口'
        })
        Text('话').width(36).height(36).textAlign(TextAlign.Center).borderRadius(18).border({ width: 1, color: '#E1E8F0' }).onClick(() => {
          this.notice = '对话只留入口'
        })
      }
    }
    .width(300)
    .padding(16)
    .backgroundColor('#FFFFFF')
    .borderRadius(22)
    .alignItems(HorizontalAlign.Start)
  }

  @Builder
  sectionTitle(title: string, seeAll: boolean) {
    Row() {
      Text(title).fontSize(16).fontWeight(FontWeight.Bold).fontColor('#0F172A')
      Blank()
      if (seeAll) {
        Text('查看全部').fontSize(14).fontColor('#7C848F').onClick(() => {
          this.notice = '查看全部只留入口，落地页不在本包'
        })
      }
    }
    .width('100%')
  }

  @Builder
  sidebar(view: HomePresentation) {
    Row() {
      Column({ space: 8 }) {
        this.art(HomeArt.wordmark, 126, 32)
        this.sideRow('邀请好友', '把 Qlutch 推荐给同学或同事', '邀请好友只留入口，分享链路不在本包')
        this.sideRow('设置', '', '设置入口已留，设置页不在本包')
        Text('历史').fontSize(16).fontWeight(FontWeight.Bold).fontColor('#0F172A').margin({ top: 8 })
        this.sideRow('错题复习', '逐步讲解', '错题复习入口已留')
        this.sideRow('最近对话', '对话', '最近对话入口已留')
        Blank()
        Row({ space: 8 }) {
          this.art(HomeArt.tabMe, 48, 48)
          Text(view.userLabel).fontSize(14).fontWeight(FontWeight.Medium).fontColor('#0F172A')
        }
        .padding({ left: 10, right: 14, top: 8, bottom: 8 })
        .borderRadius(25)
        .border({ width: 1, color: '#E1E8F0' })
      }
      .width(300)
      .height('100%')
      .padding({ left: 20, right: 16, top: 20, bottom: 20 })
      .backgroundColor('#FFFFFF')
      .alignItems(HorizontalAlign.Start)
      Column()
        .layoutWeight(1)
        .height('100%')
        .backgroundColor('#660F172A')
        .onClick(() => {
          this.drawer = false
        })
    }
    .width('100%')
    .height('100%')
  }

  @Builder
  sideRow(title: string, subtitle: string, note: string) {
    Column() {
      Text(title).fontSize(14).fontWeight(FontWeight.Medium).fontColor('#0F172A')
      if (subtitle.length > 0) {
        Text(subtitle).fontSize(12).fontColor('#7C848F')
      }
    }
    .width('100%')
    .alignItems(HorizontalAlign.Start)
    .padding({ top: 10, bottom: 10 })
    .onClick(() => {
      this.notice = note
      this.drawer = false
    })
  }

  build() {
    Stack() {
      Scroll() {
        Column({ space: 20 }) {
          if (this.current().banner.length > 0) {
            Text(this.current().banner).fontSize(12).fontWeight(FontWeight.Medium).fontColor('#6C5CE7').width('100%')
            Row({ space: 12 }) {
              Text('稿面对照').fontSize(13).fontColor('#0F172A').onClick(() => {
                const next = this.preview < 0 ? 0 : (this.preview + 1) % this.frames.length
                this.preview = next
                this.drawer = this.frames[next].drawer
                this.continueScroller.scrollTo({ xOffset: this.frames[next].continueOffset, yOffset: 0 })
              })
              if (this.current().origin === 'bridge') {
                Text('回到首页数据').fontSize(13).fontColor('#7C848F').onClick(() => {
                  this.preview = -1
                  this.drawer = false
                })
              }
            }
            .width('100%')
          } else {
            Text('稿面对照').fontSize(12).fontColor('#7C848F').onClick(() => {
              this.preview = 0
              this.drawer = this.frames[0].drawer
            })
          }
          Row() {
            Text('≡').width(40).height(40).textAlign(TextAlign.Center).borderRadius(20).backgroundColor('#FFFFFF').onClick(() => {
              this.drawer = true
            })
            Blank()
            Row({ space: 8 }) {
              this.chip(HomeArt.coin, this.current().coins)
              this.chip('', this.current().practice)
              this.chip('', this.current().friends)
            }
          }
          .width('100%')
          Stack({ alignContent: Alignment.TopStart }) {
            Column() {
              this.art(HomeArt.character, 150, 146)
            }
            .position({ x: 26, y: 31 + this.floatY })
            Column() {
              this.art(HomeArt.lettering, 139, 46)
            }
            .position({ x: 201, y: 80 })
          }
          .width('100%')
          .height(201)
          Row({ space: 8 }) {
            Text('+').width(40).height(40).textAlign(TextAlign.Center).borderRadius(20).backgroundColor('#FFFFFF').fontSize(20).onClick(() => {
              this.notice = '导入入口已留，不重做首包流程'
            })
            Text('我想学…')
              .layoutWeight(1)
              .height(50)
              .padding({ left: 16 })
              .borderRadius(25)
              .backgroundColor('#FFFFFF')
              .fontSize(15)
              .fontColor('#7C848F')
              .onClick(() => {
                this.notice = '我想学入口已留，搜索结果页不在本包'
              })
          }
          .width('100%')
          Row({ space: 8 }) {
            Text('文件').layoutWeight(1).height(44).textAlign(TextAlign.Center).borderRadius(25).backgroundColor('#FFFFFF').onClick(() => {
              this.notice = '导入入口已留，不重做首包流程'
            })
            Text('照片').layoutWeight(1).height(44).textAlign(TextAlign.Center).borderRadius(25).backgroundColor('#FFFFFF').onClick(() => {
              this.notice = '导入入口已留，不重做首包流程'
            })
            Text('更多').layoutWeight(1).height(44).textAlign(TextAlign.Center).borderRadius(25).backgroundColor('#FFFFFF').onClick(() => {
              this.notice = '导入入口已留，不重做首包流程'
            })
          }
          .width('100%')
          this.sectionTitle('接着练', true)
          if (this.current().continueEmpty.length > 0) {
            Text(this.current().continueEmpty).fontSize(14).fontColor('#7C848F').width('100%')
          } else {
            Scroll(this.continueScroller) {
              Row({ space: 12 }) {
                ForEach(this.current().continues, (card: ContinueCard) => {
                  this.continueCard(card)
                }, (card: ContinueCard) => `${card.title}-${card.activity}`)
              }
            }
            .scrollable(ScrollDirection.Horizontal)
            .scrollBar(BarState.Off)
            .width('100%')
            .height(80)
          }
          if (this.current().showOnline) {
            Text(HomeRules.titleOnline).fontSize(16).fontWeight(FontWeight.Bold).fontColor('#0F172A').width('100%')
            ForEach(this.current().invites, (card: InviteCard) => {
              this.inviteCard(card)
            }, (card: InviteCard) => `${card.name}-${card.title}`)
          }
          this.sectionTitle(HomeRules.titlePk, true)
          if (this.current().pkEmpty.length > 0) {
            Text(this.current().pkEmpty).fontSize(14).fontColor('#7C848F').width('100%')
          } else {
            Scroll() {
              Row({ space: 12 }) {
                ForEach(this.current().pk, (card: PkCard) => {
                  this.pkCard(card)
                }, (card: PkCard) => `${card.name}-${card.title}`)
              }
            }
            .scrollable(ScrollDirection.Horizontal)
            .scrollBar(BarState.Off)
            .width('100%')
          }
          this.sectionTitle('好友最近在练', this.current().recentSeeAll)
          if (this.current().recentEmpty.length > 0) {
            Text(this.current().recentEmpty).fontSize(14).fontColor('#7C848F').width('100%')
          } else {
            Scroll() {
              Row({ space: 12 }) {
                ForEach(this.current().recent, (card: RecentCard) => {
                  Column({ space: 8 }) {
                    Text(card.title).fontSize(14).fontWeight(FontWeight.Medium).fontColor('#0F172A')
                    Row({ space: 8 }) {
                      this.art(card.avatar, 28, 28)
                      Text(card.name).fontSize(12).fontColor('#64748B')
                    }
                  }
                  .width(180)
                  .padding(14)
                  .backgroundColor('#FFFFFF')
                  .borderRadius(22)
                  .alignItems(HorizontalAlign.Start)
                }, (card: RecentCard) => `${card.title}-${card.name}`)
              }
            }
            .scrollable(ScrollDirection.Horizontal)
            .scrollBar(BarState.Off)
            .width('100%')
          }
          Row() {
            Text('我的知识包').fontSize(16).fontWeight(FontWeight.Bold).fontColor('#0F172A')
            Blank()
            Text('+').fontSize(20).fontColor('#0F172A').onClick(() => {
              this.notice = '导入入口已留，不重做首包流程'
            })
          }
          .width('100%')
          if (this.current().packsEmpty.length > 0) {
            Text(this.current().packsEmpty).fontSize(14).fontColor('#7C848F').width('100%')
          } else {
            ForEach(this.current().packs, (card: PackCard) => {
              Row({ space: 8 }) {
                this.art(card.image, 36, 36)
                Column() {
                  Text(card.title).fontSize(14).fontWeight(FontWeight.Medium).fontColor('#0F172A')
                  Text(card.points).fontSize(12).fontColor('#7C848F')
                }
                .alignItems(HorizontalAlign.Start)
                .layoutWeight(1)
              }
              .width('100%')
              .padding(14)
              .backgroundColor('#FFFFFF')
              .borderRadius(22)
              .onClick(() => {
                this.notice = card.mapReady ? '地图出口已留，地图页不在本包' : '这份知识包还不能进地图'
              })
            }, (card: PackCard) => card.title)
          }
          this.sectionTitle('最近对话', this.current().talksSeeAll)
          if (this.current().talksEmpty.length > 0) {
            Text(this.current().talksEmpty).fontSize(14).fontColor('#7C848F').width('100%')
          } else {
            ForEach(this.current().talks, (card: TalkCard) => {
              Row({ space: 8 }) {
                this.art(card.image, 40, 40)
                Column() {
                  Text(card.title).fontSize(14).fontWeight(FontWeight.Medium).fontColor('#0F172A')
                  Text(card.whenLabel).fontSize(12).fontColor('#7C848F')
                }
                .alignItems(HorizontalAlign.Start)
              }
              .width('100%')
              .padding(14)
              .backgroundColor('#FFFFFF')
              .borderRadius(22)
              .onClick(() => {
                this.notice = '对话入口已留，讲题页不在本包'
              })
            }, (card: TalkCard) => card.title)
          }
          if (this.notice.length > 0) {
            Text(this.notice).fontSize(12).fontColor('#64748B').width('100%')
          }
        }
        .width('100%')
        .padding({ left: 16, right: 16, top: 16, bottom: this.drawer ? 16 : 190 })
        .alignItems(HorizontalAlign.Start)
      }
      .width('100%')
      .height('100%')
      .scrollable(ScrollDirection.Vertical)
      .align(Alignment.TopStart)
      .backgroundColor('#F2F5F7')
      if (!this.drawer) {
        this.dock()
      }
      if (this.drawer) {
        this.sidebar(this.current())
      }
    }
    .width('100%')
    .height('100%')
    .clip(false)
  }

  @Builder
  dock() {
    Stack({ alignContent: Alignment.TopStart }) {
      Row() {
        Text('搜索知识包')
          .fontSize(14)
          .fontWeight(FontWeight.Medium)
          .fontColor('#0F172A')
          .padding({ left: 18, right: 18, top: 12, bottom: 12 })
          .backgroundColor('#FFFFFF')
          .borderRadius(25)
          .onClick(() => {
            this.notice = '搜索入口已留，结果页不在本包'
          })
      }
      .width('100%')
      .justifyContent(FlexAlign.Center)
      .padding({ right: 72 })
      .margin({ top: 8 })
      Text('PK')
        .width(56)
        .height(56)
        .textAlign(TextAlign.Center)
        .borderRadius(28)
        .backgroundColor('#0F172A')
        .fontColor('#FFFFFF')
        .fontWeight(FontWeight.Bold)
        .margin({ right: 16 })
        .align(Alignment.TopEnd)
        .onClick(() => {
          this.notice = '对局入口已留，对局页不在本包'
        })
    }
    .width('100%')
    .height(56)
    .margin({ bottom: 114 })
    .align(Alignment.Bottom)
  }
}

@Component
export struct BridgeTab {
  title: string = ''
  art: string = ''
  selected: boolean = false
  kind: number = 0
  onPick: () => void = (): void => {}

  build() {
    Stack({ alignContent: Alignment.TopStart }) {
      if (this.kind === 0) {
        Image($rawfile('home/1cbe315c9ad18d4b4b48eb45ebabb3f41d01b90a.png'))
          .width(47.67)
          .height(47.67)
          .objectFit(ImageFit.Contain)
          .position({ x: -5.83, y: 10.67 })
      } else if (this.kind === 1) {
        Image($rawfile('home/014eb2025aafe9adf122ce75b292de0fe966130e.png'))
          .width(59.33)
          .height(59.33)
          .objectFit(ImageFit.Contain)
          .position({ x: -11.67, y: 5 })
      } else if (this.kind === 2) {
        Stack() {
          Image($rawfile('home/6a573e2bfae477d986b3cb18a5c54b29fa96cbdc.png'))
            .width(62)
            .height(62)
            .objectFit(ImageFit.Contain)
        }
        .width(70)
        .height(70)
        .borderRadius(35)
        .backgroundColor('#FFFFFF')
        .shadow({ radius: 10, color: 'rgba(15, 23, 42, 0.08)', offsetX: 0, offsetY: 2 })
        .clip(false)
      } else if (this.kind === 3) {
        Image($rawfile('home/81e5b41a6107990cdf25f88f3132f891cb630b8f.png'))
          .width(58.67)
          .height(58.67)
          .objectFit(ImageFit.Contain)
          .position({ x: -11.33, y: 5.67 })
      } else {
        Image($rawfile('home/0439dfd9f8b0a8991894aea6a213f010515d6eee.png'))
          .width(36)
          .height(36)
          .objectFit(ImageFit.Cover)
          .borderRadius(18)
          .clip(true)
          .position({ x: 0, y: 16 })
      }
      if (this.selected) {
        Column()
          .width(16)
          .height(3)
          .borderRadius(1.5)
          .backgroundColor('#6C5CE7')
          .position({ x: this.kind === 2 ? 27 : 10, y: this.kind === 2 ? 74 : 54 })
      }
    }
    .width(this.kind === 2 ? 70 : 36)
    .height(this.kind === 2 ? 88 : 68)
    .clip(false)
    .onClick(() => {
      this.onPick()
    })
    .accessibilityText(this.title)
    .id(this.art)
  }
}

@Component
export struct HomeTabIcon {
  name: string = ''
  build() {
    if (this.name === HomeArt.tabHome) {
      Image($rawfile('home/1cbe315c9ad18d4b4b48eb45ebabb3f41d01b90a.png')).width(28).height(28).objectFit(ImageFit.Contain)
    } else if (this.name === HomeArt.tabPractice) {
      Image($rawfile('home/014eb2025aafe9adf122ce75b292de0fe966130e.png')).width(28).height(28).objectFit(ImageFit.Contain)
    } else if (this.name === HomeArt.tabPk) {
      Image($rawfile('home/6a573e2bfae477d986b3cb18a5c54b29fa96cbdc.png')).width(28).height(28).objectFit(ImageFit.Contain)
    } else if (this.name === HomeArt.tabFriends) {
      Image($rawfile('home/81e5b41a6107990cdf25f88f3132f891cb630b8f.png')).width(28).height(28).objectFit(ImageFit.Contain)
    } else {
      Image($rawfile('home/0439dfd9f8b0a8991894aea6a213f010515d6eee.png')).width(28).height(28).objectFit(ImageFit.Cover)
    }
  }
}
