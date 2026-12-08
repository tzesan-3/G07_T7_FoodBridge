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

/*
 * Real AI integration through the Gemini API (A7), called from the Java
 * backend as required by the project rules.
 *
 * Every public method has a rule-based fallback that is used when the
 * key is missing or the network is unavailable, so the application
 * always works - even offline during a demo.
 */
public class GeminiService {

    private String apiKey;
    private boolean available;
    private String lastError;

    public GeminiService() {
        loadApiKey();
    }

    private void loadApiKey() {
        available = false;
        apiKey = null;
        File file = new File("data/config.txt");
        if (!file.exists()) {
            lastError = "data/config.txt not found - using rule-based fallback";
            return;
        }
        try {
            Scanner reader = new Scanner(file);
            while (reader.hasNextLine()) {
                String line = reader.nextLine().trim();
                if (line.startsWith("GEMINI_API_KEY=") && line.length() > 15) {
                    apiKey = line.substring("GEMINI_API_KEY=".length()).trim();
                    break;
                }
            }
            reader.close();
            if (apiKey != null && !apiKey.isEmpty()) {
                available = true;
                lastError = null;
            } else {
                lastError = "GEMINI_API_KEY is empty in config.txt";
            }
        } catch (IOException e) {
            lastError = "Could not read config.txt: " + e.getMessage();
        }
    }

    // True when a key is configured
    public boolean isConfigured() {
        return available;
    }

    public String getLastError() {
        return lastError;
    }

    // ---------- Low-level API call ----------
    // Send a prompt to Gemini and return the plain-text answer.
    // Returns null on any failure (caller then uses its fallback).
    private String askGemini(String prompt) {
        if (!available) {
            return null;
        }
        HttpURLConnection conn = null;
        try {
            String model = "gemini-2.0-flash";
            URL url = new URL(
                    "https://generativelanguage.googleapis.com/v1beta/models/"
                            + model + ":generateContent?key=" + apiKey);

            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(15000);

            // Simple single-turn request. The prompt is JSON-escaped.
            String body = "{\"contents\":[{\"parts\":[{\"text\":"
                    + jsonEscape(prompt) + "}]}]}";

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            InputStream stream = status >= 400
                    ? conn.getErrorStream() : conn.getInputStream();

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            if (status >= 400) {
                lastError = "Gemini API error " + status;
                return null;
            }

            String answer = extractText(response.toString());
            if (answer == null || answer.isBlank()) {
                lastError = "Empty response from Gemini";
                return null;
            }
            return answer.trim();

        } catch (IOException e) {
            lastError = "Network error: " + e.getMessage();
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // Extract the first text part from the Gemini JSON response
    // without any external JSON library.
    private String extractText(String json) {
        String marker = "\"text\":\"";
        int start = json.indexOf(marker);
        if (start == -1) {
            return null;
        }
        start += marker.length();
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"' && json.charAt(i - 1) != '\\') {
                break;
            }
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                if (next == 'n') {
                    sb.append('\n');
                    i++;
                } else if (next == '"') {
                    sb.append('"');
                    i++;
                } else if (next == '\\') {
                    sb.append('\\');
                    i++;
                } else {
                    sb.append(c);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // Escape a string for embedding inside a JSON string value
    private String jsonEscape(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 32) {
                        // skip other control characters
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append("\"").toString();
    }

    // ---------- Feature 1: AI impact summary ----------
    // Input: the rule-based platform statistics (no personal data is sent:
    // no emails, no passwords, no user names - only aggregate numbers).

    public String getImpactSummary(String platformStats) {
        String prompt = "You are the AI assistant of FoodBridge, a food "
                + "donation platform in Malaysia. Write a short and warm "
                + "impact summary (3-4 sentences) for the admin dashboard "
                + "based ONLY on these platform statistics:\n"
                + platformStats
                + "\nDo not invent numbers. End with one suggestion to "
                + "improve food redistribution.";
        String answer = askGemini(prompt);
        if (answer != null) {
            return answer;
        }
        return "Impact summary (rule-based, Gemini unavailable):\n"
                + platformStats
                + "\nSuggestion: prioritise donations expiring within 3 days "
                + "in the next recipient notifications.";
    }

    // ---------- Feature 2: AI expiry urgency analysis ----------

    public String getExpiryAnalysis(String expirySummary) {
        String prompt = "You are the AI assistant of FoodBridge, a food "
                + "donation platform. Analyse this expiry situation of "
                + "listed donations (no personal data) and write 2-3 "
                + "sentences of practical advice for the admin:\n"
                + expirySummary
                + "\nFocus on which items need immediate action and why.";
        String answer = askGemini(prompt);
        if (answer != null) {
            return answer;
        }
        return "Expiry analysis (rule-based, Gemini unavailable): "
                + expirySummary
                + " Advice: ask recipients to collect red (1 day) items "
                + "first and move orange (2-3 days) items into tomorrow's "
                + "priority list.";
    }

    // ---------- Feature 3: AI assistant chatbox ----------
    // The assistant answers questions about the current platform state.

    public String chat(String userQuestion, String platformStats) {
        String prompt = "You are the AI assistant inside FoodBridge, a food "
                + "donation platform. The admin asks you questions. Answer "
                + "briefly (max 4 sentences) using the current platform "
                + "data below when relevant:\n" + platformStats
                + "\n\nAdmin question: " + userQuestion;
        String answer = askGemini(prompt);
        if (answer != null) {
            return answer;
        }
        return "Gemini is unavailable right now. Current platform data:\n"
                + platformStats;
    }

    // ---------- Feature 4: AI matching explanation ----------
    // Explains why a donation matches a community need.

    public String explainMatch(String donationInfo, String needInfo) {
        String prompt = "FoodBridge pairs food donations with community "
                + "needs. Explain in 1-2 friendly sentences why this "
                + "donation matches (or does not match) this community "
                + "request:\nDonation: " + donationInfo
                + "\nCommunity request: " + needInfo;
        String answer = askGemini(prompt);
        if (answer != null) {
            return answer;
        }
        return "Match explanation (rule-based): compare category, quantity "
                + "and location between " + donationInfo + " and " + needInfo
                + ".";
    }
}
