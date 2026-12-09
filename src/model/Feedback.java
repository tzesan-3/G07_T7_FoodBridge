package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/*
 * Community feedback about the platform.
 * Every user can rate FoodBridge with 1-5 stars, pick a topic category
 * and leave a comment. The admin can mark feedback as reviewed.
 *
 * File format (pipe-separated, 7 fields):
 *   fbID|userID|rating|comment|time|category|reviewed
 * Example:
 *   F001|U003|5|Great platform, food was easy to collect.|08-12-2026 21:15|Collection|0
 *
 * Old 5-field lines (before categories existed) still load:
 * they default to category "Other" and reviewed = false.
 */
public class Feedback {

    // Feedback topic categories
    public static final String CAT_COLLECTION = "Collection";
    public static final String CAT_FOOD_QUALITY = "Food Quality";
    public static final String CAT_COMMUNICATION = "Communication";
    public static final String CAT_SUGGESTION = "Suggestion";
    public static final String CAT_COMPLAINT = "Complaint";
    public static final String CAT_OTHER = "Other";

    private String fbID;
    private String userID;
    private int rating;      // 1 to 5 stars
    private String comment;
    private String time;     // "dd-MM-yyyy HH:mm"
    private String category; // one of the CAT_ constants
    private boolean reviewed;// true after the admin marks it reviewed

    public Feedback(String fbID, String userID, int rating,
                    String comment, String time, String category,
                    boolean reviewed) {
        this.fbID = fbID;
        this.userID = userID;
        this.rating = rating;
        this.comment = comment;
        this.time = time;
        this.category = category == null || category.isBlank()
                ? CAT_OTHER : category;
        this.reviewed = reviewed;
    }

    // Old 5-field format: no category, not reviewed
    public Feedback(String fbID, String userID, int rating,
                    String comment, String time) {
        this(fbID, userID, rating, comment, time, CAT_OTHER, false);
    }

    // Create a new feedback entry stamped with the current time,
    // with a category, not yet reviewed
    public static Feedback createNow(String fbID, String userID, int rating,
                                     String comment, String category) {
        return new Feedback(fbID, userID, rating, comment,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")),
                category, false);
    }

    public String getFbID() {
        return fbID;
    }

    public String getUserID() {
        return userID;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public String getTime() {
        return time;
    }

    public String getCategory() {
        return category;
    }

    public boolean isReviewed() {
        return reviewed;
    }

    // Admin action: mark this feedback as reviewed
    public void markReviewed() {
        this.reviewed = true;
    }

    // All valid category names (for dropdowns and validation)
    public static String[] getCategories() {
        return new String[]{
                CAT_COLLECTION, CAT_FOOD_QUALITY, CAT_COMMUNICATION,
                CAT_SUGGESTION, CAT_COMPLAINT, CAT_OTHER};
    }

    public static boolean isValidCategory(String category) {
        String[] all = getCategories();
        for (int i = 0; i < all.length; i++) {
            if (all[i].equalsIgnoreCase(category)) {
                return true;
            }
        }
        return false;
    }

    // Rating label for display, e.g. 5 -> "★★★★★"
    public String getStars() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rating; i++) {
            sb.append("★");
        }
        return sb.toString();
    }

    public String toFileString() {
        return fbID + "|" + userID + "|" + rating + "|" + comment + "|"
                + time + "|" + category + "|" + (reviewed ? "1" : "0");
    }

    @Override
    public String toString() {
        return getStars() + " by " + userID + " on " + time
                + " [" + category + (reviewed ? ", reviewed" : "") + "]"
                + (comment.isEmpty() ? "" : ": \"" + comment + "\"");
    }
}
