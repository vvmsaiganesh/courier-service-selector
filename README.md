# Waypoint Courier — Service Type Selector

**Theme:** Logistics & Smart Transport  
**Problem:** Courier Service Type Selector  
**Core language:** Java (console app + a premium HTML/CSS front end)

A courier office offers **Standard**, **Express**, and **Same-Day** services. This project
accepts a parcel weight and destination zone, then calculates the charge and shows the
estimated delivery window using fixed sample rules.

---

## 1. Features

- Choose a service: Standard, Express, or Same-Day.
- Enter parcel weight (0.1–100.0 kg) and destination zone.
- Get an itemised quote: service, weight, zone, delivery window, total charge.
- Compare all three services for the same parcel in one view.
- Same-Day business rules are enforced automatically:
  - Local/Regional zones only.
  - Maximum 25 kg.
- Friendly validation messages for bad input (console and web).
- Clean **Waypoint** web identity: light teal/amber design, custom courier-truck
  logo and browser-tab favicon, responsive layout, and a
  "© 2026 Waypoint Courier. All rights reserved." footer.
- Two front ends sharing the **same Java business logic**:
  - Console application.
  - Local web page served by the JDK's built-in HTTP server.

---

## 2. Fixed sample pricing rules

**Formula**

```
charge = (base fee + parcel weight × per-kg rate) × zone multiplier
```

| Service  | Base fee | Per-kg rate | Delivery window                  | Restriction                     |
|----------|---------:|------------:|----------------------------------|---------------------------------|
| Standard | ₹50      | ₹20         | 5–7 business days                | Up to 100 kg                    |
| Express  | ₹120     | ₹35         | 2–3 business days                | Up to 100 kg                    |
| Same-Day | ₹250     | ₹60         | Same day (by 8:00 PM today)      | Local/Regional, up to 25 kg     |

| Zone          | Multiplier |
|---------------|-----------:|
| Local         | 1.00       |
| Regional      | 1.30       |
| National      | 1.60       |
| International | 2.20       |

**Worked example — 2 kg parcel to a Regional zone**

| Service  | Calculation                    | Charge   |
|----------|--------------------------------|----------|
| Standard | (50 + 2 × 20) × 1.30           | ₹117.00  |
| Express  | (120 + 2 × 35) × 1.30          | ₹247.00  |
| Same-Day | (250 + 2 × 60) × 1.30          | ₹481.00  |

Charges are rounded to 2 decimal places.

---

## 3. Project structure

```
courier-service-selector/
├── README.md
├── SOLUTION_DECK.md          # 5-slide presentation outline
├── run.sh                    # build + run helper (console or web)
├── src/
│   └── courier/
│       ├── Main.java                     # console front end
│       ├── model/
│       │   ├── Shipment.java             # abstract base class
│       │   ├── StandardShipment.java     # subclass
│       │   ├── ExpressShipment.java      # subclass
│       │   ├── SameDayShipment.java      # subclass + restrictions
│       │   └── Zone.java                 # enum with multipliers
│       ├── service/
│       │   ├── ServiceType.java          # Standard / Express / Same-Day
│       │   └── QuoteService.java         # factory + comparison logic
│       └── web/
│           └── WebServer.java            # JDK HttpServer front end
└── web/
    ├── index.html                        # Waypoint landing page + quote form
    ├── style.css                         # premium responsive stylesheet
    ├── logo.svg                          # Waypoint pin mark
    └── favicon.svg                       # browser-tab logo
```

---

## 4. Classes used

| Class | Responsibility |
|---|---|
| `Shipment` | Abstract base class. Holds private `weightKg` and `zone`, validates them once in the constructor, and implements the shared charge formula. Declares abstract methods for service-specific data. |
| `StandardShipment` | ₹50 base + ₹20/kg, 5–7 business days. |
| `ExpressShipment` | ₹120 base + ₹35/kg, 2–3 business days. |
| `SameDayShipment` | ₹250 base + ₹60/kg, same-day delivery; rejects non-Local/Regional zones and parcels over 25 kg. |
| `Zone` | Enum of destination zones with their fixed multipliers. |
| `ServiceType` | Enum used by the UIs to select a service. |
| `QuoteService` | Factory that creates the correct `Shipment` and returns all valid quotes for comparison. Shared by console and web. |
| `Main` | Console menu, input validation, quote display. |
| `WebServer` | Serves `index.html` / `style.css`, parses the form POST, calls Java logic, returns the quote page. |
| `web/index.html`, `web/style.css`, `web/logo.svg`, `web/favicon.svg` | Waypoint front end for service selection, weight input, and quote display. |

---

## 5. OOP concepts demonstrated

- **Encapsulation** — `Shipment` stores `weightKg` and `zone` as `private final` fields.
  They can only be read through public getters; there are no public setters.
- **Abstraction** — `Shipment` is abstract and exposes only meaningful operations
  (`calculateCharge`, `getEstimatedDelivery`, `getServiceName`).
- **Inheritance** — the three service classes extend `Shipment`.
- **Method overriding** — every subclass overrides `getServiceName()`,
  `getBaseFee()`, `getPerKgRate()`, and `getEstimatedDelivery()`.
- **Polymorphism** — `QuoteService.compare()` returns a `List<Shipment>`, and
  `calculateCharge()` automatically uses the correct subclass rates at runtime.
- **Constructor validation** — an invalid `Shipment` object can never be created.

---

## 6. How to run

### Prerequisite

JDK 17 or newer (developed and tested with Java 27). Check with:

```bash
java -version
javac -version
```

### Console application (recommended primary demo)

From the project root:

```bash
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp out courier.Main
```

Or use the helper script:

```bash
./run.sh console
```

**Windows (cmd/PowerShell) compile alternative:**

```bat
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
java -cp out courier.Main
```

### Web front end

Start the local server from the project root (so it can find `web/index.html`):

```bash
java -cp out courier.web.WebServer
```

Then open <http://localhost:8080> in a browser.

Custom port:

```bash
java -cp out courier.web.WebServer 9090
```

Or:

```bash
./run.sh web
./run.sh web 9090
```

Stop the server with `Ctrl+C`. No database, external API, cloud service, paid
software, or third-party framework is used. `com.sun.net.httpserver` is part of the JDK.

---

## 7. Sample console output

```
1. Standard  - 5-7 business days
2. Express   - 2-3 business days
3. Same-Day  - same day (Local/Regional, up to 25 kg)
4. Compare all services
0. Exit
Choose an option (0-4): 4
Parcel weight in kg (0.1 - 100.0): 2
Choose a zone (1-4): 2

----- SERVICE COMPARISON -----
SERVICE    DELIVERY                               CHARGE
---------------------------------------------------------
Standard   5-7 business days                     ₹117.00
Express    2-3 business days                     ₹247.00
Same-Day   Same day (by 8:00 PM today)           ₹481.00
---------------------------------------------------------
```

Invalid example:

```
Cannot create quote: Same-Day service is available only for Local and Regional zones.
```

---

## 8. Assumptions

- All charges are in Indian Rupees (₹) and use fixed sample rates.
- Prices exclude taxes, fuel surcharge, insurance, and cash-on-delivery fees.
- Business days exclude Sundays and public holidays.
- Same-Day orders are promised by 8:00 PM and only for Local/Regional zones up to 25 kg.
- The zone multiplier is a fixed business rule, not a live distance calculation.
- No data is stored; every quote is calculated fresh from the submitted values.
- The web server binds to the local machine for demonstration purposes only.

---

## 9. Suggested 2-minute demonstration

1. Run the console app and choose **Compare all services** for 2 kg, Regional.
   Point out the three different charges and delivery windows.
2. Try **Same-Day** for an International zone or a 12 kg parcel to show validation.
3. Run the web app, submit the same 2 kg / Regional parcel, and show the formatted
   quote + comparison table.
4. Open `Shipment.java` and its subclasses to show inheritance, overriding, and
   encapsulation. Explain that both front ends call the same `QuoteService`.
