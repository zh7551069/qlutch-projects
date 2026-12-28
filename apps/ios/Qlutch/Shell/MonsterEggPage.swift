import SwiftUI

/// 今日蛋页面：对照产品附件英文参考。开蛋与孵出怪物不做。
struct MonsterEggPage: View {
    let remainingQuestions: Int
    let holdingEgg: Bool
    let onClose: () -> Void
    let onContinue: () -> Void

    private var paper: Color { QlutchDarkTheme.page(Color(red: 247/255, green: 247/255, blue: 248/255)) }
    private let ink = Color(red: 28/255, green: 31/255, blue: 51/255)
    private let muted = Color(red: 107/255, green: 114/255, blue: 128/255)

    var body: some View {
        GeometryReader { geo in
            let scale = min(min(geo.size.width, 430) / 390, 1.4)
            VStack(spacing: 0) {
                HStack {
                    Button(action: onClose) {
                        Text("×")
                            .font(qlutchFont("NotoSansSC-SemiBold", 22 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(ink))
                            .frame(width: 36 * scale, height: 36 * scale)
                            .background(QlutchDarkTheme.surface(Color(red: 232/255, green: 232/255, blue: 238/255)), in: Circle()).overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1))
                    }
                    .padding(.leading, 16 * scale)
                    Spacer()
                }
                .frame(height: 48 * scale)

                Spacer(minLength: 0)

                VStack(spacing: 0) {
                    if holdingEgg {
                        Text("You found a")
                            .font(qlutchFont("NotoSansSC-Medium", 16 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(ink))
                        Text("Monster egg")
                            .font(qlutchFont("NotoSansSC-Bold", 34 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(ink))
                            .padding(.top, 6 * scale)
                            .padding(.bottom, 28 * scale)
                    } else {
                        Text("Monster egg")
                            .font(qlutchFont("NotoSansSC-Bold", 34 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(ink))
                            .padding(.bottom, 28 * scale)
                    }

                    if let ui = UIImage(named: "dino-egg") ?? UIImage(contentsOfFile: Bundle.main.path(forResource: "dino-egg", ofType: "png") ?? "") {
                        Image(uiImage: ui)
                            .resizable()
                            .scaledToFit()
                            .frame(width: 168 * scale, height: 168 * scale)
                    } else {
                        Circle()
                            .fill(Color(red: 127/255, green: 212/255, blue: 200/255))
                            .frame(width: 168 * scale, height: 168 * scale)
                    }

                    HStack(alignment: .center, spacing: 12 * scale) {
                        ZStack(alignment: .topTrailing) {
                            Group {
                                if let ui = UIImage(named: "dino-egg") ?? UIImage(contentsOfFile: Bundle.main.path(forResource: "dino-egg", ofType: "png") ?? "") {
                                    Image(uiImage: ui).resizable().scaledToFit()
                                } else {
                                    Circle().fill(Color(red: 127/255, green: 212/255, blue: 200/255))
                                }
                            }
                            .frame(width: 48 * scale, height: 48 * scale)
                            .clipShape(Circle())
                            if holdingEgg {
                                Circle()
                                    .fill(Color(red: 34/255, green: 197/255, blue: 94/255))
                                    .frame(width: 10 * scale, height: 10 * scale)
                            }
                        }
                        VStack(alignment: .leading, spacing: 4 * scale) {
                            Text("Keep going!")
                                .font(qlutchFont("NotoSansSC-Bold", 17 * scale))
                                .foregroundStyle(QlutchDarkTheme.ink(ink))
                            Text(holdingEgg
                                  ? "Answer \(max(0, remainingQuestions)) more questions to hatch your egg!"
                                  : "Answer questions to find your egg!")
                                .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                                .foregroundStyle(QlutchDarkTheme.muted(muted))
                                .fixedSize(horizontal: false, vertical: true)
                        }
                        Spacer(minLength: 0)
                    }
                    .padding(16 * scale)
                    .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 18 * scale))
                    .overlay(RoundedRectangle(cornerRadius: 18 * scale).stroke(QlutchDarkTheme.border(Color(red: 232/255, green: 232/255, blue: 238/255)), lineWidth: 1))
                    .shadow(color: .black.opacity(0.06), radius: 8 * scale, y: 4 * scale)
                    .padding(.top, 28 * scale)
                    .padding(.horizontal, 24 * scale)
                }

                Spacer(minLength: 0)

                ActionButton(type: .Primary, label: "Continue", scale: scale, heightPx: 50, action: onContinue)
                    .padding(.horizontal, 24 * scale)
                    .padding(.bottom, 16 * scale)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(paper.ignoresSafeArea())
        }
    }
}
