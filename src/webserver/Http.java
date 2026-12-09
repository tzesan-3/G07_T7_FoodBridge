package webserver;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Small helpers shared by all handlers: reading request bodies,
 * writing JSON/error responses and sending static files.
 */
public final class Http {

    private Http() {
    }

    public static byte[] readBody(HttpExchange ex) throws IOException {
        try (java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int n;
            java.io.InputStream in = ex.getRequestBody();
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }

    /** Parses the request body as JSON; empty bodies become an empty object. */
    public static Json.JsonObj readJson(HttpExchange ex) throws IOException {
        byte[] body = readBody(ex);
        String text = new String(body, StandardCharsets.UTF_8).trim();
        if (text.isEmpty()) {
            return new Json.JsonObj();
        }
        Object parsed = Json.parse(text);
        if (parsed instanceof Json.JsonObj) {
            return (Json.JsonObj) parsed;
        }
        throw new IllegalArgumentException("Request body must be a JSON object.");
    }

    public static void sendJson(HttpExchange ex, int status, String json)
            throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    public static void sendError(HttpExchange ex, int status, String message)
            throws IOException {
        sendJson(ex, status, Json.object(new String[][]{
                {"error", Json.str(message == null ? "Request failed." : message)}
        }));
    }

    public static void ok(HttpExchange ex, String json) throws IOException {
        sendJson(ex, 200, json);
    }

    /** Extracts a query parameter from the request URI, or null. */
    public static String query(HttpExchange ex, String name) {
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) {
            return null;
        }
        String[] pairs = raw.split("&");
        for (int i = 0; i < pairs.length; i++) {
            String[] kv = pairs[i].split("=", 2);
            if (kv.length == 2 && kv[0].equals(name)) {
                return urlDecode(kv[1]);
            }
        }
        return null;
    }

    public static String urlDecode(String s) {
        if (s == null) {
            return null;
        }
        return java.net.URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    /**
     * Converts a browser date input (yyyy-MM-dd) into the backend's
     * dd-MM-yyyy format. Already-dd-MM-yyyy values pass through unchanged,
     * so both formats are accepted at the web boundary.
     */
    public static String toBackendDate(String date) {
        if (date == null) {
            return null;
        }
        date = date.trim();
        if (date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return date.substring(8, 10) + "-" + date.substring(5, 7) + "-"
                    + date.substring(0, 4);
        }
        return date;
    }
}
