package model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

//A community food request announcement
public class FoodAnnouncement {

    public static final String OPEN = "OPEN";
    public static final String FULFILLED = "FULFILLED";
    public static final String CLOSED = "CLOSED";

    private String annID;
    private String recipientID;
    private String foodName;
    private String category;
    private int quantityNeeded;
    private String area;       
    private String notes;      
    private String status;
    private String dateCreated; 

    public FoodAnnouncement(String annID, String recipientID, String foodName,
                            String category, int quantityNeeded, String area,
                            String notes, String status, String dateCreated) {
        this.annID = annID;
        this.recipientID = recipientID;
        this.foodName = foodName;
        this.category = category;
        this.quantityNeeded = quantityNeeded;
        this.area = area;
        this.notes = notes;
        this.status = status;
        this.dateCreated = dateCreated;
    }

    // Create a new OPEN announcement dated today
    public FoodAnnouncement(String annID, String recipientID, String foodName,
                            String category, int quantityNeeded, String area,
                            String notes) {
        this(annID, recipientID, foodName, category, quantityNeeded, area,
                notes, OPEN,
                LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
    }

    public String getAnnID() {
        return annID;
    }

    public String getRecipientID() {
        return recipientID;
    }

    public String getFoodName() {
        return foodName;
    }

    public String getCategory() {
        return category;
    }

    public int getQuantityNeeded() {
        return quantityNeeded;
    }

    public String getArea() {
        return area;
    }

    public String getNotes() {
        return notes;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDateCreated() {
        return dateCreated;
    }

    // Urgent: still open and needed in quantity
    public boolean isUrgent() {
        return OPEN.equals(status) && quantityNeeded >= 10;
    }

    public String toFileString() {
        return annID + "|" + recipientID + "|" + foodName + "|" + category + "|"
                + quantityNeeded + "|" + area + "|" + notes + "|" + status
                + "|" + dateCreated;
    }

    @Override
    public String toString() {
        return foodName + " (" + category + ") x" + quantityNeeded
                + " in " + area + " - " + status
                + " [requested by " + recipientID + "]";
    }
}
