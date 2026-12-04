package courier.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import courier.model.Shipment;
import courier.model.Zone;
import courier.service.QuoteService;
import courier.service.ServiceType;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Small local web front end built only with the JDK's com.sun.net.httpserver.
 * No external framework, database or API is used.
 *
 * <p>The HTML form posts to Java, Java calculates the quote, and the result is
 * rendered back to the browser. The console app and the web app therefore share
 * the exact same pricing logic.</p>
 */
public final class WebServer {

    private static final int DEFAULT_PORT = 8080;

    private static final String FALLBACK_HTML = """
            <!DOCTYPE html>
            <html lang="en"><head><meta charset="UTF-8"><title>Waypoint Courier</title></head>
            <body style="font-family:sans-serif;padding:2rem">
              <h1>Waypoint Courier</h1>
              <p>Could not find <code>web/index.html</code>. Run the server from the project root.</p>
            </body></html>
            """;

    private static final String FALLBACK_CSS = """
            body { font-family: sans-serif; background: #f4f8fc; color: #142033; }
            """;

    private static final String FALLBACK_SVG = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">
              <rect width="64" height="64" rx="16" fill="#0f766e"/>
              <path d="M32 13c-7.2 0-13 5.8-13 13 0 9.4 13 22 13 22s13-12.6 13-22c0-7.2-5.8-13-13-13Z" fill="#fff"/>
              <circle cx="32" cy="26" r="5" fill="#0f766e"/>
            </svg>
            """;

    private final byte[] indexHtml;
    private final byte[] stylesheet;
    private final byte[] logo;
    private final byte[] favicon;

    private WebServer() {
        indexHtml = readFile("web/index.html", FALLBACK_HTML).getBytes(StandardCharsets.UTF_8);
        stylesheet = readFile("web/style.css", FALLBACK_CSS).getBytes(StandardCharsets.UTF_8);
        logo = readFile("web/logo.svg", FALLBACK_SVG).getBytes(StandardCharsets.UTF_8);
        favicon = readFile("web/favicon.svg", FALLBACK_SVG).getBytes(StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ex) {
                System.err.println("Invalid port '" + args[0] + "'. Using " + DEFAULT_PORT + ".");
            }
        } else {
            String envPort = System.getenv("PORT");
            if (envPort != null && !envPort.isBlank()) {
                try {
                    port = Integer.parseInt(envPort.trim());
                } catch (NumberFormatException ex) {
                    System.err.println("Invalid PORT '" + envPort + "'. Using " + DEFAULT_PORT + ".");
                }
            }
        }

        WebServer app = new WebServer();
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/quote", app::handleQuote);
        server.createContext("/", app::handleStatic);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();

        System.out.println();
        System.out.println("Waypoint Courier web app running at http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop.");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
    }

    private static String readFile(String path, String fallback) {
        try {
            return Files.readString(Path.of(path), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return fallback;
        }
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        try {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                send(exchange, 405, "text/plain; charset=UTF-8",
                        "Method not allowed".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String path = exchange.getRequestURI().getPath();
            switch (path) {
                case "/", "/index.html" ->
                        send(exchange, 200, "text/html; charset=UTF-8", indexHtml);
                case "/style.css" ->
                        send(exchange, 200, "text/css; charset=UTF-8", stylesheet);
                case "/logo.svg" ->
                        send(exchange, 200, "image/svg+xml; charset=UTF-8", logo);
                case "/favicon.svg" ->
                        send(exchange, 200, "image/svg+xml; charset=UTF-8", favicon);
                default -> {
                    if (path.startsWith("/fonts/")) {
                        handleFont(exchange, path);
                    } else {
                        send(exchange, 404, "text/plain; charset=UTF-8",
                                "Not found".getBytes(StandardCharsets.UTF_8));
                    }
                }
            }
        } finally {
            exchange.close();
        }
    }

    private void handleFont(HttpExchange exchange, String path) throws IOException {
        String name = path.substring("/fonts/".length());
        if (!name.matches("[a-z0-9-]+\\.woff2")) {
            send(exchange, 404, "text/plain; charset=UTF-8",
                    "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        Path file = Path.of("web", "fonts", name);
        if (!Files.isRegularFile(file)) {
            send(exchange, 404, "text/plain; charset=UTF-8",
                    "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        exchange.getResponseHeaders().set("Cache-Control", "public, max-age=86400");
        send(exchange, 200, "font/woff2", Files.readAllBytes(file));
    }

    private void handleQuote(HttpExchange exchange) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                send(exchange, 405, "text/plain; charset=UTF-8",
                        "Use the quote form to POST parcel details.".getBytes(StandardCharsets.UTF_8));
                return;
            }

            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            ServiceType type = ServiceType.fromCode(form.get("service"));
            Zone zone = parseZone(form.get("zone"));
            double weight = parseWeight(form.get("weight"));

            Shipment selected = QuoteService.create(type, weight, zone);
            List<Shipment> comparison = QuoteService.compare(weight, zone);
            String html = renderQuote(selected, comparison, weight, zone);

            send(exchange, 200, "text/html; charset=UTF-8", html.getBytes(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException ex) {
            send(exchange, 400, "text/html; charset=UTF-8",
                    renderError(ex.getMessage()).getBytes(StandardCharsets.UTF_8));
        } finally {
            exchange.close();
        }
    }

    private static double parseWeight(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Please enter a parcel weight.");
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Please enter a valid parcel weight.");
        }
    }

    private static Zone parseZone(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Please select a destination zone.");
        }
        try {
            return Zone.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Please select a valid destination zone.");
        }
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> values = new HashMap<>();
        if (body == null || body.isBlank()) {
            return values;
        }
        for (String pair : body.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) {
                values.put(
                        URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
            }
        }
        return values;
    }

    private static String renderQuote(Shipment selected, List<Shipment> comparison,
                                      double weight, Zone zone) {
        StringBuilder rows = new StringBuilder();
        for (Shipment shipment : comparison) {
            boolean isSelected = shipment.getServiceName().equals(selected.getServiceName());
            rows.append("<tr").append(isSelected ? " class=\"selected-row\"" : "").append(">")
                    .append("<td>").append(escape(shipment.getServiceName()));
            if (isSelected) {
                rows.append(" <span class=\"tag\">Selected</span>");
            }
            rows.append("</td>")
                    .append("<td>").append(escape(shipment.getEstimatedDelivery())).append("</td>")
                    .append("<td class=\"money\">").append(escape(shipment.getFormattedCharge())).append("</td>")
                    .append("</tr>");
        }

        String note = comparison.size() < 3
                ? "<p class=\"note\"><strong>Same-Day unavailable.</strong> "
                + "It requires a Local or Regional zone and a parcel up to 25 kg.</p>"
                : "";

        String content = """
                <header class="result-hero">
                  <p class="eyebrow"><span class="eyebrow-dot" aria-hidden="true"></span> Your quote</p>
                  <h1>Here's your <span>courier quote.</span></h1>
                  <p class="subtitle">Every cost in view, with a clear delivery window.</p>
                </header>

                <section class="result-shell">
                  <div class="result-card">
                    <div class="result-top">
                      <div class="result-service">
                        <p class="kicker">Selected service</p>
                        <h2>%s</h2>
                        <p class="result-window">%s</p>
                      </div>
                      <div class="result-price">
                        <span>Total charge</span>
                        <strong>%s</strong>
                        <small>All-inclusive &middot; INR</small>
                      </div>
                    </div>

                    <div class="result-details">
                      <div><span>Parcel weight</span><strong>%.2f kg</strong></div>
                      <div><span>Destination</span><strong>%s zone</strong></div>
                      <div><span>Delivery window</span><strong>%s</strong></div>
                    </div>

                    <div class="comparison">
                      <div class="comparison-head">
                        <h3>Compare the services</h3>
                        <span>Selected service highlighted</span>
                      </div>
                      <div class="table-wrap">
                        <table>
                          <thead>
                            <tr><th>Service</th><th>Delivery</th><th class="money">Charge</th></tr>
                          </thead>
                          <tbody>%s</tbody>
                        </table>
                      </div>
                    </div>
                    %s

                    <div class="result-actions">
                      <a class="btn btn-primary" href="/#quote">Get another quote <span aria-hidden="true">&rarr;</span></a>
                      <a class="btn btn-outline" href="/">Return home</a>
                    </div>
                    <p class="result-fineprint">Quote valid for 24 hours &middot; Fixed sample rates for demonstration.</p>
                  </div>
                </section>
                """.formatted(
                escape(selected.getServiceName()),
                escape(selected.getEstimatedDelivery()),
                escape(selected.getFormattedCharge()),
                weight,
                escape(zone.getLabel()),
                escape(selected.getEstimatedDelivery()),
                rows,
                note);

        return page("Your Quote", content);
    }

    private static String renderError(String message) {
        String content = """
                <header class="result-hero">
                  <p class="eyebrow"><span class="eyebrow-dot" aria-hidden="true"></span> Quote unavailable</p>
                  <h1>Let's try that <span>again.</span></h1>
                  <p class="subtitle">We could not create a quote from those details. Check the parcel information and try again.</p>
                </header>

                <section class="result-shell">
                  <div class="result-card">
                    <p class="error">%s</p>
                    <div class="result-actions">
                      <a class="btn btn-primary" href="/#quote">Back to the quote form <span aria-hidden="true">&rarr;</span></a>
                    </div>
                  </div>
                </section>
                """.formatted(escape(message == null ? "Unknown error." : message));

        return page("Quote Error", content);
    }

    private static String page(String title, String content) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <meta name="description" content="Waypoint Courier — compare Standard, Express, and Same-Day delivery with clear pricing and delivery windows.">
                  <meta name="theme-color" content="#f4f8fc">
                  <title>%s | WayPoint</title>
                  <link rel="icon" type="image/svg+xml" href="/favicon.svg">
                  <link rel="apple-touch-icon" href="/logo.svg">
                  <link rel="preload" href="/fonts/ibm-plex-sans.woff2" as="font" type="font/woff2" crossorigin>
                  <link rel="preload" href="/fonts/ibm-plex-serif-600.woff2" as="font" type="font/woff2" crossorigin>
                  <link rel="preload" href="/fonts/ibm-plex-serif-italic-500.woff2" as="font" type="font/woff2" crossorigin>
                  <link rel="stylesheet" href="/style.css">
                </head>
                <body>
                  <div class="bg-glow" aria-hidden="true"></div>

                  <header class="site-header">
                    <div class="header-inner">
                      <a class="brand" href="/" aria-label="Waypoint Courier home">
                        <img src="/logo.svg" alt="" width="38" height="38">
                        <span class="brand-word">
                          <span class="brand-name">WAYPOINT</span>
                          <span class="brand-sub">COURIER</span>
                        </span>
                      </a>
                      <nav class="nav" aria-label="Primary">
                        <a href="/#services">Services</a>
                        <a href="/#how">How it works</a>
                        <a class="nav-cta" href="/#quote">Get a quote</a>
                      </nav>
                    </div>
                  </header>

                  <main>
                    %s
                  </main>

                  <footer class="site-footer">
                    <div class="footer-main">
                      <div class="footer-brand">
                        <a class="brand" href="/" aria-label="Waypoint Courier home">
                          <img src="/logo.svg" alt="" width="38" height="38">
                          <span class="brand-word">
                            <span class="brand-name">WAYPOINT</span>
                            <span class="brand-sub">COURIER</span>
                          </span>
                        </a>
                        <p>Clear courier pricing for every parcel.</p>
                      </div>
                      <div class="footer-links">
                        <div>
                          <h4>Services</h4>
                          <a href="/#services">Standard</a>
                          <a href="/#services">Express</a>
                          <a href="/#services">Same-Day</a>
                        </div>
                        <div>
                          <h4>Company</h4>
                          <a href="/#services">Services</a>
                          <a href="/#how">How it works</a>
                          <a href="/#quote">Get a quote</a>
                        </div>
                        <div>
                          <h4>Contact</h4>
                          <p>hello@waypoint.com</p>
                          <p>Mon–Sat &middot; 9:00–19:00</p>
                        </div>
                      </div>
                    </div>
                    <div class="footer-bottom">
                      <p>&copy; 2026 Waypoint Courier. All rights reserved.</p>
                      <p>Fixed sample rates &middot; Built with Java</p>
                    </div>
                  </footer>
                </body>
                </html>
                """.formatted(escape(title), content);
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static void send(HttpExchange exchange, int status, String contentType, byte[] body)
            throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }
}
