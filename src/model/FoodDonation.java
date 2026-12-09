package model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;


public class FoodDonation {

    // Project-wide date format: dd-MM-yyyy (e.g. 08-12-2026).
    // STRICT resolving rejects impossible dates like 31-02-2026.
    public static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-uuuu")
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT);
    
    private String donationID;
    private String donorID;
    private String foodName;
    private String category;
    private int quantity;
    private int remainingQuantity;
    private String expiryDate;
    private String location;
    private String status;          // AVAILABLE, RESERVED, COMPLETED, EXPIRED
    private String description;     // optional details about the food (D3)
    private String photoPath;       // path of an uploaded food photo (B7)

    public FoodDonation(String donationID, String donorID, String foodName,
                        String category, int quantity, String expiryDate,
                        String location)
    {
        this(donationID, donorID, foodName, category, quantity,
                expiryDate, location, "");
    }

    // Full constructor with description (D3)
    public FoodDonation(String donationID, String donorID, String foodName,
                        String category, int quantity, String expiryDate,
                        String location, String description)
    {
        this.donationID = donationID;
        this.donorID = donorID;
        this.foodName = foodName;
        this.category = category;
        this.quantity = quantity;
        this.remainingQuantity = quantity;
        this.expiryDate = expiryDate;
        this.location = location;
        this.description = description == null ? "" : description;
        this.photoPath = "";
        this.status = "AVAILABLE";
    }

    // Rebuild a donation loaded from the file (donations.txt)
    public FoodDonation(String donationID, String donorID, String foodName,
                        String category, int quantity, int remainingQuantity,
                        String expiryDate, String location, String status,
                        String description)
    {
        this(donationID, donorID, foodName, category, quantity,
                remainingQuantity, expiryDate, location, status,
                description, "");
    }

    // Rebuild a donation with a photo path (B7, 11-field format)
    public FoodDonation(String donationID, String donorID, String foodName,
                        String category, int quantity, int remainingQuantity,
                        String expiryDate, String location, String status,
                        String description, String photoPath)
    {
        this.donationID = donationID;
        this.donorID = donorID;
        this.foodName = foodName;
        this.category = category;
        this.quantity = quantity;
        this.remainingQuantity = remainingQuantity;
        this.expiryDate = expiryDate;
        this.location = location;
        this.status = status;
        this.description = description == null ? "" : description;
        this.photoPath = photoPath == null ? "" : photoPath;
    }

    public String getDonationID(){ 
        return donationID; 
    }
    public String getDonorID(){
        return donorID;
    } 
    public String getFoodName(){ 
        return foodName; 
    }
    public String getCategory(){ 
        return category; 
    }
    public int getQuantity(){ 
        return quantity; 
    }
    public int getRemainingQuantity(){ 
        return remainingQuantity; 
    }
    public String getExpiryDate(){ 
        return expiryDate; 
    }
    public String getLocation(){ 
        return location; 
    }
    public String getStatus(){
        return status;
    }
    public String getDescription(){
        return description;
    }
    public String getPhotoPath(){
        return photoPath;
    }

    // ---------- Setters (for editing a listing) ----------
    public void setFoodName(String foodName){
        this.foodName = foodName;
    }
    public void setCategory(String category){
        this.category = category;
    }
    public void setExpiryDate(String expiryDate) {
        this.expiryDate = expiryDate;
    }
    public void setLocation(String location){
        this.location = location;
    }
    public void setDescription(String description) {
        // pipes are not allowed because they break the file format
        if (description == null) {
            this.description = "";
        } else {
            this.description = description
                    .replace("|", "/")
                    .replace("\n", " ")
                    .replace("\r", " ")
                    .trim();
        }
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath == null ? "" : photoPath.trim();
    }

    public void setRemainingQuantity(int remainingQuantity) {
        this.remainingQuantity = remainingQuantity;
    }

    public void setStatus(String status) {
        this.status = status;
    }


    public boolean reduceQuantity(int amountRequested) {
        if (amountRequested > 0 && amountRequested <= remainingQuantity) {
            remainingQuantity = remainingQuantity - amountRequested;

            if (remainingQuantity == 0) {
                status = "COMPLETED";
            } else {
                status = "RESERVED";
            }
            return true;
        }
        return false;
    }

    // Restore quantity if a request is cancelled or rejected
    public void restoreQuantity(int amountReturned) {
        if (status.equals("EXPIRED") || status.equals("COMPLETED")) {
            return; // expired or finished food never comes back
        }
        remainingQuantity = remainingQuantity + amountReturned;
        if (remainingQuantity == quantity) {
            status = "AVAILABLE";
        }
        else{
            status = "RESERVED";
        }
    }

    // ---------- Expiry urgency (A1) ----------

    // Days left until expiry (negative = already expired)
    public long getDaysUntilExpiry() {
        try {
            LocalDate expiry = LocalDate.parse(expiryDate, DATE_FORMAT);
            return ChronoUnit.DAYS.between(LocalDate.now(), expiry);
        } catch (Exception e) {
            return Long.MAX_VALUE; // unreadable date = never flag it
        }
    }

    // true if the expiry date has passed
    public boolean isExpired() {
        return getDaysUntilExpiry() < 0;
    }

    // Urgency level for colour labels: RED, ORANGE, GREEN, EXPIRED
    public String getExpiryUrgency() {
        if (isExpired()) {
            return "EXPIRED";
        }
        long days = getDaysUntilExpiry();
        if (days <= 1) {
            return "RED";      // expires today or tomorrow
        }
        if (days <= 3) {
            return "ORANGE";   // 2-3 days left
        }
        return "GREEN";        // more than 3 days left
    }

    // File format (11 fields):
    // donationID|donorID|foodName|category|quantity|remaining|expiry|location|status|description|photoPath
    public String toFileString() {
        return donationID + "|" + donorID + "|" + foodName + "|" + category + "|"
                + quantity + "|" + remainingQuantity + "|" + expiryDate + "|"
                + location + "|" + status + "|" + description + "|" + photoPath;
    }

    @Override
    public String toString() {
        return donationID + " | " + foodName + " (" + category + ") | Qty: "
                + remainingQuantity + "/" + quantity + " | Expiry: " + expiryDate
                + " | " + location + " | " + status
                + (description.isEmpty() ? "" : " | " + description);
    }
}

