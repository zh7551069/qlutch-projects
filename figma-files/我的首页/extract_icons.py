#!/usr/bin/env python3
"""Extract figma svg path data **with container geometry** for the Me-module icon registry.

Why geometry matters: figma exports each glyph layer as its own tiny svg (own viewBox) that is
absolutely positioned inside an icon box (e.g. 18x18). Treating each part as a full-bleed icon
garbles multi-part glyphs and stretches small ones. This script reads the box rect and the
per-part rect from the figma html DOM, then bakes every part into the icon's box coordinate
space (so the runtime only sees: box w/h + normalized M/L/C/Z paths + stroke width in box units).

Baking follows how a browser renders <img src="*.svg"> at width/height 100% (default
preserveAspectRatio=xMidYMid meet): uniform k=min(w/vw, h/vh), glyph centered inside the rect,
stroke width scaled by the same k. Multi-part icons then normalize every stroked part to the
stroke of the largest-bbox main part so one icon has a single line weight.

Outputs /tmp/me-figma/icons.json:
  { "Name": {"w": 18, "h": 18, "parts": [{"fill": false, "stroke": 1.5, "path": "M ..."}]}, ... }
Also bakes the 动态卡 add-reaction glyph (PublicIcon.AddReaction) into a 24x24 box under
"AddReaction" so PublicLibrary can render it as a single normalized glyph.
"""
import re, json, math, os, sys, collections
from html.parser import HTMLParser

ROOT = os.path.dirname(os.path.abspath(__file__))
HOME_HTML = os.path.join(ROOT, 'code', 'index.html')
MOMENT_HTML = os.path.join(ROOT, '..', '动态卡', 'code', 'index.html')
OUT = '/tmp/me-figma/icons.json'

# semantic name -> list of svg hashes (order = figma layer order)
FIGMA_ICONS = {
    'NavBack': ['1h1f4sz'],
    'CheckBadge': ['rpsw5s'],
    'Gift': ['y43e0n', '1tt3z0f', 'ulxybb', '12p0h24', '6kosde'],
    'Contact': ['8d5d7e', '12lm78k', '1abdrg0'],
    'Help': ['19yw0ep', 't6vg9n', 'jydka2'],
    'Discord': ['khj2bh', '1xb8fql', 's1uhlt', '1xdbzdv'],
    'LetterA': ['12jl5nv', '1wque75', 'r4vmy9', '5292sh'],
    'Speaker': ['14sf4qc', '1t9avch', '8qimws'],
    'MusicNote': ['ugkuot', 'uta8u9', '1o2q440'],
    'Phone': ['h05p5u'],
    'Envelope': ['dd9uj6', '1n1l9g'],
    'PlusIcon': ['1pt9y4m', 'lm889m'],
    # apple-img 16x16 容器里是两层：qenhnt 果身 + mm4n9f 叶子（原映射漏了叶子）。
    'AppleLogo': ['qenhnt', 'mm4n9f'],
    'Ticket': ['30u3k5', '14vgu1a', '19az43', '1hc5jht', 'md4hzo'],
    'WordmarkIcon': ['64rxh', '1ijq1v', '1153uy8'],
    'GradCap': ['a2byt0', '1jyxxqd', '1tva2ry'],
    'Chevron': ['ft4gxt'],
    'Smile': ['71xw41', '136vf0u'],
    'RowArrow': ['15w65um'],
    'CloseSmall': ['1owprmd'],
    'PlusTiny': ['1v07wps'],
    'FabPlus': ['1mfrxxc'],
}

# 动态卡 add-reaction glyph (smiley arc + face/plus) – baked into a 24x24 box (the chip content box).
MOMENT_ADD_REACTION = ['1o0l39j', 'hicedd']

# Phosphor fallbacks (256 grid, regular) for glyphs the html export clipped.
PHOSPHOR_ICONS = {
    'Vibrate': 'vibrate',
    'Moon': 'moon',
    'BellSlash': 'bell-slash',
    'Broadcast': 'broadcast',
    'Info': 'info',
    'Lock': 'lock',
    'SignOut': 'sign-out',
    'Trash': 'trash',
}

# Layers whose source path paints outside its own svg viewBox: browsers clip the <img> svg to the
# viewport (viewBox mapped with meet), so clip to [0,vw]x[0,vh] before baking.
CLIP_TO_VIEWBOX = {'AppleLogo'}
# Icons whose baked union bbox is centered in the design box afterwards (AppleLogo's DOM rects sit
# flush-left: body left=0 w=14.6 in a 16x16 box, so its bbox center x=7.1 instead of 8.0).
CENTER_BBOX = {'AppleLogo'}

# (name, ref, distortion) rows recorded while baking, printed by print_self_check().
DISTORTIONS = []

TOKEN = re.compile(r'([MLCZAHVlczahv])|(-?\d*\.?\d+(?:e[-+]?\d+)?)', re.I)


def r(v):
    s = f'{v:.3f}'.rstrip('0').rstrip('.')
    return s if s and s != '-0' else '0'


def arc_to_cubic(x0, y0, rx, ry, phi, fa, fs, x, y):
    phi = math.radians(phi)
    dx2 = (x0 - x) / 2.0; dy2 = (y0 - y) / 2.0
    x1 = math.cos(phi) * dx2 + math.sin(phi) * dy2
    y1 = -math.sin(phi) * dx2 + math.cos(phi) * dy2
    rx, ry = abs(rx), abs(ry)
    if rx == 0 or ry == 0:
        return [(x, y, x, y, x, y)]
    lam = x1 ** 2 / rx ** 2 + y1 ** 2 / ry ** 2
    if lam > 1:
        s = math.sqrt(lam); rx *= s; ry *= s
    sign = -1 if fa == fs else 1
    num = rx ** 2 * ry ** 2 - rx ** 2 * y1 ** 2 - ry ** 2 * x1 ** 2
    den = rx ** 2 * y1 ** 2 + ry ** 2 * x1 ** 2
    if den == 0:
        return []
    co = sign * math.sqrt(max(0.0, num / den))
    cx_ = co * rx * y1 / ry
    cy_ = -co * ry * x1 / rx
    cx = math.cos(phi) * cx_ - math.sin(phi) * cy_ + (x0 + x) / 2.0
    cy = math.sin(phi) * cx_ + math.cos(phi) * cy_ + (y0 + y) / 2.0
    th1 = math.atan2((y1 - cy_) / ry, (x1 - cx_) / rx)
    th2 = math.atan2((-y1 - cy_) / ry, (-x1 - cx_) / rx)
    dth = th2 - th1
    if dth <= 0 and fs == 1: dth += 2 * math.pi
    if dth > 0 and fs == 0: dth -= 2 * math.pi
    segs = max(1, int(math.ceil(abs(dth) / (math.pi / 2))))
    d = dth / segs
    out = []
    for i in range(segs):
        t1 = th1 + i * d; t2 = t1 + d
        ct1, st1 = math.cos(t1), math.sin(t1)
        ct2, st2 = math.cos(t2), math.sin(t2)
        e = 4 / 3 * math.tan(d / 4)
        p1x = cx + rx * ct1; p1y = cy + ry * st1
        p2x = cx + rx * ct2; p2y = cy + ry * st2
        c1x = p1x - e * rx * st1; c1y = p1y + e * ry * ct1
        c2x = p2x + e * rx * st2; c2y = p2y - e * ry * ct2
        out.append((c1x, c1y, c2x, c2y, p2x, p2y))
    return out


def normalize(d):
    """Linearize to absolute M/L/C/Z with plain numeric args: [(cmd, [nums...]), ...] in svg units."""
    tokens = TOKEN.findall(d)
    cmd = None; nums = []; groups = []
    for t in tokens:
        if t[0]:
            if cmd is not None: groups.append((cmd, nums))
            cmd = t[0]; nums = []
        else:
            nums.append(float(t[1]))
    if cmd is not None: groups.append((cmd, nums))
    cnt = {'M': 2, 'L': 2, 'C': 6, 'H': 1, 'V': 1, 'A': 7, 'Z': 0}
    cx = cy = sx = sy = 0.0
    res = []
    for c, ns in groups:
        C = c.upper(); rel = c.islower()
        k = cnt[C]
        if k:
            for j in range(0, len(ns) - k + 1, k):
                p = ns[j:j + k]
                if C == 'M':
                    x, y = (cx + p[0], cy + p[1]) if rel else (p[0], p[1])
                    res.append(('M', [x, y])); cx, cy = x, y; sx, sy = x, y
                elif C == 'L':
                    x, y = (cx + p[0], cy + p[1]) if rel else (p[0], p[1])
                    res.append(('L', [x, y])); cx, cy = x, y
                elif C == 'C':
                    if rel:
                        vals = [cx + p[0], cy + p[1], cx + p[2], cy + p[3], cx + p[4], cy + p[5]]
                        cx += p[4]; cy += p[5]
                    else:
                        vals = p[:]; cx, cy = p[4], p[5]
                    res.append(('C', vals))
                elif C == 'H':
                    x = cx + p[0] if rel else p[0]
                    res.append(('L', [x, cy])); cx = x
                elif C == 'V':
                    y = cy + p[0] if rel else p[0]
                    res.append(('L', [cx, y])); cy = y
                elif C == 'A':
                    x, y = (cx + p[5], cy + p[6]) if rel else (p[5], p[6])
                    for (c1x, c1y, c2x, c2y, ex, ey) in arc_to_cubic(cx, cy, p[0], p[1], p[2], p[3], p[4], x, y):
                        res.append(('C', [c1x, c1y, c2x, c2y, ex, ey]))
                    cx, cy = x, y
        elif C == 'Z':
            res.append(('Z', [])); cx, cy = sx, sy
    return res


def meet_transform(rect, vb):
    """SVG preserveAspectRatio=xMidYMid meet: uniform scale k and centering offset in the rect."""
    left, top, w, h = rect
    vw, vh = vb
    k = min(w / vw, h / vh)
    ox = left + (w - vw * k) / 2.0
    oy = top + (h - vh * k) / 2.0
    return k, ox, oy


def bake(cmds, rect, vb):
    """Transform normalized svg-space commands into box coordinates via rect (left, top, w, h).

    Matches the browser <img> rendering of a figma layer svg: uniform meet scale + centering
    (never independent kx/ky, which stretched parts whose rect aspect differs from the viewBox).
    """
    k, ox, oy = meet_transform(rect, vb)
    out = []
    for cmd, vals in cmds:
        if cmd in ('M', 'L'):
            out.append(f'{cmd} {r(ox + vals[0] * k)} {r(oy + vals[1] * k)}')
        elif cmd == 'C':
            pts = []
            for i in range(0, 6, 2):
                pts.append(f'{r(ox + vals[i] * k)} {r(oy + vals[i + 1] * k)}')
            out.append('C ' + ' '.join(pts))
        elif cmd == 'Z':
            out.append('Z')
    return ' '.join(out)


def cmds_bbox(cmds, samples=24):
    """Bbox of normalized M/L/C/Z commands by sampling cubics (for aspect sanity checks)."""
    xs = []; ys = []
    cx = cy = sx = sy = 0.0
    for cmd, vals in cmds:
        if cmd == 'M':
            cx, cy = vals; sx, sy = cx, cy; xs.append(cx); ys.append(cy)
        elif cmd == 'L':
            cx, cy = vals; xs.append(cx); ys.append(cy)
        elif cmd == 'C':
            x1, y1, x2, y2, x, y = vals
            for j in range(1, samples + 1):
                u = j / samples; mu = 1 - u
                xs.append(mu ** 3 * cx + 3 * mu * mu * u * x1 + 3 * mu * u * u * x2 + u ** 3 * x)
                ys.append(mu ** 3 * cy + 3 * mu * mu * u * y1 + 3 * mu * u * u * y2 + u ** 3 * y)
            cx, cy = x, y
        elif cmd == 'Z':
            xs.append(sx); ys.append(sy); cx, cy = sx, sy
    return min(xs), max(xs), min(ys), max(ys)


def parse_path_cmds(path):
    """Parse a baked 'M x y L x y C ... Z' string back into normalized commands."""
    toks = path.split(); out = []; i = 0; cmd = None
    while i < len(toks):
        t = toks[i]
        if t in ('M', 'L', 'C', 'Z'):
            cmd = t; i += 1
            if cmd == 'Z':
                out.append(('Z', []))
            continue
        if cmd in ('M', 'L'):
            out.append((cmd, [float(toks[i]), float(toks[i + 1])])); i += 2
        elif cmd == 'C':
            out.append(('C', [float(v) for v in toks[i:i + 6]])); i += 6
        else:
            i += 1
    return out


def path_bbox(path, samples=24):
    return cmds_bbox(parse_path_cmds(path), samples)


def shift_path(path, dx, dy):
    """Translate a baked M/L/C/Z path string by (dx, dy)."""
    toks = path.split(); out = []; i = 0; cmd = None
    while i < len(toks):
        t = toks[i]
        if t in ('M', 'L', 'C', 'Z'):
            out.append(t); cmd = t; i += 1; continue
        if cmd in ('M', 'L'):
            out.append(r(float(t) + dx)); out.append(r(float(toks[i + 1]) + dy)); i += 2
        elif cmd == 'C':
            for j in range(0, 6, 2):
                out.append(r(float(toks[i + j]) + dx)); out.append(r(float(toks[i + j + 1]) + dy))
            i += 6
        else:
            i += 1
    return ' '.join(out)


def normalize_strokes(parts):
    """Unify every stroked part of one icon to the line width of its largest-bbox main part.

    Even after meet baking each layer keeps its own k (own viewBox/rect), so a 1.5 source stroke
    lands on different values inside one glyph (e.g. Discord 1.03 vs 1.415). Fill parts stay None.
    """
    stroke_parts = [p for p in parts if not p['fill']]
    if len(stroke_parts) < 2:
        return
    def area(p):
        x0, x1, y0, y1 = path_bbox(p['path'])
        return (x1 - x0) * (y1 - y0)
    target = max(stroke_parts, key=area)['stroke']
    for p in stroke_parts:
        p['stroke'] = round(target, 3)


def recenter_parts(parts, w, h):
    """Translate all parts uniformly so the icon's union bbox is centered in the w x h box."""
    bbs = [path_bbox(p['path']) for p in parts]
    x0 = min(b[0] for b in bbs); x1 = max(b[1] for b in bbs)
    y0 = min(b[2] for b in bbs); y1 = max(b[3] for b in bbs)
    dx = (w - (x0 + x1)) / 2.0
    dy = (h - (y0 + y1)) / 2.0
    if abs(dx) > 0.0005 or abs(dy) > 0.0005:
        for p in parts:
            p['path'] = shift_path(p['path'], dx, dy)
    return dx, dy


def flatten_cubic(p0, p1, p2, p3, tol, depth=0, out=None):
    """Recursive de Casteljau flattening; appends curve points after p0 (p0 itself not appended)."""
    if out is None:
        out = []
    dx = p3[0] - p0[0]; dy = p3[1] - p0[1]
    ln = math.hypot(dx, dy)
    if ln > 1e-12:
        d1 = abs((p1[0] - p0[0]) * dy - (p1[1] - p0[1]) * dx) / ln
        d2 = abs((p2[0] - p0[0]) * dy - (p2[1] - p0[1]) * dx) / ln
        flat = max(d1, d2) <= tol
    else:
        flat = (math.hypot(p1[0] - p0[0], p1[1] - p0[1]) + math.hypot(p2[0] - p0[0], p2[1] - p0[1])) <= tol
    if flat or depth >= 16:
        out.append(p3); return out
    def mid(a, b):
        return ((a[0] + b[0]) / 2.0, (a[1] + b[1]) / 2.0)
    p01 = mid(p0, p1); p12 = mid(p1, p2); p23 = mid(p2, p3)
    p012 = mid(p01, p12); p123 = mid(p12, p23); p0123 = mid(p012, p123)
    flatten_cubic(p0, p01, p012, p0123, tol, depth + 1, out)
    flatten_cubic(p0123, p123, p23, p3, tol, depth + 1, out)
    return out


def flatten_subpaths(cmds, tol):
    """Flatten normalized commands into polygons (one point list per subpath, closed implicitly)."""
    subs = []; cur = None; pen = None
    for cmd, vals in cmds:
        if cmd == 'M':
            if cur: subs.append(cur)
            cur = [(vals[0], vals[1])]; pen = (vals[0], vals[1])
        elif cmd == 'L':
            cur.append((vals[0], vals[1])); pen = (vals[0], vals[1])
        elif cmd == 'C':
            flatten_cubic(pen, (vals[0], vals[1]), (vals[2], vals[3]), (vals[4], vals[5]), tol, 0, cur)
            pen = (vals[4], vals[5])
        elif cmd == 'Z':
            pass
    if cur: subs.append(cur)
    return subs


def clip_polygon_rect(pts, xmin, ymin, xmax, ymax):
    """Sutherland-Hodgman clip of a closed polygon against an axis-aligned rectangle."""
    def clip_edge(pts, inside, inter):
        out = []
        if not pts: return out
        prev = pts[-1]; prev_in = inside(prev)
        for p in pts:
            p_in = inside(p)
            if p_in:
                if not prev_in: out.append(inter(prev, p))
                out.append(p)
            elif prev_in:
                out.append(inter(prev, p))
            prev, prev_in = p, p_in
        return out
    def ix(xc):
        def f(a, b):
            t = (xc - a[0]) / (b[0] - a[0])
            return (xc, a[1] + t * (b[1] - a[1]))
        return f
    def iy(yc):
        def f(a, b):
            t = (yc - a[1]) / (b[1] - a[1])
            return (a[0] + t * (b[0] - a[0]), yc)
        return f
    pts = clip_edge(pts, lambda p: p[0] >= xmin, ix(xmin))
    pts = clip_edge(pts, lambda p: p[0] <= xmax, ix(xmax))
    pts = clip_edge(pts, lambda p: p[1] >= ymin, iy(ymin))
    pts = clip_edge(pts, lambda p: p[1] <= ymax, iy(ymax))
    return pts


def clip_cmds_to_viewbox(cmds, vw, vh, tol=0.01):
    """Clip normalized subpaths to the svg viewBox [0,vw]x[0,vh] (browser viewport clip).

    Curves are flattened to polygons (tolerance in svg units, ~0.01px at display size) so the
    concave silhouette can be clipped exactly against the rectangle; output is M/L/Z only.
    """
    out = []
    for poly in flatten_subpaths(cmds, tol):
        clipped = clip_polygon_rect(poly, 0.0, 0.0, vw, vh)
        cleaned = []
        for p in clipped:
            q = (round(p[0], 5), round(p[1], 5))
            if not cleaned or math.hypot(q[0] - cleaned[-1][0], q[1] - cleaned[-1][1]) > 1e-5:
                cleaned.append(q)
        if len(cleaned) > 1 and math.hypot(cleaned[0][0] - cleaned[-1][0], cleaned[0][1] - cleaned[-1][1]) <= 1e-5:
            cleaned.pop()
        if len(cleaned) < 3:
            continue
        out.append(('M', [cleaned[0][0], cleaned[0][1]]))
        for p in cleaned[1:]:
            out.append(('L', [p[0], p[1]]))
        out.append(('Z', []))
    return out


def record_distortion(name, ref, cmds, baked_path):
    """Record baked-vs-source bbox aspect distortion for the self check (0 for uniform meet)."""
    x0, x1, y0, y1 = cmds_bbox(cmds)
    bx0, bx1, by0, by1 = path_bbox(baked_path)
    sw_, sh_ = x1 - x0, y1 - y0
    if sw_ < 1e-6 or sh_ < 1e-6:
        return
    sx = (bx1 - bx0) / sw_; sy = (by1 - by0) / sh_
    DISTORTIONS.append(dict(name=name, ref=ref, dist=abs(sx / sy - 1.0)))


def parse_svg(path):
    s = open(path, encoding='utf-8').read()
    vb = re.search(r'viewBox="([\d.\s\-]+)"', s)
    vw, vh = [float(v) for v in vb.group(1).split()[2:4]]
    sw = re.search(r'stroke-width="([\d.]+)"', s)
    paths = []
    for m in re.finditer(r'<path[^>]*\bd="([^"]+)"', s):
        paths.append(normalize(m.group(1)))
    has_stroke = ('stroke-width' in s) or bool(re.search(r'stroke="#', s))
    fill_color = re.search(r'fill="(?!none)([^"]+)"', s.split('>', 1)[1] if '>' in s else s)
    return {'vw': vw, 'vh': vh, 'stroke': float(sw.group(1)) if sw else None, 'cmds': paths,
            'fill': (not has_stroke) and bool(fill_color), 'has_stroke': has_stroke}


# ---------------- DOM geometry ----------------

VOID = {'img', 'br', 'hr', 'input', 'meta', 'link', 'source'}


class Node:
    __slots__ = ('tag', 'attrs', 'children', 'parent')

    def __init__(self, tag, attrs, parent):
        self.tag = tag; self.attrs = dict(attrs); self.children = []; self.parent = parent


class DomParser(HTMLParser):
    def __init__(self):
        super().__init__(); self.root = Node('root', [], None); self.cur = self.root

    def handle_starttag(self, tag, attrs):
        n = Node(tag, attrs, self.cur); self.cur.children.append(n)
        if tag not in VOID: self.cur = n

    def handle_startendtag(self, tag, attrs):
        self.cur.children.append(Node(tag, attrs, self.cur))

    def handle_endtag(self, tag):
        if tag in VOID: return
        n = self.cur
        while n is not None and n.tag != tag: n = n.parent
        if n is not None and n.parent is not None: self.cur = n.parent


def rect_of(n):
    style = n.attrs.get('style', '') or ''
    cls = n.attrs.get('class', '') or ''

    def fs(key):
        m = re.search(key + r'\s*:\s*(-?[\d.]+)(?:px)?', style)
        return float(m.group(1)) if m else None

    def fc(key):
        m = re.search(r'(?:^|\s)' + key + r'-\[(-?[\d.]+)px\]', cls)
        return float(m.group(1)) if m else None

    w = fs('width'); h = fs('height'); l = fs('left'); t = fs('top')
    if w is None: w = fc('w')
    if h is None: h = fc('h')
    if l is None: l = fc('left')
    if t is None: t = fc('top')
    return w, h, l, t


def collect_geometry(html_path):
    """hash -> list of dict(boxW, boxH, left, top, w, h)."""
    p = DomParser(); p.feed(open(html_path, encoding='utf-8').read())
    found = collections.defaultdict(list)

    def walk(n):
        for c in n.children:
            if c.tag == 'img':
                m = re.match(r'svgs/([a-z0-9]+)\.svg', c.attrs.get('src', ''))
                if m:
                    a = c.parent
                    while a is not None and 'svg-container' not in (a.attrs.get('class') or ''):
                        a = a.parent
                    if a is not None:
                        w, h, l, t = rect_of(a)
                        box = a.parent
                        bw, bh, _, _ = rect_of(box)
                        asc = box; depth = 0
                        while (bw is None or bh is None) and asc.parent is not None and depth < 4:
                            asc = asc.parent
                            bw2, bh2, _, _ = rect_of(asc)
                            bw = bw or bw2; bh = bh or bh2; depth += 1
                        if None not in (w, h, l, t, bw, bh):
                            found[m.group(1)].append(dict(boxW=bw, boxH=bh, left=l, top=t, w=w, h=h))
            walk(c)

    walk(p.root)
    return found


def canonical(rows):
    """Pick the most common (box, rect) geometry among occurrences."""
    if not rows:
        return None
    counts = collections.Counter((r['boxW'], r['boxH'], round(r['left'], 2), round(r['top'], 2), round(r['w'], 2), round(r['h'], 2)) for r in rows)
    key, _ = counts.most_common(1)[0]
    return dict(boxW=key[0], boxH=key[1], left=key[2], top=key[3], w=key[4], h=key[5])


def build_icon(name, hashes, svg_dir, geo):
    parts = []
    boxes = collections.Counter()
    for hs in hashes:
        g = canonical(geo.get(hs, []))
        if g is None:
            print(f'WARN {name}: no geometry for {hs}', file=sys.stderr); continue
        boxes[(g['boxW'], g['boxH'])] += 1
    if not boxes:
        return None
    box = boxes.most_common(1)[0][0]
    for hs in hashes:
        g = canonical(geo.get(hs, []))
        if g is None: continue
        svg = parse_svg(os.path.join(svg_dir, hs + '.svg'))
        if (g['boxW'], g['boxH']) != box:
            print(f'WARN {name}/{hs}: box {g["boxW"]}x{g["boxH"]} != icon box {box}', file=sys.stderr)
        rect = (g['left'], g['top'], g['w'], g['h'])
        vb = (svg['vw'], svg['vh'])
        k = min(g['w'] / svg['vw'], g['h'] / svg['vh'])
        for cmds in svg['cmds']:
            if name in CLIP_TO_VIEWBOX:
                cmds = clip_cmds_to_viewbox(cmds, svg['vw'], svg['vh'])
                if not cmds:
                    continue
            path = bake(cmds, rect, vb)
            record_distortion(name, hs, cmds, path)
            if svg['fill']:
                parts.append({'fill': True, 'stroke': None, 'path': path})
            else:
                sw = svg['stroke'] if svg['stroke'] is not None else 1.5
                parts.append({'fill': False, 'stroke': round(sw * k, 3), 'path': path})
    if not parts:
        return None
    if name in CENTER_BBOX:
        recenter_parts(parts, box[0], box[1])
    normalize_strokes(parts)
    return {'w': box[0], 'h': box[1], 'parts': parts}


def print_self_check(out):
    """Sanity summary: box sizes, part counts, stroke ranges, bbox margins, aspect distortion."""
    print('\n=== 数据健全性自检 ===')
    bad_dims = [n for n, e in out.items() if not (e['w'] > 0 and e['h'] > 0)]
    print(f'icons={len(out)}  w/h>0: {len(out) - len(bad_dims)}/{len(out)}' + (f'  BAD={bad_dims}' if bad_dims else ''))
    all_strokes = []
    out_of_bbox = []
    out_of_range = []
    total_parts = 0
    for name, e in out.items():
        w, h = e['w'], e['h']
        parts = e['parts']
        total_parts += len(parts)
        strokes = [p['stroke'] for p in parts if not p['fill']]
        fills = sum(1 for p in parts if p['fill'])
        bbs = [path_bbox(p['path']) for p in parts]
        x0 = min(b[0] for b in bbs); x1 = max(b[1] for b in bbs)
        y0 = min(b[2] for b in bbs); y1 = max(b[3] for b in bbs)
        in_range = x0 >= -1.5 and x1 <= w + 1.5 and y0 >= -1.5 and y1 <= h + 1.5
        if not in_range:
            out_of_bbox.append(name)
        if strokes:
            all_strokes.extend(strokes)
            smin, smax = min(strokes), max(strokes)
            sdesc = f'{smin:.3f}..{smax:.3f}' if smax - smin > 1e-9 else f'{smin:.3f}'
            for sv in sorted(set(strokes)):
                if sv < 1.0 or sv > 1.9:
                    out_of_range.append(f'{name}={sv:.3f} (box {w:g}x{h:g}, 等效18px={sv * 18 / max(w, h):.2f})')
        else:
            sdesc = 'fill-only'
        print(f'  {name:12s} box={w:g}x{h:g} parts={len(parts)} (fill={fills}, stroke={len(strokes)}) stroke={sdesc:14s} '
              f'bbox=({x0:.3f},{y0:.3f})..({x1:.3f},{y1:.3f}) margins L={x0:.3f} T={y0:.3f} R={w - x1:.3f} B={h - y1:.3f}'
              + ('' if in_range else '  <-- OUTSIDE [-1.5,w+1.5]x[-1.5,h+1.5]'))
    print(f'total parts={total_parts}, icons outside bbox [-1.5,w+1.5]x[-1.5,h+1.5]: {len(out_of_bbox)} {out_of_bbox}')
    if all_strokes:
        print(f'stroke values n={len(all_strokes)} min={min(all_strokes):.3f} max={max(all_strokes):.3f}; '
              f'outside [1.0,1.9]: {out_of_range or "none"}')
    print('Phosphor fill 补齐项（8 个）有效笔画 16/256×18=1.125px（比线性图标 1.125–1.5 细 18–25%，已知例外）；AppleLogo 为 figma 原生 fill 路径')
    checked = DISTORTIONS
    skipped = total_parts - len(checked)
    if checked:
        worst = max(checked, key=lambda d: d['dist'])
        over = [d for d in checked if d['dist'] > 0.01]
        print(f'aspect distortion (baked vs source, uniform meet): checked={len(checked)} skipped_straight_lines={skipped} '
              f'max={worst["dist"] * 100:.3f}% ({worst["name"]}/{worst["ref"]}) >1%: {len(over)}')


def main():
    DISTORTIONS.clear()
    home_geo = collect_geometry(HOME_HTML)
    svg_dir = os.path.join(ROOT, 'code', 'svgs')
    out = {}
    for name, hashes in FIGMA_ICONS.items():
        icon = build_icon(name, hashes, svg_dir, home_geo)
        if icon is None:
            print(f'MISSING icon {name}', file=sys.stderr); continue
        out[name] = icon

    # 动态卡 add-reaction glyph: rects from 动态卡 html, placed in a 24x24 content box.
    moment_geo = collect_geometry(MOMENT_HTML)
    moment_svg_dir = os.path.join(ROOT, '..', '动态卡', 'code', 'svgs')
    add_parts = []
    box = (24.0, 24.0)
    for hs in MOMENT_ADD_REACTION:
        g = canonical(moment_geo.get(hs, []))
        if g is None:
            print(f'WARN AddReaction: no geometry for {hs}', file=sys.stderr); continue
        svg = parse_svg(os.path.join(moment_svg_dir, hs + '.svg'))
        k = min(g['w'] / svg['vw'], g['h'] / svg['vh'])
        for cmds in svg['cmds']:
            path = bake(cmds, (g['left'], g['top'], g['w'], g['h']), (svg['vw'], svg['vh']))
            record_distortion('AddReaction', hs, cmds, path)
            add_parts.append({'fill': False, 'stroke': round(svg['stroke'] * k, 3) if svg['stroke'] else 1.5, 'path': path})
    normalize_strokes(add_parts)
    out['AddReaction'] = {'w': box[0], 'h': box[1], 'parts': add_parts}

    # Phosphor fallbacks: 256-grid fill glyphs in an 18x18 box (16/256*18 = 1.125px stroke — kept as
    # a known exception; see notes in emit_icons.py / MeIcons headers).
    import urllib.request
    for name, slug in PHOSPHOR_ICONS.items():
        url = f'https://cdn.jsdelivr.net/npm/@phosphor-icons/core@2.1.1/assets/regular/{slug}.svg'
        data = None
        for attempt in (1, 2):
            try:
                data = urllib.request.urlopen(url, timeout=30).read().decode()
                break
            except Exception as e:
                print(f'PHOSPHOR FAIL {name} attempt {attempt}: {e}', file=sys.stderr)
        if data is None:
            continue
        svg = parse_svg_text(data)
        parts = []
        for cmds in svg['cmds']:
            path = bake(cmds, (0.0, 0.0, 18.0, 18.0), (svg['vw'], svg['vh']))
            record_distortion(name, 'phosphor:' + slug, cmds, path)
            parts.append({'fill': True, 'stroke': None, 'path': path})
        out[name] = {'w': 18.0, 'h': 18.0, 'parts': parts}

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    json.dump(out, open(OUT, 'w'), ensure_ascii=False, indent=1)
    print(f'{len(out)} icons -> {OUT}')
    for name, e in out.items():
        print(f'  {name}: box={e["w"]:g}x{e["h"]:g} parts={len(e["parts"])}')
    ar = out['AddReaction']
    print('AddReaction strokes:', [p['stroke'] for p in ar['parts']])
    print_self_check(out)


def parse_svg_text(s):
    vb = re.search(r'viewBox="([\d.\s\-]+)"', s)
    vw, vh = [float(v) for v in vb.group(1).split()[2:4]]
    paths = [normalize(m.group(1)) for m in re.finditer(r'\bd="([^"]+)"', s)]
    return {'vw': vw, 'vh': vh, 'stroke': None, 'cmds': paths, 'fill': True, 'has_stroke': False}


if __name__ == '__main__':
    main()
