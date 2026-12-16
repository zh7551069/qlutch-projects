#!/usr/bin/env python3
"""Parse figma html export frame into an indented spec tree."""
import re, sys, os
from html.parser import HTMLParser

class Node:
    def __init__(self, tag, attrs, parent):
        self.tag = tag
        self.attrs = dict(attrs)
        self.parent = parent
        self.children = []
        self.text = []

def classes(s):
    return s.split() if s else []

def pick(c, prefix):
    out = []
    for t in c:
        if t.startswith(prefix):
            out.append(t[len(prefix):])
    return out

def all_text(node):
    out = list(node.text)
    for ch in node.children:
        out.extend(all_text(ch))
    return out

def fmt(node, depth):
    c = classes(node.attrs.get('class', ''))
    style = node.attrs.get('style', '')
    kind = 'text' if 'text' in c else ('svg' if 'svg-container' in c else ('frame' if 'frame' in c else node.tag))
    geom = []
    for key in ('w', 'h'):
        v = pick(c, key + '-[')
        if v: geom.append(f"{key}={v[0]}")
    for key in ('left', 'top'):
        v = pick(c, key + '-[')
        if v: geom.append(f"{key}={v[0]}")
    for key in ('gap',):
        v = pick(c, key + '-[')
        if v: geom.append(f"gap={v[0]}")
    if 'items-center' in c: geom.append('itemsC')
    if 'items-start' in c: geom.append('itemsS')
    if 'justify-between' in c: geom.append('justifyB')
    if 'flex-row' in c: geom.append('ROW')
    if 'flex-col' in c: geom.append('COL')
    if 'absolute' in c: geom.append('abs')
    for pat, tag in ((r'rounded-\[(\d+)px\]', 'r'), (r'rounded-full', 'r=full')):
        m = re.search(pat, ' '.join(c))
        if m: geom.append(f"{tag}={m.group(1) if m.lastindex else 'full'}")
    bg = re.search(r'background:(rgb\([^)]*\))', style)
    if bg: geom.append(f"bg={bg.group(1)}")
    # border via classes or style
    bw = pick(c, 'border-[')
    bs = re.findall(r'border(?:-top|-bottom|-left|-right)?:\s*([^;"\']+)', style)
    if bw: geom.append(f"borderW={','.join(bw)}")
    if bs: geom.append(f"borderS={'|'.join(x.strip()[:40] for x in bs)}")
    m = re.search(r'box-shadow:([^;]+)', style)
    if m: geom.append(f"shadow={m.group(1)[:80]}")
    line = '  ' * depth + f"[{kind}" + (' ' + ' '.join(geom) if geom else '') + ']'
    txt = ''.join(all_text(node)).strip()
    if kind == 'text' and txt:
        fc = list(classes(node.attrs.get('class', '')))
        for ch in node.children:
            fc.extend(classes(ch.attrs.get('class', '')))
        font = ' '.join(pick(fc, 'font-'))
        sizes = ' '.join(pick(fc, 'text-['))
        col = re.findall(r'text-\[(rgb\([^\)]*\))\]', ' '.join(fc))
        lead = ' '.join(pick(fc, 'leading-['))
        trk = ' '.join(pick(fc, 'tracking-['))
        line += f" «{txt[:60]}» F={font} {sizes} {'/'.join(col)} lh={lead} trk={trk}"
    elif node.tag == 'img':
        line += f" img={node.attrs.get('src','')}"
    return line

def walk(node, depth, out):
    line = fmt(node, depth)
    if line.strip():
        out.append(line)
    if len(out) > 2600:
        out.append('  ' * depth + '...TRUNCATED')
        return
    for ch in node.children:
        walk(ch, depth + (0 if node is None else 1), out)

class P(HTMLParser):
    def __init__(self):
        super().__init__()
        self.root = Node('#root', [], None)
        self.cur = self.root
    def handle_starttag(self, tag, attrs):
        n = Node(tag, attrs, self.cur)
        self.cur.children.append(n)
        if tag not in ('img', 'br', 'meta', 'link', 'hr'):
            self.cur = n
    def handle_endtag(self, tag):
        if tag in ('img', 'br', 'meta', 'link', 'hr'):
            return
        p = self.cur
        while p is not self.root and p.tag != tag:
            p = p.parent
        if p is not self.root:
            self.cur = p.parent
    def handle_data(self, data):
        self.cur.text.append(data)

def main(path, out):
    p = P()
    p.feed(open(path, encoding='utf-8').read())
    lines = []
    walk(p.root, -1, lines)
    # drop pure-containers noise: lines ending with ] and no info are fine
    open(out, 'w', encoding='utf-8').write('\n'.join(lines))
    print(f"{os.path.basename(path)}: {len(lines)} lines -> {out}")

if __name__ == '__main__':
    src = sys.argv[1]
    dst = sys.argv[2]
    main(src, dst)
