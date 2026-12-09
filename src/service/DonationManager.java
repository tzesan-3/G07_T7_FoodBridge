package service;

import java.io.*;
import model.FoodDonation;
import model.Notification;
import exception.InvalidDonationException;
import java.time.LocalDate;

public class DonationManager {

    private FoodDonation[] donations;
    private int donationCount;
    private RequestManager requestManager;
    private NotificationManager notificationManager;

    public DonationManager() {
        donations = new FoodDonation[100];
        donationCount = 0;
    }

    public void setRequestManager(RequestManager manager) {
        this.requestManager = manager;
    }

    // Set by Main so donation events create notifications
    public void setNotificationManager(NotificationManager manager) {
        this.notificationManager = manager;
    }
    
    public String generateDonationID() {
        int nextID = donationCount + 1;
        return String.format("D%03d", nextID);
    }

    public FoodDonation addDonation(String donorID, String foodName,
                                    String category, int quantity,
                                    String expiryDate, String location)
            throws InvalidDonationException {
        return addDonation(donorID, foodName, category, quantity,
                expiryDate, location, "");
    }

    // Add a donation with a description (D3)
    public FoodDonation addDonation(String donorID, String foodName,
                                    String category, int quantity,
                                    String expiryDate, String location,
                                    String description)
            throws InvalidDonationException {
        return addDonation(donorID, foodName, category, quantity,
                expiryDate, location, description, null);
    }

    // Add a donation with a description and an uploaded photo (B7).
    // photo may be null: the donation then uses the category image.
    public FoodDonation addDonation(String donorID, String foodName,
                                    String category, int quantity,
                                    String expiryDate, String location,
                                    String description, java.io.File photo)
            throws InvalidDonationException {

        // --- Validation: food name ---
        if (foodName == null || foodName.isBlank()) {
            throw new InvalidDonationException("Food name cannot be empty.");
        }

        // --- Validation: category ---
        if (category == null || category.isBlank()) {
            throw new InvalidDonationException("Please select a food category.");
        }

        // --- Validation: quantity ---
        if (quantity <= 0) {
            throw new InvalidDonationException("Quantity must be greater than 0.");
        }

        // --- Validation: expiry date ---
        if (expiryDate == null || expiryDate.isBlank()) {
            throw new InvalidDonationException("Expiry date cannot be empty.");
        }
        if (!expiryDate.matches("\\d{2}-\\d{2}-\\d{4}")) {
            throw new InvalidDonationException(
                "Expiry date must be in format dd-mm-yyyy, e.g. 08-12-2026.");
        }
        try {
            LocalDate expiry = LocalDate.parse(expiryDate, FoodDonation.DATE_FORMAT);
            if (expiry.isBefore(LocalDate.now())) {
                throw new InvalidDonationException(
                    "Expiry date cannot be in the past.");
            }
        } catch (InvalidDonationException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidDonationException(
                "Invalid calendar date, e.g. 31-02-2026 does not exist.");
        }

        // --- Validation: collection location ---
        if (location == null || location.isBlank()) {
            throw new InvalidDonationException(
                "Collection location cannot be empty.");
        }

        
        
        // --- Validation: food name must not contain commas ---
        if (foodName.contains(",")) {
            throw new InvalidDonationException(
                "Please list one food per donation. Create separate donations for each food.");
        }

        // --- Check array capacity ---
        if (donationCount >= donations.length) {
            throw new InvalidDonationException(
                "Donation limit reached. Cannot add more donations.");
        }

        // --- Create and store the donation ---
        String donationID = generateDonationID();

        FoodDonation donation = new FoodDonation(
                donationID, donorID, foodName, category,
                quantity, expiryDate, location, description
        );

        // Store the uploaded photo, if any (B7). Validation happens
        // inside PhotoUploadService with clear error messages.
        if (photo != null) {
            PhotoUploadService photoService = new PhotoUploadService();
            String path = photoService.storePhoto(photo,
                    donationID + "_photo");
            donation.setPhotoPath(path);
        }

        donations[donationCount] = donation;
        donationCount++;

        saveDonations();

        // Notify the admin about the new listing
        if (notificationManager != null) {
            notificationManager.notify("admin", Notification.NEW_REQUEST,
                    "Donor " + donorID + " listed " + foodName + " ("
                            + quantity + " units, " + location + ") as "
                            + donationID + ".");
        }

        return donation;
    }

    public FoodDonation[] getDonationsByDonor(String donorID) {

        int matchCount = 0;

        for (int i = 0; i < donationCount; i++) {
            if (donations[i].getDonorID().equals(donorID)) {
                matchCount++;
            }
        }

        FoodDonation[] result = new FoodDonation[matchCount];
        int index = 0;

        for (int i = 0; i < donationCount; i++) {
            if (donations[i].getDonorID().equals(donorID)) {
                result[index] = donations[i];
                index++;
            }
        }

        return result;
    }

    public FoodDonation findDonationByID(String donationID) {

        for (int i = 0; i < donationCount; i++) {
            if (donations[i].getDonationID().equals(donationID)) {
                return donations[i];
            }
        }

        return null;
    }

    public boolean removeDonation(String donationID) {
        if (requestManager != null && requestManager.hasActiveRequestsFor(donationID)) {
            return false;
        }

        // Remember the details before the donation is removed,
        // so the activity notification can describe it
        String donorID = null;
        String foodName = null;
        for (int i = 0; i < donationCount; i++) {
            if (donations[i] != null && donations[i].getDonationID().equals(donationID)) {
                donorID = donations[i].getDonorID();
                foodName = donations[i].getFoodName();
                break;
            }
        }

        for (int i = 0; i < donationCount; i++) {

            if (donations[i].getDonationID().equals(donationID)) {

                for (int j = i; j < donationCount - 1; j++) {
                    donations[j] = donations[j + 1];
                }

                donations[donationCount - 1] = null;
                donationCount--;

                saveDonations();

                // Record the removal in the admin activity feed
                if (notificationManager != null && donorID != null) {
                    notificationManager.notify("admin", Notification.INFO,
                            "Donor " + donorID + " removed " + foodName
                                    + " (" + donationID + ").");
                }
                return true;
            }
        }

        return false;
    }

    public boolean saveDonations() {

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter("data/donations.txt"))) {

            for (int i = 0; i < donationCount; i++) {
                writer.write(donations[i].toFileString());
                writer.newLine();
            }
            return true;

        } catch (IOException e) {
            System.out.println("Error saving donations: " + e.getMessage());
            return false;
        }
    }

    // Load donations from donations.txt when the program starts
    public void loadDonations() {

        File file = new File("data/donations.txt");

        if (!file.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new FileReader(file))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] data = line.split("\\|", -1);

                // Accept old 9/10-field lines and new 11-field lines
                // with a description (D3) and photo path (B7)
                if (data.length >= 9) {

                    try {
                        FoodDonation donation = new FoodDonation(
                                data[0], data[1], data[2], data[3],
                                Integer.parseInt(data[4]),
                                Integer.parseInt(data[5]),
                                data[6], data[7], data[8],
                                data.length > 9 ? data[9] : "",
                                data.length > 10 ? data[10] : "");

                        donations[donationCount] = donation;
                        donationCount++;
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid donation record: " + line);
                    }
                } else {
                    System.out.println("Invalid donation format: " + line);
                }
            }

        } catch (IOException e) {
            System.out.println("Error loading donations: " + e.getMessage());
        }
    }
    
    // Get all donations that recipients can still request: remaining > 0, status AVAILABLE or RESERVED, not expired
    public FoodDonation[] getAvailableDonations() {

        LocalDate today = LocalDate.now();

        int matchCount = 0;

        for (int i = 0; i < donationCount; i++) {
            if (isAvailableForRequest(donations[i], today)) {
                matchCount++;
            }
        }

        FoodDonation[] result = new FoodDonation[matchCount];
        int index = 0;

        for (int i = 0; i < donationCount; i++) {
            if (isAvailableForRequest(donations[i], today)) {
                result[index] = donations[i];
                index++;
            }
        }

        return result;
    }

    // Check whether one donation is still requestable
    private boolean isAvailableForRequest(FoodDonation donation, LocalDate today) {

        if (donation.getRemainingQuantity() <= 0) {
            return false;
        }

        String status = donation.getStatus();
        if (!status.equals("AVAILABLE") && !status.equals("RESERVED")) {
            return false;
        }
        
        try {
            LocalDate expiry = LocalDate.parse(donation.getExpiryDate(), FoodDonation.DATE_FORMAT);
            if (expiry.isBefore(today)) {
                return false;
            }
        } catch (Exception e) {
            return false;   
        }

        return true;
    }
    
    // Get ALL donations (for admin dashboard and AI matching)
    public FoodDonation[] getAllDonations() {
        FoodDonation[] result = new FoodDonation[donationCount];
        for (int i = 0; i < donationCount; i++) {
            result[i] = donations[i];
        }
        return result;
    }

    // Filter donations by category (A8, admin manage donations screen).
    // Category "All" or blank returns everything.
    public FoodDonation[] getDonationsByCategory(String category) {
        if (category == null || category.isBlank()
                || category.equalsIgnoreCase("All")) {
            return getAllDonations();
        }
        FoodDonation[] all = new FoodDonation[donationCount];
        int n = 0;
        for (int i = 0; i < donationCount; i++) {
            if (donations[i] != null
                    && donations[i].getCategory().equalsIgnoreCase(category)) {
                all[n] = donations[i];
                n++;
            }
        }
        FoodDonation[] result = new FoodDonation[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[i];
        }
        return result;
    }

    // ---------- Search and expiry filter (D2, donor donations screen) ----------

    // Search donations by food name (case-insensitive, partial match).
    // Blank query returns everything.
    public FoodDonation[] searchDonations(String query) {
        return searchDonations(query, false);
    }

    // Location-aware search (B6): when includeLocation is true the query
    // also matches the collection location (e.g. "PJ" finds food in
    // Petaling Jaya), not just the food name.
    public FoodDonation[] searchDonations(String query, boolean includeLocation) {
        if (query == null || query.isBlank()) {
            return getAllDonations();
        }
        String q = query.trim().toLowerCase();
        FoodDonation[] all = new FoodDonation[donationCount];
        int n = 0;
        for (int i = 0; i < donationCount; i++) {
            if (donations[i] == null) {
                continue;
            }
            boolean nameMatch = donations[i].getFoodName().toLowerCase().contains(q);
            boolean locationMatch = includeLocation
                    && donations[i].getLocation().toLowerCase().contains(q);
            if (nameMatch || locationMatch) {
                all[n] = donations[i];
                n++;
            }
        }
        FoodDonation[] result = new FoodDonation[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[i];
        }
        return result;
    }

    // Filter donations by expiry: returns donations whose expiry date is
    // ON OR BEFORE the given date (dd-MM-yyyy). Blank or invalid date
    // returns everything.
    public FoodDonation[] getDonationsExpiringBy(String dateString) {
        if (dateString == null || dateString.isBlank()) {
            return getAllDonations();
        }
        java.time.LocalDate cutoff;
        try {
            cutoff = java.time.LocalDate.parse(dateString, model.FoodDonation.DATE_FORMAT);
        } catch (Exception e) {
            return getAllDonations();
        }
        FoodDonation[] all = new FoodDonation[donationCount];
        int n = 0;
        for (int i = 0; i < donationCount; i++) {
            if (donations[i] == null) {
                continue;
            }
            try {
                java.time.LocalDate expiry = java.time.LocalDate.parse(
                        donations[i].getExpiryDate(), model.FoodDonation.DATE_FORMAT);
                if (!expiry.isAfter(cutoff)) {
                    all[n] = donations[i];
                    n++;
                }
            } catch (Exception e) {
                // unreadable expiry date: skip the donation
            }
        }
        FoodDonation[] result = new FoodDonation[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[i];
        }
        return result;
    }

    // ---------- Expiry rule (A1) ----------

    // Expiry reminder scan for recipients (B6): finds donations that are
    // RESERVED (someone has a pending request on them) and reach RED
    // urgency (expires within 1 day). Returns them so callers can notify
    // every recipient with a pending request on that donation.
    public FoodDonation[] getUrgentReservedDonations() {
        FoodDonation[] all = new FoodDonation[donationCount];
        int n = 0;
        for (int i = 0; i < donationCount; i++) {
            FoodDonation d = donations[i];
            if (d == null) {
                continue;
            }
            if ("RESERVED".equals(d.getStatus())
                    && "RED".equals(d.getExpiryUrgency())) {
                all[n] = d;
                n++;
            }
        }
        FoodDonation[] result = new FoodDonation[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[i];
        }
        return result;
    }

    public FoodDonation[] markExpiredDonations() {
        FoodDonation[] newlyExpired = new FoodDonation[donationCount];
        int n = 0;

        for (int i = 0; i < donationCount; i++) {
            FoodDonation d = donations[i];
            if (d == null) {
                continue;
            }
            if (d.isExpired() && !d.getStatus().equals("EXPIRED")
                    && !d.getStatus().equals("COMPLETED")) {
                d.setStatus("EXPIRED");
                newlyExpired[n] = d;
                n++;
            }
        }

        if (n > 0) {
            saveDonations();
        }

        FoodDonation[] result = new FoodDonation[n];
        for (int i = 0; i < n; i++) {
            result[i] = newlyExpired[i];
        }
        return result;
    }

    // All donations with status EXPIRED (for the admin expired list)
    public FoodDonation[] getExpiredDonations() {
        FoodDonation[] all = new FoodDonation[donationCount];
        int n = 0;
        for (int i = 0; i < donationCount; i++) {
            if (donations[i] != null && donations[i].getStatus().equals("EXPIRED")) {
                all[n] = donations[i];
                n++;
            }
        }
        FoodDonation[] result = new FoodDonation[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[n - 1 - i];   // most recently added first
        }
        return result;
    }

}
