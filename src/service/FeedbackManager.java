package service;

import model.Feedback;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

public class FeedbackManager {

    private Feedback[] feedbacks = new Feedback[500];
    private int count = 0;
    private String fileName = "data/feedback.txt";

    public FeedbackManager() {
        loadFeedbacks();
    }

    // Generate the next unique feedback ID (F001, F002, ...)
    private String generateFbID() {
        int number = 1;
        String id;
        while (true) {
            id = String.format("F%03d", number);
            if (findIndex(id) == -1) {
                return id;
            }
            number++;
        }
    }

    // Submit feedback: 1-5 stars, a topic category and an optional comment.
    // Throws IllegalArgumentException on invalid input so the GUI layer
    // can show a clear message (reuses exception handling marks).
    public Feedback submitFeedback(String userID, int rating, String comment)
            throws IllegalArgumentException {
        return submitFeedback(userID, rating, comment, Feedback.CAT_OTHER);
    }

    // Submit feedback with a category (B1)
    public Feedback submitFeedback(String userID, int rating, String comment,
                                   String category)
            throws IllegalArgumentException {

        if (userID == null || userID.isBlank()) {
            throw new IllegalArgumentException("User is required to leave feedback.");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars.");
        }
        if (category != null && !category.isBlank()
                && !Feedback.isValidCategory(category)) {
            throw new IllegalArgumentException(
                    "Category must be one of: Collection, Food Quality, "
                            + "Communication, Suggestion, Complaint, Other.");
        }
        if (comment == null) {
            comment = "";
        }
        comment = comment.replace("|", "/").trim();
        if (count >= feedbacks.length) {
            throw new IllegalArgumentException("Feedback storage is full.");
        }

        Feedback fb = Feedback.createNow(generateFbID(), userID, rating,
                comment, category);
        feedbacks[count] = fb;
        count++;
        saveFeedbacks();
        return fb;
    }

    // ---------- Queries ----------

    // All feedback, newest first (for the admin feedback screen)
    public Feedback[] getAllFeedback() {
        Feedback[] result = new Feedback[count];
        for (int i = 0; i < count; i++) {
            result[i] = feedbacks[count - 1 - i];   // newest first
        }
        return result;
    }

    // Feedback submitted by one user, newest first
    public Feedback[] getFeedbackByUser(String userID) {
        Feedback[] all = new Feedback[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (feedbacks[i] != null && feedbacks[i].getUserID().equals(userID)) {
                all[n] = feedbacks[i];
                n++;
            }
        }
        Feedback[] result = new Feedback[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[n - 1 - i];
        }
        return result;
    }

    // Average star rating, e.g. 4.25; 0 when there is no feedback yet
    public double getAverageRating() {
        if (count == 0) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < count; i++) {
            total += feedbacks[i].getRating();
        }
        return Math.round(total * 100.0 / count) / 100.0;
    }

    // Count by star level, index 0 = 1 star ... index 4 = 5 stars (chart data)
    public int[] getRatingCounts() {
        int[] counts = new int[5];
        for (int i = 0; i < count; i++) {
            int r = feedbacks[i].getRating();
            if (r >= 1 && r <= 5) {
                counts[r - 1]++;
            }
        }
        return counts;
    }

    public int getFeedbackCount() {
        return count;
    }

    // ---------- Admin review actions (B2) ----------

    // Mark one feedback as reviewed (admin action)
    public boolean markReviewed(String fbID) {
        int index = findIndex(fbID);
        if (index == -1) {
            return false;
        }
        feedbacks[index].markReviewed();
        return saveFeedbacks();
    }

    // Only unreviewed feedback, newest first (the admin's review queue)
    public Feedback[] getUnreviewedFeedback() {
        Feedback[] all = new Feedback[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (feedbacks[i] != null && !feedbacks[i].isReviewed()) {
                all[n] = feedbacks[i];
                n++;
            }
        }
        Feedback[] result = new Feedback[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[n - 1 - i];   // newest first
        }
        return result;
    }

    public int countUnreviewed() {
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (feedbacks[i] != null && !feedbacks[i].isReviewed()) {
                n++;
            }
        }
        return n;
    }

    // Count by category (chart data for the admin analytics).
    // Rows: {category, count} in Feedback.getCategories() order.
    public String[][] getCategoryCounts() {
        String[] categories = Feedback.getCategories();
        String[][] result = new String[categories.length][2];
        for (int c = 0; c < categories.length; c++) {
            int n = 0;
            for (int i = 0; i < count; i++) {
                if (feedbacks[i] != null
                        && feedbacks[i].getCategory().equalsIgnoreCase(categories[c])) {
                    n++;
                }
            }
            result[c][0] = categories[c];
            result[c][1] = String.valueOf(n);
        }
        return result;
    }

    // ---------- Feedback-unlock rule (R2) ----------

    // Set by Main so the unlock rule can check completed requests
    private RequestManager requestManager;

    public void setRequestManager(RequestManager manager) {
        this.requestManager = manager;
    }

    // True when the user may leave feedback: they must have received
    // food at least once (>= 1 Completed request). The frontend uses
    // this to enable or disable the feedback form.
    public boolean canLeaveFeedback(String userID) {
        if (requestManager == null) {
            return false;
        }
        model.DonationRequest[] mine =
                requestManager.getRecipientRequests(userID);
        for (int i = 0; i < mine.length; i++) {
            if (mine[i] != null && "Completed".equals(mine[i].getStatus())) {
                return true;
            }
        }
        return false;
    }

    private int findIndex(String fbID) {
        for (int i = 0; i < count; i++) {
            if (feedbacks[i] != null && feedbacks[i].getFbID().equals(fbID)) {
                return i;
            }
        }
        return -1;
    }

    // ---------- File I/O ----------

    public boolean saveFeedbacks() {
        File tempFile = new File(fileName + ".tmp");
        try {
            FileWriter writer = new FileWriter(tempFile);
            try {
                for (int i = 0; i < count; i++) {
                    writer.write(feedbacks[i].toFileString() + "\n");
                }
            } finally {
                writer.close();
            }
            java.nio.file.Files.move(
                    tempFile.toPath(),
                    new File(fileName).toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
            );
            return true;
        } catch (IOException e) {
            System.out.println("Error saving feedback: " + e.getMessage());
            return false;
        }
    }

    public void loadFeedbacks() {
        count = 0;
        File file = new File(fileName);
        if (!file.exists()) {
            return;
        }
        try {
            Scanner reader = new Scanner(file);
            while (reader.hasNextLine() && count < feedbacks.length) {
                String line = reader.nextLine();
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] data = line.split("\\|", -1);
                // New 7-field format: ...|category|reviewed
                // Old 5-field lines load with category "Other", not reviewed
                if (data.length == 7 || data.length == 5) {
                    try {
                        int rating = Integer.parseInt(data[2]);
                        if (rating < 1 || rating > 5) {
                            System.out.println("Invalid feedback rating: " + line);
                            continue;
                        }
                        // Validate the stored timestamp so bad lines are skipped
                        LocalDateTime.parse(data[4],
                                DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
                        String category = data.length == 7 ? data[5] : Feedback.CAT_OTHER;
                        boolean reviewed = data.length == 7 && data[6].equals("1");
                        feedbacks[count] = new Feedback(
                                data[0], data[1], rating, data[3], data[4],
                                category, reviewed);
                        count++;
                    } catch (Exception e) {
                        System.out.println("Invalid feedback record: " + line);
                    }
                } else {
                    System.out.println("Invalid feedback format: " + line);
                }
            }
            reader.close();
            System.out.println("Total feedback loaded: " + count);
        } catch (IOException e) {
            System.out.println("Error loading feedback: " + e.getMessage());
        }
    }
}
