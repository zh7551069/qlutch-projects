import SwiftUI

/// Live 首页首屏（账号金币等）返回前的骨架屏：按真实区块顺序与高度占位，
/// 避免进入 Live tab 时资源芯片数字突然跳出来。
struct LiveHomeSkeleton: View {
    var body: some View {
        ZStack(alignment: .top) {
            ShellTone.page.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 16) {
                    chipRow
                    mainCard
                    challengeCard
                    recommendBlock
                    boardBlock
                    studyBlock
                    leagueRow
                    feedBlock
                }
                .padding(.bottom, 130)
            }
            // 顶部资源芯片固定在顶部（真实页同款渐变底）。
            chipRow
                .frame(maxWidth: .infinity)
                .padding(.bottom, 10)
                .background(
                    LinearGradient(colors: [ShellTone.page, ShellTone.page.opacity(0)], startPoint: .top, endPoint: .bottom)
                )
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        }
    }

    private var chipRow: some View {
        HStack(spacing: 8) {
            Spacer(minLength: 0)
            SkeletonBlock(cornerRadius: 17).frame(width: 70, height: 34)
            SkeletonBlock(cornerRadius: 17).frame(width: 84, height: 34)
            SkeletonBlock(cornerRadius: 17).frame(width: 62, height: 34)
            SkeletonBlock(cornerRadius: 17).frame(width: 72, height: 34)
        }
        .padding(.horizontal, 16)
        .padding(.top, 8)
    }

    private var mainCard: some View {
        VStack(spacing: 12) {
            HStack {
                SkeletonBlock(cornerRadius: 6).frame(width: 142, height: 24)
                Spacer()
                SkeletonBlock(cornerRadius: 15).frame(width: 66, height: 30)
            }
            HStack(spacing: 18) {
                SkeletonBlock(cornerRadius: 44).frame(width: 88, height: 88)
                SkeletonBlock(cornerRadius: 6).frame(width: 28, height: 20)
                SkeletonBlock(cornerRadius: 44).frame(width: 88, height: 88)
            }
            SkeletonBlock(cornerRadius: 6).frame(width: 150, height: 14)
            SkeletonBlock(cornerRadius: 26).frame(height: 52).frame(maxWidth: .infinity)
        }
        .padding(16)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .padding(.horizontal, 16)
    }

    private var challengeCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            SkeletonBlock(cornerRadius: 6).frame(width: 84, height: 18)
            SkeletonBlock(cornerRadius: 24).frame(height: 139).frame(maxWidth: .infinity)
        }
        .padding(.horizontal, 16)
    }

    private var recommendBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                SkeletonBlock(cornerRadius: 6).frame(width: 84, height: 18)
                Spacer()
                SkeletonBlock(cornerRadius: 5).frame(width: 56, height: 14)
            }
            .padding(.horizontal, 16)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(0..<2, id: \.self) { _ in
                        VStack(alignment: .leading, spacing: 13) {
                            HStack(spacing: 12) {
                                SkeletonBlock(cornerRadius: 24).frame(width: 48, height: 48)
                                VStack(alignment: .leading, spacing: 6) {
                                    SkeletonBlock(cornerRadius: 5).frame(width: 72, height: 15)
                                    SkeletonBlock(cornerRadius: 5).frame(width: 56, height: 12)
                                }
                                Spacer(minLength: 0)
                            }
                            SkeletonBlock(cornerRadius: 17.5).frame(height: 35).frame(maxWidth: .infinity)
                        }
                        .padding(.leading, 14)
                        .padding(.trailing, 14)
                        .padding(.top, 13)
                        .padding(.bottom, 14)
                        .frame(width: 200)
                        .background(QlutchDarkTheme.surface(Color.white))
                        .clipShape(RoundedRectangle(cornerRadius: 20))
                    }
                }
                .padding(.horizontal, 16)
            }
        }
    }

    private var boardBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                SkeletonBlock(cornerRadius: 6).frame(width: 110, height: 18)
                Spacer()
                SkeletonBlock(cornerRadius: 6).frame(width: 28, height: 18)
                SkeletonBlock(cornerRadius: 6).frame(width: 28, height: 18)
            }
            ForEach(0..<4, id: \.self) { _ in
                HStack(spacing: 10) {
                    SkeletonBlock(cornerRadius: 20).frame(width: 40, height: 40)
                    SkeletonBlock(cornerRadius: 5).frame(width: 84, height: 14)
                    Spacer(minLength: 0)
                    SkeletonBlock(cornerRadius: 12).frame(width: 56, height: 24)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 10)
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(RoundedRectangle(cornerRadius: 16))
                .padding(.vertical, 4)
            }
            Spacer().frame(height: 8)
            SkeletonBlock(cornerRadius: 26).frame(height: 52).frame(maxWidth: .infinity)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 2)
    }

    private var studyBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                SkeletonBlock(cornerRadius: 6).frame(width: 110, height: 18)
                Spacer()
                SkeletonBlock(cornerRadius: 20).frame(width: 40, height: 40)
            }
            SkeletonBlock(cornerRadius: 20).frame(height: 196).frame(maxWidth: .infinity)
            SkeletonBlock(cornerRadius: 16).frame(height: 68).frame(maxWidth: .infinity)
        }
        .padding(.horizontal, 16)
    }

    private var leagueRow: some View {
        SkeletonBlock(cornerRadius: 20)
            .frame(height: 72)
            .padding(.horizontal, 16)
            .padding(.vertical, 2)
    }

    private var feedBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            SkeletonBlock(cornerRadius: 6).frame(width: 44, height: 18)
            ForEach(0..<2, id: \.self) { _ in
                SkeletonBlock(cornerRadius: 20).frame(height: 152).frame(maxWidth: .infinity)
            }
        }
        .padding(.horizontal, 16)
    }
}

/// 知识包首页列表骨架：标题栏与页签保持真实可切，仅把请求返回前的列表区换成占位。
struct PackHomeSkeleton: View {
    let mineTab: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if mineTab {
                ForEach(0..<5, id: \.self) { _ in
                    HStack(spacing: 14) {
                        SkeletonBlock(cornerRadius: 3).frame(width: 6, height: 46)
                        VStack(alignment: .leading, spacing: 8) {
                            SkeletonBlock(cornerRadius: 6).frame(width: 170, height: 16)
                            SkeletonBlock(cornerRadius: 5).frame(width: 104, height: 12)
                        }
                        Spacer(minLength: 0)
                        SkeletonBlock(cornerRadius: 14).frame(width: 28, height: 28)
                    }
                    .padding(.horizontal, 14)
                    .frame(height: 78)
                    .background(QlutchDarkTheme.surface(Color.white))
                    .clipShape(RoundedRectangle(cornerRadius: 24))
                    .padding(.horizontal, 16)
                    .padding(.vertical, 5)
                }
            } else {
                HStack(spacing: 8) {
                    SkeletonBlock(cornerRadius: 17).frame(width: 78, height: 34)
                    SkeletonBlock(cornerRadius: 17).frame(width: 78, height: 34)
                    SkeletonBlock(cornerRadius: 17).frame(width: 78, height: 34)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
                ForEach(0..<4, id: \.self) { _ in
                    HStack(spacing: 14) {
                        SkeletonBlock(cornerRadius: 3).frame(width: 6, height: 46)
                        VStack(alignment: .leading, spacing: 8) {
                            SkeletonBlock(cornerRadius: 6).frame(width: 160, height: 16)
                            SkeletonBlock(cornerRadius: 5).frame(width: 96, height: 12)
                        }
                        Spacer(minLength: 0)
                        SkeletonBlock(cornerRadius: 12).frame(width: 56, height: 24)
                    }
                    .padding(.horizontal, 14)
                    .frame(height: 94)
                    .background(QlutchDarkTheme.surface(Color.white))
                    .clipShape(RoundedRectangle(cornerRadius: 20))
                    .padding(.horizontal, 16)
                    .padding(.vertical, 5)
                }
            }
        }
    }
}

/// 我的首页头部（头像行 + 操作行）骨架；固定顶栏与页签保持真实。
struct MeHeaderSkeleton: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .center, spacing: 0) {
                SkeletonBlock(cornerRadius: 48.3).frame(width: 96.6, height: 96.6)
                VStack(alignment: .leading, spacing: 6) {
                    SkeletonBlock(cornerRadius: 5).frame(width: 104, height: 14)
                    SkeletonBlock(cornerRadius: 5).frame(width: 136, height: 15)
                }
                .padding(.leading, 16.8)
                Spacer(minLength: 0)
            }
            .padding(.leading, 16)
            .padding(.top, 13.5)

            HStack(spacing: 8.4) {
                SkeletonBlock(cornerRadius: 22).frame(width: 114, height: 44)
                SkeletonBlock(cornerRadius: 20).frame(width: 40, height: 40)
                SkeletonBlock(cornerRadius: 20).frame(width: 40, height: 40)
            }
            .padding(.leading, 16)
            .padding(.top, 16)
        }
    }
}

/// 我的首页页签内容（动态 tab 默认布局：邀请卡 / 好友 / 排行榜 / 可能认识的人）。
struct MeTabSkeleton: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 18)
            VStack(alignment: .leading, spacing: 0) {
                SkeletonBlock(cornerRadius: 22).frame(height: 175).frame(maxWidth: .infinity)
                Spacer().frame(height: 18)
                sectionTitle(width: 84, trailing: true)
                Spacer().frame(height: 8.67)
                SkeletonBlock(cornerRadius: 20).frame(width: 168, height: 139)
                Spacer().frame(height: 18)
                sectionTitle(width: 64, trailing: false)
                Spacer().frame(height: 8.67)
                SkeletonBlock(cornerRadius: 18).frame(height: 181).frame(maxWidth: .infinity)
                Spacer().frame(height: 18)
                sectionTitle(width: 110, trailing: true)
                Spacer().frame(height: 8.67)
                HStack(spacing: 10) {
                    SkeletonBlock(cornerRadius: 20).frame(height: 139).frame(maxWidth: .infinity)
                    SkeletonBlock(cornerRadius: 20).frame(height: 139).frame(maxWidth: .infinity)
                }
                Spacer().frame(height: 18)
                sectionTitle(width: 110, trailing: false)
                Spacer().frame(height: 8.67)
                HStack(spacing: 12) {
                    ForEach(0..<2, id: \.self) { _ in
                        VStack(alignment: .leading, spacing: 8) {
                            SkeletonBlock(cornerRadius: 5).frame(width: 86, height: 15)
                            SkeletonBlock(cornerRadius: 5).frame(width: 58, height: 12)
                        }
                        .padding(14)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(height: 132, alignment: .topLeading)
                        .background(QlutchDarkTheme.surface(Color.white))
                        .clipShape(RoundedRectangle(cornerRadius: 18))
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
        }
    }

    private func sectionTitle(width: CGFloat, trailing: Bool) -> some View {
        HStack {
            SkeletonBlock(cornerRadius: 6).frame(width: width, height: 20)
            Spacer()
            if trailing {
                SkeletonBlock(cornerRadius: 5).frame(width: 56, height: 14)
            }
        }
        .frame(height: 24)
    }
}
