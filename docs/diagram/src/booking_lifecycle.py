from svgkit import Svg, C, INK, MUTED

s = Svg(1240, 1010, "Booking lifecycle state machine")


def state(cx, cy, name, note, color, final=False):
    strong, light = C[color]
    s.rect(cx - 110, cy - 31, 220, 62, light, strong, 16, 2)
    if final:
        s.rect(cx - 105, cy - 26, 210, 52, "none", strong, 12, 1)
    s.text(cx, cy - 3, name, 14.5, strong, 700)
    s.text(cx, cy + 16, note, 11, MUTED)


G, B, R, S, A, T = (C[k][0] for k in ("green", "blue", "red", "slate", "amber", "teal"))
s.add(f'<circle cx="620" cy="42" r="12" fill="{INK}"/>')
# transitions: points, colour, badge position
T_ = {
    1: ([(620, 54), (620, 139)], B, (620, 97)),
    2: ([(585, 201), (585, 319)], B, (585, 260)),
    3: ([(620, 381), (620, 519)], G, (620, 450)),
    4: ([(730, 185), (800, 185), (800, 537), (730, 537)], G, (800, 270)),
    5: ([(510, 365), (385, 365), (385, 520), (310, 520)], R, (385, 450)),
    6: ([(655, 319), (655, 201)], A, (655, 260)),
    7: ([(510, 155), (200, 155), (200, 319)], S, (330, 155)),
    8: ([(510, 335), (310, 335)], S, (430, 335)),
    9: ([(730, 155), (1100, 155), (1100, 519)], S, (950, 155)),
    10: ([(730, 345), (990, 345), (990, 519)], S, (900, 345)),
    11: ([(730, 566), (940, 566)], S, (835, 566)),
    12: ([(620, 581), (620, 709)], A, (620, 645)),
    13: ([(90, 335), (45, 335), (45, 740), (510, 740)], A, (240, 740)),
    14: ([(1050, 581), (1050, 740), (730, 740)], A, (900, 740)),
    15: ([(620, 771), (620, 869)], T, (620, 820)),
}
for n, (pts, color, pos) in T_.items():
    s.path(pts, color, 2)
    s.badge(*pos, n, color)

state(620, 170, "HELD", "tickets reserved, timer running", "blue")
state(620, 350, "PAYMENT_PENDING", "waiting for the result", "indigo")
state(620, 550, "CONFIRMED", "booking is valid", "green")
state(620, 740, "REFUND_PENDING", "refund requested", "amber")
state(620, 900, "REFUNDED", "final", "teal", True)
state(200, 350, "EXPIRED", "hold time elapsed", "slate")
state(200, 520, "REJECTED", "payment declined (final)", "red", True)
state(1050, 550, "CANCELLED", "cancelled", "slate")

s.rect(40, 800, 440, 180, "#f8fafc", "#cbd5e1", 12, 1)
s.text(60, 828, "How to read", 13.5, INK, 700, "start")
s.text(60, 850, "Start at the black dot. Each number is described", 12, anchor="start")
s.text(60, 868, "in the transition table below the diagram.", 12, anchor="start")
for i, (color, label) in enumerate([(B, "booking progress"), (G, "confirmation"), (R, "refusal")]):
    s.path([(60, 898 + i * 24), (110, 898 + i * 24)], color, 2.4)
    s.text(122, 902 + i * 24, label, 12, anchor="start")
for i, (color, label) in enumerate([(A, "retry or refund"), (S, "expiry or cancellation"), (T, "refund completed")]):
    s.path([(260, 898 + i * 24), (310, 898 + i * 24)], color, 2.4)
    s.text(322, 902 + i * 24, label, 12, anchor="start")
s.text(760, 904, "Double border: final state", 12, MUTED, anchor="start", italic=True)
s.save("03-booking-lifecycle")
