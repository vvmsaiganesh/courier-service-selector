# Waypoint Courier — 5-Slide Solution Deck Outline

> Theme: **Logistics & Smart Transport**  
> Title: **Waypoint Courier — Service Type Selector**  
> Team: _[add team name and member names]_

Keep the final deck to exactly **5 slides**. Suggested speaking time: 4–5 minutes.

---

## Slide 1 — Title & Problem

**Title:** Waypoint Courier — Service Type Selector  
**Theme:** Logistics & Smart Transport  
**Team:** _[names]_

- Courier offices must quote three services: Standard, Express, Same-Day.
- Customers need a clear price and delivery estimate before booking.
- Manual quoting is slow and error-prone, especially when each service has
  different rates and restrictions.

**Visual:** Project name, courier/truck icon, team details.

---

## Slide 2 — The Challenge

**What the system must do**

- Accept parcel **weight** and **destination zone**.
- Calculate the correct charge for the selected service.
- Show a realistic **delivery window**.
- Reject invalid combinations (e.g. Same-Day to another country).
- Keep the interface simple enough for an office counter.

**Why it matters**

- Faster counter service and fewer pricing mistakes.
- Transparent comparison helps customers choose the right service.
- Fixed rules make the demo reliable without any external system.

**Visual:** Simple three-step flow: Enter parcel → Select service → Get quote.

---

## Slide 3 — Solution & Java Design

**Core idea:** one abstract `Shipment` class, three concrete services, one shared quote engine.

```
Shipment (abstract)
├── StandardShipment   ₹50 + ₹20/kg
├── ExpressShipment    ₹120 + ₹35/kg
└── SameDayShipment    ₹250 + ₹60/kg  (Local/Regional, ≤ 25 kg)

Zone enum → Local 1.00 | Regional 1.30 | National 1.60 | International 2.20
QuoteService → creates the selected Shipment + builds comparisons
```

**Formula:** `(base fee + weight × per-kg rate) × zone multiplier`

**OOP demonstrated**

- Encapsulation: private weight/zone, public getters, constructor validation.
- Inheritance: three services extend `Shipment`.
- Method overriding: service name, rates, and delivery window.
- Polymorphism: `List<Shipment>` quotes and dynamic `calculateCharge()`.
- Abstraction: `Shipment` defines the contract; subclasses supply details.

**Visual:** Class diagram (Shipment at top, three subclasses below, QuoteService on the side).

---

## Slide 4 — Demo & Output

**Live demo path**

1. Console → **Compare all services** → 2 kg, Regional.
2. Show the three quotes: Standard ₹117, Express ₹247, Same-Day ₹481.
3. Try Same-Day for an International zone → clear validation message.
4. Open the web page → submit the same parcel → formatted quote + comparison table.

**Sample output**

| Service  | Delivery                  | Charge  |
|----------|---------------------------|---------|
| Standard | 5–7 business days         | ₹117.00 |
| Express  | 2–3 business days         | ₹247.00 |
| Same-Day | Same day (by 8:00 PM)     | ₹481.00 |

**Visual:** Screenshot of the web quote page and a short console snippet.

---

## Slide 5 — Impact, Assumptions & Next Steps

**Impact**

- Consistent, instant quotes at the counter.
- Customers can compare speed vs. cost before choosing.
- The Java core is reusable by a future mobile or desktop UI.

**Assumptions**

- Fixed sample rates in INR; no taxes, fuel surcharge, or COD.
- Business days exclude Sundays and holidays.
- Same-Day: Local/Regional only, up to 25 kg, delivered by 8:00 PM.
- No database or external API; each quote is calculated fresh.

**Next steps**

- Add parcel dimensions, insurance, and COD options.
- Persist bookings and generate tracking IDs.
- Replace fixed zones with distance-based pricing.
- Add authentication for courier staff.

**Visual:** Three columns — Impact / Assumptions / Next Steps, with a closing thank-you line.

---

## Presentation tips

- Spend the most time on **Slide 3 (design)** and **Slide 4 (demo)**.
- Say the formula out loud once; it makes the pricing logic easy to follow.
- Mention that both the console and the web page call the **same Java service layer**.
- Keep code screenshots short — show only `Shipment`, one subclass, and `QuoteService`.
- End with the live demo link: `http://localhost:8080`.
