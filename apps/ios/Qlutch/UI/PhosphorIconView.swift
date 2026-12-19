import SwiftUI

struct PhosphorIconView: View {
    var icon: PhosphorIcon
    var tint: Color = .primary

    var body: some View {
        Canvas { ctx, size in
            let side = min(size.width, size.height)
            let scale = side / PhosphorRegular.view
            var path = phosphorOutline(PhosphorRegular.spec(icon), sx: scale, sy: scale)
            let dx = (size.width - side) / 2
            let dy = (size.height - side) / 2
            path = path.applying(CGAffineTransform(translationX: dx, y: dy))
            ctx.fill(path, with: .color(tint))
        }
    }
}
