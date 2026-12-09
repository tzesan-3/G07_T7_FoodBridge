package webserver;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;

/**
 * Serves the frontend files (HTML/CSS/JS/images) from the web/ folder,
 * plus photos saved by the backend under data/photos/ and data/images/.
 *
 * Security: only files inside those two roots can be requested;
 * ".." path segments are rejected.
 */
public class StaticFiles implements HttpHandler {

    private final File webRoot;
    private final File dataRoot;

    public StaticFiles(File webRoot, File dataRoot) {
        this.webRoot = webRoot;
        this.dataRoot = dataRoot;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.contains("..")) {
                Http.sendError(ex, 400, "Invalid path.");
                return;
            }

            if (path.startsWith("/data/")) {
                serveFile(ex, new File(dataRoot, path.substring("/data/".length())));
                return;
            }

            if (path.equals("/")) {
                path = "/index.html";
            }
            serveFile(ex, new File(webRoot, path.substring(1)));
        } catch (Exception e) {
            Http.sendError(ex, 500, "Server error: " + e.getMessage());
        }
    }

    private void serveFile(HttpExchange ex, File file) throws IOException {
        if (!file.exists() || file.isDirectory()) {
            Http.sendError(ex, 404, "File not found: " + ex.getRequestURI().getPath());
            return;
        }
        String type = contentType(file.getName());
        byte[] bytes = Files.readAllBytes(file.toPath());
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String contentType(String name) {
        String n = name.toLowerCase();
        if (n.endsWith(".html") || n.endsWith(".htm")) {
            return "text/html; charset=utf-8";
        }
        if (n.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (n.endsWith(".js")) {
            return "text/javascript; charset=utf-8";
        }
        if (n.endsWith(".png")) {
            return "image/png";
        }
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (n.endsWith(".webp")) {
            return "image/webp";
        }
        if (n.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (n.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        if (n.endsWith(".txt")) {
            return "text/plain; charset=utf-8";
        }
        return "application/octet-stream";
    }
}
