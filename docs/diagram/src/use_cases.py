from svgkit import Svg, C, INK, MUTED

s = Svg(1340, 1290, "UML use case diagram")
s.rect(350, 30, 700, 1235, "#fbfcfe", INK, 6, 1.5)
s.text(700, 62, "Event Ticketing Platform", 17, INK, 700)

POS = {}


def uc(key, cx, cy, label, color):
    strong, light = C[color]
    POS[key] = (cx, cy)
    s.add(f'<ellipse cx="{cx}" cy="{cy}" rx="130" ry="32" fill="{light}" stroke="{strong}" stroke-width="1.8"/>')
    s.text(cx, cy - 4, key, 10.5, strong, 700)
    s.text(cx, cy + 13, label, 13, INK, 500)


COL = [("UC-02", 120, "Register", "slate"), ("UC-01", 205, "Browse events", "slate"),
       ("UC-04", 305, "Hold tickets", "blue"), ("UC-05", 390, "Check out", "blue"),
       ("UC-06", 475, "View my bookings", "blue"), ("UC-07", 560, "Cancel a booking", "blue"),
       ("UC-08", 645, "Request organizer role", "blue"),
       ("UC-09", 750, "Create or edit an event", "violet"), ("UC-10", 835, "Publish an event", "violet"),
       ("UC-11", 920, "Cancel an event", "violet"), ("UC-12", 1005, "Follow sales", "violet"),
       ("UC-13", 1110, "Review organizer requests", "amber"), ("UC-03", 1210, "Sign in / sign out", "indigo")]
for key, y, label, color in COL:
    uc(key, 540, y, label, color)
uc("UC-14", 890, 255, "Expire unpaid holds", "teal")
uc("UC-15", 890, 740, "Refund a payment", "orange")


def assoc(ax, ay, key, color, side="left"):
    cx, cy = POS[key]
    s.path([(ax, ay), (cx - 130 if side == "left" else cx + 130, cy)], color, 1.4, end=None)


s.actor(220, 150, "Visitor", C["slate"][0])
for k in ("UC-02", "UC-01"):
    assoc(246, 150, k, C["slate"][0])
s.actor(220, 480, "Customer", C["blue"][0])
for k in ("UC-01", "UC-04", "UC-05", "UC-06", "UC-07", "UC-08"):
    assoc(246, 470, k, C["blue"][0])
s.actor(220, 875, "Organizer", C["violet"][0])
for k in ("UC-09", "UC-10", "UC-11", "UC-12"):
    assoc(246, 875, k, C["violet"][0])
s.actor(220, 1070, "Administrator", C["amber"][0])
assoc(246, 1080, "UC-13", C["amber"][0])
s.actor(65, 1190, "Account Holder", C["indigo"][0], "abstract actor")
s.path([(105, 1195), (410, 1210)], C["indigo"][0], 1.4, end=None)
# generalizations: child -> parent
s.path([(220, 815), (220, 555)], INK, 1.4, end="triangle")
s.path([(188, 500), (75, 1135)], INK, 1.4, end="triangle")
s.path([(188, 1092), (98, 1162)], INK, 1.4, end="triangle")

s.actor(1200, 255, "Scheduler", C["teal"][0], "time-triggered")
assoc(1172, 255, "UC-14", C["teal"][0], "right")
s.actor(1200, 520, "Payment Provider", C["orange"][0], "secondary actor")
assoc(1172, 505, "UC-05", C["orange"][0], "right")
assoc(1172, 525, "UC-15", C["orange"][0], "right")

# «extend»: dashed open arrow from the extension to the base use case
for base, end_pt, start_pt, lab in [("UC-05", (668, 397), (800, 717), (712, 468)),
                                    ("UC-07", (665, 569), (772, 726), (700, 640)),
                                    ("UC-11", (665, 911), (808, 765), (730, 845))]:
    s.path([start_pt, end_pt], INK, 1.3, "7 5", "open")
    s.pill(*lab, "«extend»", INK, 10.5)

# UML note with the extension conditions
s.add('<path d="M790,985 H1020 L1035,1000 V1125 H790 Z" fill="#fefce8" stroke="#a16207" stroke-width="1.2"/>'
      '<path d="M1020,985 V1000 H1035" fill="none" stroke="#a16207" stroke-width="1.2"/>')
s.text(802, 1007, "UC-15 extension conditions", 12, INK, 700, "start")
s.lines(802, 1030, ["UC-05: payment succeeds after", "the booking expired or was cancelled",
                    "UC-07: the booking was paid", "UC-11: paid bookings exist"], 11.5, INK, 22, "start")
s.save("04-use-cases")
