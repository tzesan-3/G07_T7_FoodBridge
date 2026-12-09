package service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class FoodImageService {

    private String serpKey;
    private String lastError;

    public FoodImageService() {
        loadSerpKey();
    }

    // Read the SerpAPI key from data/config.txt (same file as Gemini)
    private void loadSerpKey() {
        serpKey = null;
        File file = new File("data/config.txt");
        if (!file.exists()) {
            return;
        }
        try {
            Scanner reader = new Scanner(file);
            while (reader.hasNextLine()) {
                String line = reader.nextLine().trim();
                if (line.startsWith("SERP_API_KEY=") && line.length() > 13) {
                    serpKey = line.substring("SERP_API_KEY=".length()).trim();
                    break;
                }
            }
            reader.close();
        } catch (IOException e) {
            lastError = "Could not read config.txt: " + e.getMessage();
        }
    }

    public boolean isSerpConfigured() {
        return serpKey != null && !serpKey.isEmpty();
    }

    public String getLastError() {
        return lastError;
    }

    public String getImageFor(String foodName, String category) {
        String bundled = getBundledCategoryImage(category);
        if (bundled != null) {
            return bundled;
        }
        return "data/images/placeholder.jpg";
    }

    // Image priority with an uploaded photo (B7):
    //   1. photo the donor uploaded for this donation (if any)
    //   2. bundled category image (offline default)
    //   3. placeholder
    public String getImageFor(model.FoodDonation donation) {
        String uploaded = donation.getPhotoPath();
        if (uploaded != null && !uploaded.isBlank()
                && new File(uploaded).exists()) {
            return uploaded;
        }
        return getImageFor(donation.getFoodName(), donation.getCategory());
    }

    // Enhanced priority with an uploaded photo (B7):
    //   1. photo the donor uploaded (if any)
    //   2. SerpAPI exact-food photo (when key + network available)
    //   3. bundled category image, then placeholder
    public String getEnhancedImageFor(model.FoodDonation donation) {
        String uploaded = donation.getPhotoPath();
        if (uploaded != null && !uploaded.isBlank()
                && new File(uploaded).exists()) {
            return uploaded;   // donor's own photo always wins
        }
        return getEnhancedImageFor(donation.getFoodName(),
                donation.getCategory());
    }

    public String getEnhancedImageFor(String foodName, String category) {
        if (isSerpConfigured()) {
            String url = searchImage(foodName);
            if (url != null) {
                return url;
            }
        }
        return getImageFor(foodName, category);
    }

    // ---------- Layer 1: SerpAPI ----------
    private String searchImage(String foodName) {
        HttpURLConnection conn = null;
        try {
            String query = URLEncoder.encode(
                    foodName + " food photo", StandardCharsets.UTF_8);
            URL url = new URL(
                    "https://serpapi.com/search.json?engine=google_images&q="
                            + query + "&tbm=isch&num=1&key=" + serpKey);

            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(15000);

            int status = conn.getResponseCode();
            if (status >= 400) {
                lastError = "SerpAPI error " + status
                        + (status == 429 ? " (quota exhausted)" : "");
                return null;
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            return extractFirstThumbnail(response.toString());

        } catch (IOException e) {
            lastError = "Network error: " + e.getMessage();
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // Extract the first image URL from the SerpAPI JSON response
    // without any external JSON library. Prefers the full-resolution
    // "original" image; falls back to the small "thumbnail" only if
    // no original URL is present.
    private String extractFirstThumbnail(String json) {
        String original = extractFirstStringField(json, "original");
        if (original != null) {
            return original;
        }
        return extractFirstStringField(json, "thumbnail");
    }

    // Return the first value of the given JSON string field, handling
    // SerpAPI's pretty-printed output ("field": "value").
    private String extractFirstStringField(String json, String field) {
        String marker = "\"" + field + "\"";
        int idx = json.indexOf(marker);
        if (idx == -1) {
            return null;
        }
        int colon = json.indexOf(':', idx + marker.length());
        if (colon == -1) {
            return null;
        }
        int start = colon + 1;
        while (start < json.length()
                && (json.charAt(start) == ' ' || json.charAt(start) == '\n'
                    || json.charAt(start) == '\r' || json.charAt(start) == '\t')) {
            start++;
        }
        if (start >= json.length() || json.charAt(start) != '"') {
            return null;
        }
        start++;
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') {
                break;
            }
            if (c == '\\' && i + 1 < json.length()) {
                // JSON escape, e.g. \/ -> /
                char next = json.charAt(i + 1);
                if (next == '/') {
                    sb.append('/');
                } else if (next == '"') {
                    sb.append('"');
                } else if (next == '\\') {
                    sb.append('\\');
                } else {
                    sb.append(next);
                }
                i++;
            } else {
                sb.append(c);
            }
        }
        String result = sb.toString();
        return result.isEmpty() ? null : result;
    }

    // ---------- Layer 2: bundled category images ----------
    private static final String[] CATEGORIES = {
            "Grains", "Bakery", "Fruits", "Vegetables", "Dairy",
            "Cooked Food", "Canned Food", "Drinks", "Other"
    };

    public String getBundledCategoryImage(String category) {
        if (category == null || category.isBlank()) {
            return fileOrNull("data/images/other.jpg");
        }
        String file = "data/images/"
                + category.trim().toLowerCase().replace(" ", "_") + ".jpg";
        return fileOrNull(file);
    }

    // Check the bundled file exists; return null otherwise
    private String fileOrNull(String path) {
        if (new File(path).exists()) {
            return path;
        }
        return null;
    }
}
