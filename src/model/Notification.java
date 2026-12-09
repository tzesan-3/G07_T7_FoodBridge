package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

//A single notification message shown in a user's notification centre.
public class Notification {
    public static final String COMPLETED = "COMPLETED";     
    public static final String APPROVED = "APPROVED";       
    public static final String PENDING = "PENDING";         
    public static final String NEW_REQUEST = "NEW_REQUEST"; 
    public static final String INFO = "INFO";               
    public static final String ALERT = "ALERT";             
    public static final String REJECTED = "REJECTED";       
    public static final String CANCELLED = "CANCELLED";     

    private String notifID;
    private String userID;    
    private String type;       
    private String message;
    private String time;      
    private boolean read;

    public Notification(String notifID, String userID, String type,
                        String message, String time, boolean read) {
        this.notifID = notifID;
        this.userID = userID;
        this.type = type;
        this.message = message;
        this.time = time;
        this.read = read;
    }

    // Create a new notification stamped with the current time
    public Notification(String notifID, String userID, String type, String message) {
        this(notifID, userID, type, message,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")),
                false);
    }

    public String getNotifID() {
        return notifID;
    }

    public String getUserID() {
        return userID;
    }

    public String getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }

    public String getTime() {
        return time;
    }

    public boolean isRead() {
        return read;
    }

    public void markRead() {
        this.read = true;
    }

    // Colour name for the frontend
    public String getColor() {
        if (type.equals(COMPLETED) || type.equals(APPROVED)) {
            return "GREEN";
        }
        if (type.equals(PENDING)) {
            return "YELLOW";
        }
        if (type.equals(NEW_REQUEST) || type.equals(INFO)) {
            return "BLUE";
        }
        if (type.equals(ALERT) || type.equals(REJECTED)) {
            return "RED";
        }
        return "GREY";
    }

    // Type label shown to the user, e.g. NEW_REQUEST -> "New Request"
    public String getTypeLabel() {
        if (type.equals(COMPLETED)) {
            return "Completed";
        }
        if (type.equals(APPROVED)) {
            return "Approved";
        }
        if (type.equals(PENDING)) {
            return "Pending";
        }
        if (type.equals(NEW_REQUEST)) {
            return "New Request";
        }
        if (type.equals(INFO)) {
            return "Info";
        }
        if (type.equals(ALERT)) {
            return "Expiry Alert";
        }
        if (type.equals(REJECTED)) {
            return "Rejected";
        }
        if (type.equals(CANCELLED)) {
            return "Cancelled";
        }
        return type;
    }

    public String toFileString() {
        return notifID + "|" + userID + "|" + type + "|" + message + "|"
                + time + "|" + (read ? "1" : "0");
    }

    @Override
    public String toString() {
        return "[" + getTypeLabel() + "] " + message + " (" + time + ")";
    }
}
