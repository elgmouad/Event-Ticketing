"""Small SVG helper shared by the diagram generators (standard library only)."""
from xml.sax.saxutils import escape
from pathlib import Path

OUT = Path(__file__).resolve().parents[2] / "img"
FONT = "Segoe UI, Roboto, Helvetica, Arial, sans-serif"
INK, MUTED, LINE = "#1e293b", "#64748b", "#94a3b8"
# name: (strong colour, light fill)
C = {
    "blue": ("#2563eb", "#eff6ff"), "indigo": ("#4f46e5", "#eef2ff"),
    "violet": ("#7c3aed", "#f5f3ff"), "teal": ("#0f766e", "#f0fdfa"),
    "green": ("#15803d", "#f0fdf4"), "amber": ("#b45309", "#fffbeb"),
    "red": ("#b91c1c", "#fef2f2"), "pink": ("#be185d", "#fdf2f8"),
    "slate": ("#475569", "#f8fafc"), "orange": ("#c2410c", "#fff7ed"),
}


class Svg:
    def __init__(self, w, h, title):
        self.w, self.h, self.title = w, h, title
        self.body, self.top, self.markers = [], [], {}

    def add(self, s, top=False):
        (self.top if top else self.body).append(s)

    def rect(self, x, y, w, h, fill="#fff", stroke=LINE, r=10, sw=1.4, dash=None, top=False):
        d = f' stroke-dasharray="{dash}"' if dash else ""
        self.add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{d}/>', top)

    def text(self, x, y, s, size=13, color=INK, weight=400, anchor="middle", italic=False, top=False):
        st = ' font-style="italic"' if italic else ""
        self.add(f'<text x="{x}" y="{y}" font-size="{size}" fill="{color}" font-weight="{weight}" text-anchor="{anchor}"{st}>{escape(s)}</text>', top)

    def lines(self, x, y, items, size=12, color=INK, gap=17, anchor="middle", weight=400, italic=False):
        for i, s in enumerate(items):
            self.text(x, y + i * gap, s, size, color, weight, anchor, italic)

    def _marker(self, kind, color):
        key = f"{kind}-{color[1:]}"
        if key not in self.markers:
            shape = {
                "arrow": f'<path d="M0,0 L10,5 L0,10 z" fill="{color}"/>',
                "open": f'<path d="M0,0 L10,5 L0,10" fill="none" stroke="{color}" stroke-width="1.5"/>',
                "triangle": f'<path d="M0,0 L10,5 L0,10 z" fill="#fff" stroke="{color}" stroke-width="1.2"/>',
            }[kind]
            size = 14 if kind == "triangle" else 8
            self.markers[key] = (f'<marker id="{key}" viewBox="-1 -1 12 12" refX="10" refY="5" markerWidth="{size}" '
                                 f'markerHeight="{size}" markerUnits="userSpaceOnUse" orient="auto-start-reverse">{shape}</marker>')
        return f"url(#{key})"

    def path(self, pts, color=INK, sw=1.5, dash=None, end="arrow", r=8, start=None):
        """Polyline with rounded corners."""
        d = f"M{pts[0][0]},{pts[0][1]}"
        for i in range(1, len(pts) - 1):
            p0, p1, p2 = pts[i - 1], pts[i], pts[i + 1]
            def toward(a, b):
                length = ((b[0] - a[0]) ** 2 + (b[1] - a[1]) ** 2) ** .5
                k = min(r, length / 2) / length
                return a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k
            a, b = toward(p1, p0), toward(p1, p2)
            d += f" L{a[0]:.1f},{a[1]:.1f} Q{p1[0]},{p1[1]} {b[0]:.1f},{b[1]:.1f}"
        d += f" L{pts[-1][0]},{pts[-1][1]}"
        extra = f' stroke-dasharray="{dash}"' if dash else ""
        if end:
            extra += f' marker-end="{self._marker(end, color)}"'
        if start:
            extra += f' marker-start="{self._marker(start, color)}"'
        self.add(f'<path d="{d}" fill="none" stroke="{color}" stroke-width="{sw}" stroke-linejoin="round"{extra}/>')

    def pill(self, x, y, label, color=INK, size=11):
        """Label placed on a connector, centred on (x, y)."""
        w = len(label) * size * .56 + 18
        self.rect(x - w / 2, y - 11, w, 22, "#fff", color, 11, 1, top=True)
        self.text(x, y + 4, label, size, color, 600, top=True)

    def badge(self, x, y, n, color):
        self.add(f'<circle cx="{x}" cy="{y}" r="12" fill="{color}" stroke="#fff" stroke-width="2"/>', True)
        self.text(x, y + 4, str(n), 11.5, "#fff", 700, top=True)

    def actor(self, x, y, name, color=INK, note=None):
        """UML stick figure; (x, y) is the centre of the figure."""
        self.add(f'<g fill="none" stroke="{color}" stroke-width="2.2" stroke-linecap="round">'
                 f'<circle cx="{x}" cy="{y-24}" r="10" fill="#fff"/>'
                 f'<path d="M{x},{y-14} V{y+10} M{x-18},{y-4} H{x+18} M{x},{y+10} L{x-14},{y+30} M{x},{y+10} L{x+14},{y+30}"/></g>')
        self.text(x, y + 48, name, 13, INK, 700)
        if note:
            self.text(x, y + 64, note, 11, MUTED, italic=True)

    def card(self, x, y, w, h, title, lines, color, port=None, stereotype=None):
        """UML-style component box with a coloured header and the component icon."""
        strong, light = C[color]
        self.rect(x, y, w, h, light, strong, 10)
        self.add(f'<path d="M{x},{y+34} V{y+10} Q{x},{y} {x+10},{y} H{x+w-10} Q{x+w},{y} {x+w},{y+10} V{y+34} Z" fill="{strong}"/>')
        self.text(x + 12, y + 22, title, 13.5, "#fff", 700, "start")
        ix, iy = x + w - 27, y + 9
        self.add(f'<g fill="{strong}" stroke="#fff" stroke-width="1.3"><rect x="{ix}" y="{iy}" width="15" height="17"/>'
                 f'<rect x="{ix-4}" y="{iy+3}" width="8" height="4"/><rect x="{ix-4}" y="{iy+10}" width="8" height="4"/></g>')
        yy = y + 52
        if stereotype:
            self.text(x + w / 2, yy, f"«{stereotype}»", 10.5, strong, 600)
            yy += 17
        self.lines(x + w / 2, yy, lines, 11.5, INK, 16)
        if port:
            pw = len(port) * 6.6 + 14
            self.rect(x + w - pw - 8, y + h - 24, pw, 17, "#fff", strong, 8, 1)
            self.text(x + w - pw / 2 - 8, y + h - 12, port, 10.5, strong, 700)

    def cylinder(self, x, y, w, h, title, lines, color):
        strong, light = C[color]
        self.add(f'<path d="M{x},{y+10} V{y+h-10} A{w/2},10 0 0 0 {x+w},{y+h-10} V{y+10}" fill="{light}" stroke="{strong}" stroke-width="1.6"/>'
                 f'<ellipse cx="{x+w/2}" cy="{y+10}" rx="{w/2}" ry="10" fill="{strong}"/>')
        self.text(x + w / 2, y + 40, title, 13, strong, 700)
        self.lines(x + w / 2, y + 57, lines, 11, INK, 15)

    def zone(self, x, y, w, h, label, color, fill="none", label_x=None, label_y=None):
        strong = C[color][0]
        self.rect(x, y, w, h, fill, strong, 14, 1.3, "6 5")
        lw = len(label) * 7.3 + 20
        lx, ly = label_x or x + 16, label_y or y
        self.rect(lx, ly - 12, lw, 24, "#fff", strong, 12, 1.2, top=True)
        self.text(lx + lw / 2, ly + 4, label, 11, strong, 700, top=True)

    def save(self, name):
        OUT.mkdir(parents=True, exist_ok=True)
        s = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.w}" height="{self.h}" viewBox="0 0 {self.w} {self.h}" '
             f'font-family="{FONT}" role="img" aria-label="{escape(self.title)}">\n<title>{escape(self.title)}</title>\n'
             f'<defs>{"".join(self.markers.values())}</defs>\n<rect width="100%" height="100%" fill="#ffffff"/>\n'
             + "\n".join(self.body + self.top) + "\n</svg>\n")
        (OUT / f"{name}.svg").write_text(s, encoding="utf-8")
        print("wrote", name)
