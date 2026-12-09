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
    private int quantityReceived;  // donated towards this need so far (B4)
    private String photoPath;      // AI-searched reference photo (empty if none)

    public FoodAnnouncement(String annID, String recipientID, String foodName,
                            String category, int quantityNeeded, String area,
                            String notes, String status, String dateCreated) {
        this(annID, recipientID, foodName, category, quantityNeeded, area,
                notes, status, dateCreated, 0);
    }

    // Full constructor with received quantity (B4)
    public FoodAnnouncement(String annID, String recipientID, String foodName,
                            String category, int quantityNeeded, String area,
                            String notes, String status, String dateCreated,
                            int quantityReceived) {
        this.annID = annID;
        this.recipientID = recipientID;
        this.foodName = foodName;
        this.category = category;
        this.quantityNeeded = quantityNeeded;
        this.area = area;
        this.notes = notes;
        this.status = status;
        this.dateCreated = dateCreated;
        this.quantityReceived = quantityReceived < 0 ? 0 : quantityReceived;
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

    // ---------- Partial fulfilment (B4) ----------

    public int getQuantityReceived() {
        return quantityReceived;
    }

    // Units still needed = original need minus everything donated so far
    public int getQuantityRemaining() {
        int remaining = quantityNeeded - quantityReceived;
        return remaining < 0 ? 0 : remaining;
    }

    // Progress fraction 0..1 for progress bars
    public double getProgress() {
        if (quantityNeeded <= 0) {
            return 0;
        }
        double p = (double) quantityReceived / quantityNeeded;
        return p > 1 ? 1 : p;
    }

    // Record donated quantity towards this need. Returns true when the
    // announcement just became fully fulfilled. The caller persists
    // and notifies.
    public boolean recordDonation(int quantity) {
        if (quantity <= 0 || !OPEN.equals(status)) {
            return false;
        }
        quantityReceived += quantity;
        if (quantityReceived >= quantityNeeded) {
            quantityReceived = quantityNeeded;
            status = FULFILLED;
            return true;   // just completed
        }
        return false;
    }

    // File format (10 fields):
    // annID|recipientID|foodName|category|qtyNeeded|area|notes|status|date|qtyReceived
    public String toFileString() {
        return annID + "|" + recipientID + "|" + foodName + "|" + category + "|"
                + quantityNeeded + "|" + area + "|" + notes + "|" + status
                + "|" + dateCreated + "|" + quantityReceived + "|" + (photoPath == null ? "" : photoPath);
    }

    @Override
    public String toString() {
        return foodName + " (" + category + ") x" + quantityNeeded
                + " in " + area + " - " + status
                + " [requested by " + recipientID + "]"
                + (quantityReceived > 0 ? " received " + quantityReceived
                        + "/" + quantityNeeded : "");
    }

    public void setQuantityReceived(int quantityReceived) {
        this.quantityReceived = quantityReceived < 0 ? 0 : quantityReceived;
        if (status.equals(FULFILLED) && quantityReceived < quantityNeeded) {
            status = OPEN;
        }
        if (quantityReceived >= quantityNeeded && OPEN.equals(status)) {
            quantityReceived = quantityNeeded;
            status = FULFILLED;
        }
    }

    public String getPhotoPath() {
        return photoPath == null ? "" : photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath == null ? "" : photoPath;
    }
}
