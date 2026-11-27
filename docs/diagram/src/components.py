from svgkit import Svg, C, INK, MUTED

s = Svg(1640, 1215, "Component diagram of the target architecture")
BLUE, GREEN, PINK, ORANGE, GREY, VIOLET = (C[k][0] for k in ("blue", "green", "pink", "orange", "slate", "violet"))

# boundary and zones
s.zone(20, 170, 1380, 910, "EVENT TICKETING PLATFORM · PRIVATE DOCKER NETWORKS · ONE AZURE VM", "slate")
s.zone(45, 225, 270, 340, "CONTROL PLANE", "slate", "#fcfdfe")
s.zone(45, 675, 270, 300, "OBSERVABILITY", "teal", "#fbfefd")
s.zone(345, 205, 780, 270, "EDGE", "indigo", "#fdfdff")
s.zone(345, 522, 1035, 183, "DOMAIN SERVICES · Spring Boot", "violet", "#fefdff", label_x=1040)
s.zone(345, 775, 1035, 150, "PERSISTENCE · PostgreSQL", "green", "#fcfffd", label_x=850, label_y=925)

# users and configuration repository
s.rect(540, 40, 300, 72, C["teal"][0], C["teal"][0], 12)
s.text(690, 70, "Web browser", 15, "#fff", 700)
s.text(690, 94, "Visitor · Customer · Organizer · Admin", 11.5, "#ccfbf1")
s.card(45, 25, 270, 100, "config repository", ["external Git repository", "YAML per service, no secrets"], "slate")

s.card(500, 232, 380, 98, "web-app", ["Angular + Nginx", "TLS termination · reverse proxy"], "teal", ":443  :80")
s.card(500, 365, 380, 96, "api-gateway", ["Spring Cloud Gateway", "routing · rate limit · API composition"], "indigo", ":8080")
s.rect(900, 395, 200, 40, "#fff", C["indigo"][0], 8, 1)
s.lines(1000, 412, ["only web-app is public"], 12, C["indigo"][0], weight=700)

s.card(65, 255, 230, 122, "config-service", ["Spring Cloud Config", "serves configuration"], "slate", ":8888")
s.card(65, 415, 230, 122, "discovery-service", ["Netflix Eureka", "service registry"], "slate", ":8761")
s.card(65, 705, 230, 112, "Prometheus", ["collects metrics"], "teal", ":9090")
s.card(65, 845, 230, 108, "Grafana", ["dashboards"], "teal", ":3000")

# domain services (columns)
X = [370, 625, 880, 1135]
s.card(X[0], 545, 220, 135, "auth-service", ["accounts · roles", "JWT · public keys"], "blue", ":8081")
s.card(X[1], 545, 220, 135, "event-service", ["catalogue", "event lifecycle"], "violet", ":8082")
s.card(X[2], 545, 220, 135, "booking-service", ["holds · saga orchestrator", "CQRS · event sourcing"], "indigo", ":8083")
s.card(X[3], 545, 220, 135, "payment-service", ["charges · refunds", "Resilience4j"], "pink", ":8084")

# data stores, directly under their service
for x, name, lines in [(X[0], "auth_db", ["users · tokens"]), (X[1], "event_db", ["events · outbox"]),
                       (X[2], "booking_db", ["event store · stock", "read models · outbox"]),
                       (X[3], "payment_db", ["payments · outbox"])]:
    s.cylinder(x + 5, 808, 160, 90, name, lines, "green")
s.text(582, 912, "one server, one database and one credential per service", 11, GREEN, 600)

# Kafka bus
s.rect(625, 975, 755, 80, "#1f2937", "#111827", 14)
s.text(1002, 1006, "Apache Kafka · event backbone (publish-subscribe)", 14, "#fff", 700)
s.text(1002, 1033, "event.lifecycle.v1  ·  payment.commands.v1  ·  payment.events.v1  ·  booking.events.v1", 11.5, "#d1d5db")

# external simulator and sidecar
s.zone(1430, 515, 190, 280, "EXTERNAL", "orange", "#fffdfb")
s.card(1445, 560, 160, 130, "provider-sim", ["simulated", "payment provider"], "orange", ":8090")
s.card(1135, 232, 235, 112, "otel-collector", ["telemetry of", "payment-service"], "teal", ":4318", "sidecar")

# synchronous REST
s.path([(690, 112), (690, 232)], BLUE, 2.2)
s.pill(690, 142, "HTTPS · REST / JSON", BLUE)
s.path([(690, 330), (690, 365)], BLUE, 2.2)
s.path([(570, 461), (570, 495), (480, 495), (480, 545)], BLUE, 2.2)
s.path([(690, 461), (690, 495), (735, 495), (735, 545)], BLUE, 2.2)
s.path([(810, 461), (810, 495), (990, 495), (990, 545)], BLUE, 2.2)
s.pill(480, 495, "/auth · /admin", BLUE)
s.pill(718, 479, "/events", BLUE)
s.pill(990, 495, "/bookings", BLUE)
s.path([(1355, 612), (1445, 612)], ORANGE, 2.4)
s.pill(1400, 590, "REST", ORANGE)
s.lines(1525, 730, ["circuit breaker", "on this call"], 12, ORANGE, weight=700)
# sidecar link
s.path([(1300, 545), (1300, 344)], C["teal"][0], 1.8, "3 4")
s.pill(1300, 465, "OTLP · localhost", C["teal"][0])

# JDBC: straight down to the owned database
for x in X:
    s.path([(x + 85, 680), (x + 85, 808)], GREEN, 2)
s.pill(455, 735, "JDBC", GREEN)

# asynchronous messaging: routed between the databases
s.path([(820, 680), (820, 975)], PINK, 2.2, "8 5")
s.path([(1075, 680), (1075, 975)], PINK, 2.2, "8 5", start="arrow")
s.path([(1330, 680), (1330, 975)], PINK, 2.2, "8 5", start="arrow")
s.pill(820, 735, "publish", PINK)
s.pill(1075, 735, "publish / consume", PINK)
s.pill(1285, 735, "publish / consume", PINK)

# control plane
s.path([(180, 255), (180, 125)], GREY, 1.6, "3 4")
s.pill(180, 150, "HTTPS · git pull", GREY)
s.path([(345, 600), (330, 600), (330, 316), (295, 316)], GREY, 1.6, "3 4")
s.path([(330, 476), (295, 476)], GREY, 1.6, "3 4")
s.pill(180, 600, "config + registration: all Spring services", GREY, 10)
s.path([(295, 740), (332, 740), (332, 665), (345, 665)], C["teal"][0], 1.8, "3 4")
s.pill(180, 640, "metrics: scrapes all services", C["teal"][0])
s.path([(180, 845), (180, 817)], C["teal"][0], 1.8)

# legend
s.rect(20, 1120, 1600, 78, "#fff", "#cbd5e1", 12, 1)
s.text(45, 1165, "LEGEND", 13, INK, 700, "start")
for i, (color, dash, label) in enumerate([(BLUE, None, "Synchronous HTTP · REST / JSON"),
                                          (PINK, "8 5", "Asynchronous messaging · Kafka"),
                                          (GREEN, None, "SQL · JDBC")]):
    x = 150 + i * 330
    s.path([(x, 1145), (x + 55, 1145)], color, 2.4, dash)
    s.text(x + 68, 1149, label, 12.5, anchor="start")
for i, (color, dash, label) in enumerate([(ORANGE, None, "Call to external provider"),
                                          (GREY, "3 4", "Control plane · config, discovery"),
                                          (C["teal"][0], "3 4", "Telemetry and metrics")]):
    x = 150 + i * 330
    s.path([(x, 1175), (x + 55, 1175)], color, 2.4, dash)
    s.text(x + 68, 1179, label, 12.5, anchor="start")
s.text(1140, 1149, "Port numbers are proposed values.", 12, MUTED, anchor="start", italic=True)
s.text(1140, 1179, "Only ports 443 and 80 are published.", 12, MUTED, anchor="start", italic=True)
s.save("05-components")
