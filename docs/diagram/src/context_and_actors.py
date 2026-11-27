from svgkit import Svg, C, INK, MUTED

# 01 System context
s = Svg(1200, 640, "System context diagram")
for x, name, color, txt in [(180, "Visitor", "slate", ["Browses events", "and registers"]),
                            (460, "Customer", "blue", ["Books, pays and", "manages tickets"]),
                            (740, "Organizer", "violet", ["Manages events", "and follows sales"]),
                            (1020, "Administrator", "amber", ["Approves organizer", "requests"])]:
    s.actor(x, 70, name, C[color][0])
    target = {180: 470, 460: 550, 740: 650, 1020: 730}[x]
    s.path([(x, 128), (x, 232), (target, 232), (target, 290)], C[color][0], 1.8)
    s.rect(x - 85, 160, 170, 46, "#fff", C[color][0], 8, 1)
    s.lines(x, 179, txt, 12)
s.rect(400, 290, 400, 120, C["indigo"][0], C["indigo"][0], 14)
s.text(600, 330, "Event Ticketing Platform", 20, "#fff", 700)
s.text(600, 356, "«system in scope»", 12, "#c7d2fe", italic=True)
s.text(600, 384, "Events · Ticket holds · Bookings · Payments", 12.5, "#e0e7ff")
st, li = C["orange"]
s.rect(430, 520, 340, 84, li, st, 12, 1.6, "7 5")
s.text(600, 552, "Payment Provider", 16, st, 700)
s.text(600, 576, "«external system», simulated in this project", 11.5, MUTED, italic=True)
s.path([(530, 410), (530, 520)], st, 1.8)
s.path([(670, 520), (670, 410)], st, 1.8)
s.pill(440, 465, "charge and refund requests", st)
s.pill(745, 465, "payment results", st)
s.save("01-system-context")

# 02 Actors (UML generalization)
s = Svg(1100, 580, "Actors and generalization")
s.text(40, 34, "Human actors", 15, INK, 700, "start")
s.actor(110, 100, "Visitor", C["slate"][0], "anonymous")
s.actor(380, 100, "Account Holder", C["indigo"][0], "abstract actor")
s.actor(290, 270, "Customer", C["blue"][0], "books tickets")
s.actor(470, 270, "Administrator", C["amber"][0], "approves organizers")
s.actor(290, 440, "Organizer", C["violet"][0], "manages own events")
s.path([(290, 232), (355, 176)], INK, 1.4, end="triangle")
s.path([(470, 232), (405, 176)], INK, 1.4, end="triangle")
s.path([(290, 403), (290, 342)], INK, 1.4, end="triangle")
s.add('<path d="M590,30 V540" stroke="#cbd5e1" stroke-width="1.2" stroke-dasharray="5 5"/>')
s.text(630, 34, "Non-human actors", 15, INK, 700, "start")
s.actor(720, 150, "Payment Provider", C["orange"][0], "secondary, external")
s.actor(930, 150, "Scheduler", C["teal"][0], "time-triggered")
s.rect(630, 300, 430, 92, C["slate"][1], C["slate"][0], 10, 1)
s.add('<path d="M668,336 H718" stroke="#1e293b" stroke-width="1.4"/><path d="M718,329 L732,336 L718,343 Z" fill="#fff" stroke="#1e293b"/>')
s.text(750, 340, "UML generalization: the child actor", 12, anchor="start")
s.text(750, 358, "inherits the parent's use cases", 12, anchor="start")
s.save("02-actors")
