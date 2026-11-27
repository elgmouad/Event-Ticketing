"""Generates the BPMN 2.0 models (semantic model + diagram interchange).
The resulting .bpmn files open in https://demo.bpmn.io or Camunda Modeler."""
from pathlib import Path
from xml.sax.saxutils import quoteattr, escape

HERE = Path(__file__).resolve().parents[1]
BLUE, GREEN, RED, AMBER, SLATE, VIOLET, PINK, ORANGE = (
    ("#1d4ed8", "#eff6ff"), ("#15803d", "#f0fdf4"), ("#b91c1c", "#fef2f2"), ("#b45309", "#fffbeb"),
    ("#475569", "#f8fafc"), ("#6d28d9", "#f5f3ff"), ("#be185d", "#fdf2f8"), ("#c2410c", "#fff7ed"))
SIZE = {"task": (116, 80), "sendTask": (116, 80), "serviceTask": (116, 80), "event": (36, 36), "gw": (50, 50)}


class Model:
    def __init__(self, ident):
        self.ident = ident
        self.pools, self.nodes, self.flows, self.msgs = [], {}, [], []

    def pool(self, pid, name, x, y, w, h, color, process=True):
        self.pools.append(dict(id=pid, name=name, b=(x, y, w, h), color=color, process=process))

    def node(self, nid, pool, kind, name, cx, cy, color=BLUE, defn=None, label=None, size=None, parent=None, extra=""):
        group = "event" if kind.endswith("Event") else "gw" if kind.endswith("Gateway") else kind
        w, h = size or SIZE[group]
        self.nodes[nid] = dict(id=nid, pool=pool, kind=kind, name=name, b=(cx - w / 2, cy - h / 2, w, h),
                               color=color, defn=defn, label=label, parent=parent, extra=extra)

    def flow(self, src, dst, pts, name="", label=None):
        self.flows.append(dict(id=f"Flow_{len(self.flows)+1}", src=src, dst=dst, pts=pts, name=name, label=label))

    def msg(self, src, dst, pts, name="", label=None):
        self.msgs.append(dict(id=f"Msg_{len(self.msgs)+1}", src=src, dst=dst, pts=pts, name=name, label=label))

    def _element(self, n):
        inc = "".join(f"<bpmn:incoming>{f['id']}</bpmn:incoming>" for f in self.flows if f["dst"] == n["id"])
        out = "".join(f"<bpmn:outgoing>{f['id']}</bpmn:outgoing>" for f in self.flows if f["src"] == n["id"])
        defn = ""
        if n["defn"] == "message":
            defn = f'<bpmn:messageEventDefinition id="{n["id"]}_def"/>'
        elif n["defn"] == "timer":
            defn = (f'<bpmn:timerEventDefinition id="{n["id"]}_def"><bpmn:timeDate xsi:type="bpmn:tFormalExpression">'
                    '${holdDeadline}</bpmn:timeDate></bpmn:timerEventDefinition>')
        inner = ""
        if n["kind"] == "subProcess":
            inner = '<bpmn:multiInstanceLoopCharacteristics/>' + self._content(n["pool"], n["id"])
        return (f'<bpmn:{n["kind"]} id="{n["id"]}" name={quoteattr(n["name"])}>{inc}{out}{defn}{inner}'
                f'</bpmn:{n["kind"]}>')

    def _content(self, pool, parent):
        ids = {k for k, n in self.nodes.items() if n["pool"] == pool and n["parent"] == parent}
        xml = "".join(self._element(self.nodes[k]) for k in self.nodes if k in ids)
        for f in self.flows:
            if f["src"] in ids:
                nm = f" name={quoteattr(f['name'])}" if f["name"] else ""
                xml += f'<bpmn:sequenceFlow id="{f["id"]}" sourceRef="{f["src"]}" targetRef="{f["dst"]}"{nm}/>'
        return xml

    @staticmethod
    def _bounds(b):
        return f'<dc:Bounds x="{b[0]:.0f}" y="{b[1]:.0f}" width="{b[2]:.0f}" height="{b[3]:.0f}"/>'

    def _edge(self, f, color):
        pts = "".join(f'<di:waypoint x="{x}" y="{y}"/>' for x, y in f["pts"])
        lab = f'<bpmndi:BPMNLabel>{self._bounds(f["label"])}</bpmndi:BPMNLabel>' if f["label"] else ""
        return (f'<bpmndi:BPMNEdge id="{f["id"]}_di" bpmnElement="{f["id"]}" bioc:stroke="{color}" color:border-color="{color}">'
                f'{pts}{lab}</bpmndi:BPMNEdge>')

    def save(self, name):
        parts, shapes = "", ""
        for p in self.pools:
            ref = f' processRef="{p["id"]}_process"' if p["process"] else ""
            parts += f'<bpmn:participant id="{p["id"]}" name={quoteattr(p["name"])}{ref}/>'
        msgs = ""
        for m in self.msgs:
            nm = f" name={quoteattr(m['name'])}" if m["name"] else ""
            msgs += f'<bpmn:messageFlow id="{m["id"]}" sourceRef="{m["src"]}" targetRef="{m["dst"]}"{nm}/>'
        procs = "".join(f'<bpmn:process id="{p["id"]}_process" isExecutable="false">{self._content(p["id"], None)}</bpmn:process>'
                        for p in self.pools if p["process"])
        for p in self.pools:
            s, f = p["color"]
            shapes += (f'<bpmndi:BPMNShape id="{p["id"]}_di" bpmnElement="{p["id"]}" isHorizontal="true" bioc:stroke="{s}" bioc:fill="{f}" '
                       f'color:border-color="{s}" color:background-color="{f}">{self._bounds(p["b"])}</bpmndi:BPMNShape>')
        for n in sorted(self.nodes.values(), key=lambda n: n["kind"] != "subProcess"):
            s, f = n["color"]
            lab = f'<bpmndi:BPMNLabel>{self._bounds(n["label"])}</bpmndi:BPMNLabel>' if n["label"] else ""
            flag = ' isExpanded="true"' if n["kind"] == "subProcess" else ' isMarkerVisible="true"' if n["kind"] == "exclusiveGateway" else ""
            shapes += (f'<bpmndi:BPMNShape id="{n["id"]}_di" bpmnElement="{n["id"]}"{flag} bioc:stroke="{s}" bioc:fill="{f}" '
                       f'color:border-color="{s}" color:background-color="{f}">{self._bounds(n["b"])}{lab}</bpmndi:BPMNShape>')
        edges = "".join(self._edge(f, "#334155") for f in self.flows) + "".join(self._edge(m, "#7c3aed") for m in self.msgs)
        xml = ('<?xml version="1.0" encoding="UTF-8"?>\n'
               '<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL" '
               'xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI" xmlns:dc="http://www.omg.org/spec/DD/20100524/DC" '
               'xmlns:di="http://www.omg.org/spec/DD/20100524/DI" xmlns:bioc="http://bpmn.io/schema/bpmn/biocolor/1.0" '
               'xmlns:color="http://www.omg.org/spec/BPMN/non-normative/color/1.0" '
               'xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" '
               f'id="Definitions_{self.ident}" targetNamespace="urn:event-ticketing:bpmn">'
               f'<bpmn:collaboration id="Collab_{self.ident}">{parts}{msgs}</bpmn:collaboration>{procs}'
               f'<bpmndi:BPMNDiagram id="Diagram_{self.ident}"><bpmndi:BPMNPlane id="Plane_{self.ident}" bpmnElement="Collab_{self.ident}">'
               f'{shapes}{edges}</bpmndi:BPMNPlane></bpmndi:BPMNDiagram></bpmn:definitions>\n')
        (HERE / f"{name}.bpmn").write_text(xml.replace("><", ">\n<"), encoding="utf-8")
        print("wrote", name)


def below(cx, cy, w=110, h=28, dy=22):
    return (cx - w / 2, cy + dy, w, h)


# ---------------------------------------------------------------- BPMN 1
m = Model("booking")
m.pool("Customer", "Customer", 40, 40, 2140, 60, BLUE, False)
m.pool("Booking", "booking-service", 40, 150, 2140, 550, VIOLET)
m.pool("Payment", "payment-service", 40, 760, 2140, 270, PINK)
m.pool("Provider", "Payment Provider (simulated)", 40, 1100, 2140, 60, ORANGE, False)
n = m.node
n("start", "Booking", "startEvent", "Hold requested", 140, 300, GREEN, "message", (80, 322, 70, 28))
n("reserve", "Booking", "task", "Reserve tickets", 270, 300)
n("g_stock", "Booking", "exclusiveGateway", "Tickets available?", 400, 300, AMBER, label=(412, 325, 70, 28))
n("e_refused", "Booking", "endEvent", "Request refused", 400, 430, RED, label=below(400, 430))
n("g_retry", "Booking", "exclusiveGateway", "", 470, 300, AMBER)
n("g_wait", "Booking", "eventBasedGateway", "", 535, 300, AMBER)
n("checkout", "Booking", "intermediateCatchEvent", "Checkout received", 650, 300, BLUE, "message", (662, 318, 70, 28))
n("deadline1", "Booking", "intermediateCatchEvent", "Hold deadline reached", 650, 450, SLATE, "timer", below(650, 450, 90))
n("g_paid", "Booking", "exclusiveGateway", "Paid booking?", 775, 300, AMBER, label=(738, 332, 74, 28))
n("request", "Booking", "sendTask", "Request payment", 905, 300)
n("g_wait2", "Booking", "eventBasedGateway", "", 1025, 300, AMBER)
n("result", "Booking", "intermediateCatchEvent", "Payment result", 1180, 300, BLUE, "message", (1192, 318, 70, 28))
n("deadline2", "Booking", "intermediateCatchEvent", "Hold deadline reached", 1085, 450, SLATE, "timer", (1005, 470, 76, 28))
n("g_result", "Booking", "exclusiveGateway", "Result?", 1300, 300, AMBER, label=(1318, 262, 50, 14))
n("g_cmerge", "Booking", "exclusiveGateway", "", 1400, 300, AMBER)
n("confirm", "Booking", "task", "Confirm booking", 1515, 300, GREEN)
n("e_confirmed", "Booking", "endEvent", "Booking confirmed", 1640, 300, GREEN, label=below(1640, 300))
n("reject", "Booking", "task", "Reject and release tickets", 1515, 405, RED)
n("e_rejected", "Booking", "endEvent", "Booking rejected", 1640, 405, RED, label=below(1640, 405))
n("expire1", "Booking", "task", "Expire and release tickets", 775, 560, SLATE)
n("e_expired1", "Booking", "endEvent", "Booking expired", 775, 655, SLATE, label=(798, 648, 90, 14))
n("expire2", "Booking", "task", "Expire and release tickets", 1300, 560, SLATE)
n("late", "Booking", "intermediateCatchEvent", "Late result", 1450, 560, BLUE, "message", (1462, 580, 70, 14))
n("g_charged", "Booking", "exclusiveGateway", "Charged?", 1560, 560, AMBER, label=(1534, 520, 54, 14))
n("e_expired2", "Booking", "endEvent", "Booking expired", 1560, 655, SLATE, label=(1583, 648, 90, 14))
n("refreq", "Booking", "sendTask", "Send RefundRequested", 1690, 560, AMBER)
n("refunded", "Booking", "intermediateCatchEvent", "Payment refunded", 1830, 560, BLUE, "message", (1842, 580, 70, 28))
n("mark", "Booking", "task", "Mark booking REFUNDED", 1970, 560, AMBER)
n("e_refunded", "Booking", "endEvent", "Booking refunded", 2100, 560, GREEN, label=below(2100, 560, 90))

n("p_start", "Payment", "startEvent", "Payment requested", 905, 850, GREEN, "message", (820, 870, 76, 28))
n("p_charge", "Payment", "serviceTask", "Charge with idempotency key", 1030, 850, PINK)
n("p_merge", "Payment", "exclusiveGateway", "", 1145, 850, AMBER)
n("p_known", "Payment", "exclusiveGateway", "Outcome known?", 1260, 850, AMBER, label=(1226, 804, 70, 28))
n("p_query", "Payment", "serviceTask", "Query provider status", 1205, 970, PINK, size=(96, 70))
n("p_end", "Payment", "endEvent", "Result published", 1380, 850, GREEN, "message", below(1380, 850, 90))
n("r_start", "Payment", "startEvent", "Refund requested", 1690, 920, GREEN, "message", (1600, 940, 80, 28))
n("r_exec", "Payment", "serviceTask", "Execute refund", 1830, 920, PINK)
n("r_end", "Payment", "endEvent", "Refund published", 1970, 920, GREEN, "message", below(1970, 920, 90))

f = m.flow
f("start", "reserve", [(158, 300), (212, 300)])
f("reserve", "g_stock", [(328, 300), (375, 300)])
f("g_stock", "g_retry", [(425, 300), (445, 300)], "yes", (426, 282, 20, 14))
f("g_retry", "g_wait", [(495, 300), (510, 300)])
f("g_stock", "e_refused", [(400, 325), (400, 412)], "no", (378, 368, 14, 14))
f("g_wait", "checkout", [(560, 300), (632, 300)])
f("g_wait", "deadline1", [(535, 325), (535, 450), (632, 450)])
f("checkout", "g_paid", [(668, 300), (750, 300)])
f("g_paid", "request", [(800, 300), (847, 300)], "yes", (812, 282, 20, 14))
f("g_paid", "g_cmerge", [(775, 275), (775, 190), (1400, 190), (1400, 275)], "no (free)", (790, 172, 54, 14))
f("request", "g_wait2", [(963, 300), (1000, 300)])
f("g_wait2", "result", [(1050, 300), (1162, 300)])
f("g_wait2", "deadline2", [(1025, 325), (1025, 450), (1067, 450)])
f("result", "g_result", [(1198, 300), (1275, 300)])
f("g_result", "g_cmerge", [(1325, 300), (1375, 300)], "approved", (1327, 282, 48, 14))
f("g_cmerge", "confirm", [(1425, 300), (1457, 300)])
f("g_result", "reject", [(1300, 325), (1300, 405), (1457, 405)], "declined", (1308, 387, 46, 14))
f("g_result", "g_retry", [(1300, 275), (1300, 235), (470, 235), (470, 275)], "unavailable, no charge: retry allowed", (940, 217, 200, 14))
f("confirm", "e_confirmed", [(1573, 300), (1622, 300)])
f("reject", "e_rejected", [(1573, 405), (1622, 405)])
f("deadline1", "expire1", [(668, 450), (775, 450), (775, 520)])
f("expire1", "e_expired1", [(775, 600), (775, 637)])
f("deadline2", "expire2", [(1103, 450), (1130, 450), (1130, 560), (1242, 560)])
f("expire2", "late", [(1358, 560), (1432, 560)])
f("late", "g_charged", [(1468, 560), (1535, 560)])
f("g_charged", "e_expired2", [(1560, 585), (1560, 637)], "no", (1540, 606, 14, 14))
f("g_charged", "refreq", [(1585, 560), (1632, 560)], "yes", (1598, 542, 20, 14))
f("refreq", "refunded", [(1748, 560), (1812, 560)])
f("refunded", "mark", [(1848, 560), (1912, 560)])
f("mark", "e_refunded", [(2028, 560), (2082, 560)])
f("p_start", "p_charge", [(923, 850), (972, 850)])
f("p_charge", "p_merge", [(1088, 850), (1120, 850)])
f("p_merge", "p_known", [(1170, 850), (1235, 850)])
f("p_known", "p_end", [(1285, 850), (1362, 850)], "yes", (1300, 832, 20, 14))
f("p_known", "p_query", [(1260, 875), (1260, 935), (1253, 970)] if False else [(1260, 875), (1260, 970), (1253, 970)], "no", (1268, 915, 14, 14))
f("p_query", "p_merge", [(1157, 970), (1145, 970), (1145, 875)])
f("r_start", "r_exec", [(1708, 920), (1772, 920)])
f("r_exec", "r_end", [(1888, 920), (1952, 920)])

g = m.msg
g("Customer", "start", [(140, 100), (140, 282)])
g("Customer", "checkout", [(650, 100), (650, 282)])
g("request", "p_start", [(905, 340), (905, 832)])
g("p_end", "result", [(1380, 832), (1380, 730), (1180, 730), (1180, 318)])
g("p_end", "late", [(1380, 832), (1380, 730), (1450, 730), (1450, 578)])
g("refreq", "r_start", [(1690, 600), (1690, 902)])
g("r_end", "refunded", [(1970, 902), (1970, 730), (1830, 730), (1830, 578)])
g("p_charge", "Provider", [(1000, 890), (1000, 1100)], "charge", (950, 1060, 44, 14))
g("Provider", "p_charge", [(1060, 1100), (1060, 890)], "outcome", (1066, 1060, 48, 14))
g("p_query", "Provider", [(1205, 1005), (1205, 1100)], "status", (1212, 1060, 40, 14))
g("r_exec", "Provider", [(1830, 960), (1830, 1100)], "refund", (1838, 1060, 40, 14))
m.save("11-bpmn-booking")

# ---------------------------------------------------------------- BPMN 2
m = Model("cancellation")
n = m.node
f = m.flow
g = m.msg
m.pool("Organizer", "Organizer", 40, 40, 1200, 60, BLUE, False)
m.pool("Event", "event-service", 40, 150, 1200, 210, VIOLET)
m.pool("Booking", "booking-service", 40, 420, 1200, 370, BLUE)
m.pool("PaymentBB", "payment-service", 40, 850, 1200, 60, PINK, False)
n("c_start", "Event", "startEvent", "Cancellation requested", 160, 235, GREEN, "message", (80, 255, 76, 28))
n("c_check", "Event", "task", "Check owner and start date", 300, 235, VIOLET)
n("c_gw", "Event", "exclusiveGateway", "Allowed?", 440, 235, AMBER, label=(452, 262, 54, 14))
n("c_refused", "Event", "endEvent", "Refused", 440, 315, RED, label=(463, 308, 50, 14))
n("c_mark", "Event", "task", "Mark event CANCELLED", 600, 235, VIOLET)
n("c_end", "Event", "endEvent", "EventCancelled", 760, 235, GREEN, "message", (780, 228, 86, 14))
n("b_start", "Booking", "startEvent", "EventCancelled", 160, 590, GREEN, "message", below(160, 590, 90))
n("b_close", "Booking", "task", "Close ticket sales", 320, 590)
n("each", "Booking", "subProcess", "For each active booking", 720, 590, SLATE, size=(540, 290))
n("i_start", "Booking", "startEvent", "Next booking", 510, 560, SLATE, parent="each", label=below(510, 560, 80))
n("i_gw", "Booking", "exclusiveGateway", "Paid and confirmed?", 610, 560, AMBER, label=(576, 510, 70, 28), parent="each")
n("i_cancel", "Booking", "task", "Cancel and release tickets", 770, 560, SLATE, parent="each")
n("i_refund", "Booking", "sendTask", "Set REFUND_PENDING, send RefundRequested", 770, 660, AMBER, size=(140, 80), parent="each")
n("i_end", "Booking", "endEvent", "Cancelled", 940, 560, SLATE, parent="each", label=below(940, 560, 80))
n("i_end2", "Booking", "endEvent", "Refund requested", 940, 660, SLATE, parent="each", label=below(940, 660, 96))
n("b_end", "Booking", "endEvent", "Cancellation processed", 1100, 590, GREEN, label=below(1100, 590, 90))
f("c_start", "c_check", [(178, 235), (242, 235)])
f("c_check", "c_gw", [(358, 235), (415, 235)])
f("c_gw", "c_mark", [(465, 235), (542, 235)], "yes", (490, 217, 20, 14))
f("c_gw", "c_refused", [(440, 260), (440, 297)], "no", (418, 272, 14, 14))
f("c_mark", "c_end", [(658, 235), (742, 235)])
f("b_start", "b_close", [(178, 590), (262, 590)])
f("b_close", "each", [(378, 590), (450, 590)])
f("i_start", "i_gw", [(528, 560), (585, 560)])
f("i_gw", "i_cancel", [(635, 560), (712, 560)], "no", (664, 542, 14, 14))
f("i_gw", "i_refund", [(610, 585), (610, 660), (700, 660)], "yes", (618, 642, 20, 14))
f("i_cancel", "i_end", [(828, 560), (922, 560)])
f("i_refund", "i_end2", [(840, 660), (922, 660)])
f("each", "b_end", [(990, 590), (1082, 590)])
g("Organizer", "c_start", [(160, 100), (160, 217)])
g("c_end", "b_start", [(760, 253), (760, 390), (160, 390), (160, 572)], "via Kafka", (400, 372, 54, 14))
g("i_refund", "PaymentBB", [(770, 700), (770, 850)], "RefundRequested", (778, 815, 90, 14))
m.save("12-bpmn-event-cancellation")
