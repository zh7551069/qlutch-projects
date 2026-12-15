#!/usr/bin/env python3
"""Emit MeIcons.kt / MeIcons.swift from /tmp/me-figma/icons.json (produced by extract_icons.py).

Data model: each icon = a design box (w x h, e.g. 18x18) + parts whose path coordinates are
already baked into that box's coordinate space (uniform meet scale, stroke in box units, per-icon
normalized line weight; AppleLogo is clipped to its source viewBox + centered by extract_icons.py,
so no post-bake nudging lives here).
"""
import json, re, os

ROOT = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(ROOT, '..', '..'))
KT = os.path.join(REPO, 'apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeIcons.kt')
SW = os.path.join(REPO, 'apps/ios/Qlutch/Shell/MeIcons.swift')

ORDER = ['NavBack', 'CheckBadge', 'Gift', 'Contact', 'Help', 'Discord', 'LetterA', 'Speaker', 'MusicNote',
         'Vibrate', 'Moon', 'BellSlash', 'Broadcast', 'Info', 'Lock', 'SignOut',
         'Phone', 'Envelope', 'PlusIcon', 'AppleLogo', 'Ticket', 'WordmarkIcon', 'GradCap', 'Chevron',
         'RowArrow', 'CloseSmall', 'PlusTiny', 'FabPlus', 'Smile', 'Trash']


def fnum(v):
    return f'{v:.3f}'.rstrip('0').rstrip('.')


def main():
    spec = json.load(open('/tmp/me-figma/icons.json'))
    icons = [(name, spec[name]) for name in ORDER if name in spec]

    # ---------- Kotlin ----------
    kt = []
    kt.append('package cn.com.qlutch.app.shell\n')
    kt.append('/**')
    kt.append(' * 「我的」模块图标注册表。')
    kt.append(' *')
    kt.append(' * 数据由 figma-files/我的首页/extract_icons.py + emit_icons.py 生成：d 串取自 figma code/svgs')
    kt.append(' * 源文件（弧线已展开为三次曲线，仅 M/L/C/Z 绝对命令），每段按浏览器 <img> 的 SVG 渲染规则')
    kt.append(' * （preserveAspectRatio=xMidYMid meet）等比缩放并居中烘焙进图标画布（如 18×18）；同一图标内')
    kt.append(' * 所有描边 part 统一为主 part 线宽。AppleLogo 取 apple-img 的果身+叶子两层，按源 viewBox')
    kt.append(' * 裁切后在 16×16 内居中。Vibrate/Moon/BellSlash/Broadcast/Info/Lock/SignOut/Trash 8 个')
    kt.append(' * glyph 在 html 导出里被裁掉，用 Phosphor regular（256 网格，填充）补齐——18px 下等效')
    kt.append(' * 笔画 1.125px，比线性图标略细，属已知例外。绘制见 MeV2.kt 的 meIconDraw / MeIconMark。')
    kt.append(' */')
    kt.append('internal enum class MeIcon {')
    for i in range(0, len(icons), 9):
        kt.append('    ' + ', '.join(n for n, _ in icons[i:i + 9]) + ',')
    kt.append('}\n')
    kt.append('/** [w]/[h] 为图标设计框尺寸（如 18f×18f）；path 坐标已烘焙到 0..w / 0..h；stroke 为框内线宽。 */')
    kt.append('internal class MeIconPart(val fill: Boolean, val stroke: Float?, val path: String)')
    kt.append('internal class MeIconSpec(val w: Float, val h: Float, val parts: List<MeIconPart>)\n')
    kt.append('internal val meIconSpecs: Map<MeIcon, MeIconSpec> = mapOf(')
    for name, e in icons:
        kt.append(f'    MeIcon.{name} to MeIconSpec({fnum(e["w"])}f, {fnum(e["h"])}f, listOf(')
        for p in e['parts']:
            st = 'null' if p['stroke'] is None else fnum(p['stroke']) + 'f'
            fl = 'true' if p['fill'] else 'false'
            kt.append(f'        MeIconPart({fl}, {st}, "{p["path"]}"),')
        kt.append('    )),')
    kt.append(')\n')
    open(KT, 'w', encoding='utf-8').write('\n'.join(kt))

    # ---------- Swift ----------
    def sname(n):
        return n[0].lower() + n[1:]

    sw = []
    sw.append('import SwiftUI\n')
    sw.append('/// 「我的」模块图标注册表：由 figma-files/我的首页/extract_icons.py + emit_icons.py 生成。')
    sw.append('/// path 坐标按浏览器 <img> 的 SVG 渲染规则（meet 等比 + 居中）烘焙进图标画布（w×h，如 18×18）；')
    sw.append('/// 同一图标内描边 part 统一为主 part 线宽。AppleLogo 取果身+叶子两层，按源 viewBox 裁切后居中。')
    sw.append('/// Vibrate/Moon/BellSlash/Broadcast/Info/Lock/SignOut/Trash 为 Phosphor regular（256 网格填充）补齐，')
    sw.append('/// 18px 下等效笔画 1.125px，属已知例外。')
    sw.append('enum MeIcon {')
    cases = [sname(n) for n, _ in icons]
    for i in range(0, len(cases), 7):
        sw.append('    case ' + ', '.join(cases[i:i + 7]))
    sw.append('}\n')
    sw.append('struct MeIconPart {')
    sw.append('    let fill: Bool')
    sw.append('    let stroke: Double?')
    sw.append('    let path: String')
    sw.append('}\n')
    sw.append('struct MeIconSpec {')
    sw.append('    let w: Double')
    sw.append('    let h: Double')
    sw.append('    let parts: [MeIconPart]')
    sw.append('}\n')
    sw.append('let meIconSpecs: [MeIcon: MeIconSpec] = [')
    for name, e in icons:
        sw.append(f'    .{sname(name)}: MeIconSpec(w: {fnum(e["w"])}, h: {fnum(e["h"])}, parts: [')
        for p in e['parts']:
            st = 'nil' if p['stroke'] is None else fnum(p['stroke'])
            fl = 'true' if p['fill'] else 'false'
            sw.append(f'        MeIconPart(fill: {fl}, stroke: {st}, path: "{p["path"]}"),')
        sw.append('    ]),')
    sw.append(']')
    open(SW, 'w', encoding='utf-8').write('\n'.join(sw) + '\n')
    print('emitted', len(icons), 'icons')
    print('sizes:', ', '.join(f'{n}={e["w"]:g}x{e["h"]:g}' for n, e in icons))


if __name__ == '__main__':
    main()
