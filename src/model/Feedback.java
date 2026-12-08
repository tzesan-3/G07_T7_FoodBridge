package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/*
 * Community feedback about the platform.
 * Every user can rate FoodBridge with 1-5 stars and leave a comment.
 */
public class Feedback {

    private String fbID;
    private String userID;
    private int rating;      
    private String comment;
    private String time;     

    public Feedback(String fbID, String userID, int rating,
                    String comment, String time) {
        this.fbID = fbID;
        this.userID = userID;
        this.rating = rating;
        this.comment = comment;
        this.time = time;
    }

    // Create a new feedback entry stamped with the current time
    public Feedback(String fbID, String userID, int rating, String comment) {
        this(fbID, userID, rating, comment,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")));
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

    // Rating label for display, e.g. 5 -> "★★★★★"
    public String getStars() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rating; i++) {
            sb.append("★");
        }
        return sb.toString();
    }

    public String toFileString() {
        return fbID + "|" + userID + "|" + rating + "|" + comment + "|" + time;
    }

    @Override
    public String toString() {
        return getStars() + " by " + userID + " on " + time
                + (comment.isEmpty() ? "" : ": \"" + comment + "\"");
    }
}
