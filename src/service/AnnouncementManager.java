package service;

import model.FoodAnnouncement;
import model.Notification;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;


public class AnnouncementManager {

    private FoodAnnouncement[] announcements = new FoodAnnouncement[500];
    private int count = 0;
    private String fileName = "data/announcements.txt";

    private NotificationManager notificationManager;

    // Optional wiring so announcements create notifications
    public void setNotificationManager(NotificationManager manager) {
        this.notificationManager = manager;
    }

    public AnnouncementManager() {
        loadAnnouncements();
    }

    // Generate the next unique announcement ID (A001, A002, ...)
    private String generateAnnID() {
        int number = 1;
        String id;
        while (true) {
            id = String.format("A%03d", number);
            if (findIndex(id) == -1) {
                return id;
            }
            number++;
        }
    }

    // ---------- Recipient: post / close ----------

    // Post a new community food request. Returns the created announcement.
    // Throws IllegalArgumentException on invalid input so the GUI can
    // show a clear message.
    public FoodAnnouncement postAnnouncement(String recipientID, String foodName,
                                             String category, int quantityNeeded,
                                             String area, String notes)
            throws IllegalArgumentException {

        if (recipientID == null || recipientID.isBlank()) {
            throw new IllegalArgumentException("Recipient is required.");
        }
        if (foodName == null || foodName.isBlank()) {
            throw new IllegalArgumentException("Food name cannot be empty.");
        }
        if (foodName.contains(",")) {
            throw new IllegalArgumentException(
                    "Please list one food per request. Create separate requests for each food.");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Please select a food category.");
        }
        if (quantityNeeded <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if (area == null || area.isBlank()) {
            throw new IllegalArgumentException("Collection area cannot be empty.");
        }
        if (notes == null) {
            notes = "";
        }
        notes = notes.replace("|", "/").trim();
        if (count >= announcements.length) {
            throw new IllegalArgumentException("Announcement storage is full.");
        }

        FoodAnnouncement ann = new FoodAnnouncement(generateAnnID(),
                recipientID, foodName.trim(), category, quantityNeeded,
                area.trim(), notes);
        announcements[count] = ann;
        count++;
        saveAnnouncements();

        // Notify the admin: a new community need appeared on the board
        if (notificationManager != null) {
            notificationManager.notify("admin", Notification.INFO,
                    "Recipient " + recipientID + " needs " + foodName + " ("
                            + quantityNeeded + " units, " + area + ") as "
                            + ann.getAnnID() + ".");
        }

        return ann;
    }

    // Close an announcement (recipient no longer needs the food)
    public boolean closeAnnouncement(String annID, String recipientID)
            throws IllegalArgumentException {

        int index = findIndex(annID);
        if (index == -1) {
            throw new IllegalArgumentException("Announcement not found.");
        }
        if (!announcements[index].getRecipientID().equals(recipientID)) {
            throw new IllegalArgumentException(
                    "You can only close your own announcements.");
        }
        announcements[index].setStatus(FoodAnnouncement.CLOSED);
        saveAnnouncements();
        return true;
    }

    // ---------- Queries ----------

    // All OPEN announcements (the donor board), newest first
    public FoodAnnouncement[] getOpenAnnouncements() {
        FoodAnnouncement[] all = new FoodAnnouncement[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (announcements[i] != null
                    && FoodAnnouncement.OPEN.equals(announcements[i].getStatus())) {
                all[n] = announcements[i];
                n++;
            }
        }
        FoodAnnouncement[] result = new FoodAnnouncement[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[n - 1 - i];   // newest first
        }
        return result;
    }

    // Announcements by one recipient, newest first
    public FoodAnnouncement[] getAnnouncementsByRecipient(String recipientID) {
        FoodAnnouncement[] all = new FoodAnnouncement[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (announcements[i] != null
                    && announcements[i].getRecipientID().equals(recipientID)) {
                all[n] = announcements[i];
                n++;
            }
        }
        FoodAnnouncement[] result = new FoodAnnouncement[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[n - 1 - i];
        }
        return result;
    }

    public FoodAnnouncement findAnnouncementByID(String annID) {
        int index = findIndex(annID);
        return index == -1 ? null : announcements[index];
    }

    // ---------- Community demand statistics (admin "what the community needs") ----------

    // Distinct categories currently needed, with the total quantity per
    // category, sorted by quantity descending. Rows: {category, totalQty}
    public String[][] getCommunityDemandByCategory() {
        String[] categories = new String[count];
        int[] quantities = new int[count];
        int n = 0;

        for (int i = 0; i < count; i++) {
            FoodAnnouncement a = announcements[i];
            if (a == null || !FoodAnnouncement.OPEN.equals(a.getStatus())) {
                continue;
            }
            // Accumulate into an existing category row if present
            int found = -1;
            for (int j = 0; j < n; j++) {
                if (categories[j].equalsIgnoreCase(a.getCategory())) {
                    found = j;
                    break;
                }
            }
            if (found == -1) {
                categories[n] = a.getCategory();
                quantities[n] = a.getQuantityNeeded();
                n++;
            } else {
                quantities[found] += a.getQuantityNeeded();
            }
        }

        // Selection sort by quantity, descending
        for (int i = 0; i < n - 1; i++) {
            int max = i;
            for (int j = i + 1; j < n; j++) {
                if (quantities[j] > quantities[max]) {
                    max = j;
                }
            }
            if (max != i) {
                String tc = categories[i];
                categories[i] = categories[max];
                categories[max] = tc;
                int tq = quantities[i];
                quantities[i] = quantities[max];
                quantities[max] = tq;
            }
        }

        String[][] result = new String[n][2];
        for (int i = 0; i < n; i++) {
            result[i][0] = categories[i];
            result[i][1] = String.valueOf(quantities[i]);
        }
        return result;
    }

    // Total distinct open needs and total units needed
    public int[] getDemandTotals() {
        int needs = 0;
        int units = 0;
        for (int i = 0; i < count; i++) {
            FoodAnnouncement a = announcements[i];
            if (a != null && FoodAnnouncement.OPEN.equals(a.getStatus())) {
                needs++;
                units += a.getQuantityNeeded();
            }
        }
        return new int[]{needs, units};
    }

    // Number of announcements that have been fulfilled
    public int countFulfilled() {
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (announcements[i] != null
                    && FoodAnnouncement.FULFILLED.equals(announcements[i].getStatus())) {
                n++;
            }
        }
        return n;
    }

    // Mark an announcement fulfilled when a donation matches it (donor flow)
    public boolean markFulfilled(String annID) {
        int index = findIndex(annID);
        if (index == -1) {
            return false;
        }
        announcements[index].setStatus(FoodAnnouncement.FULFILLED);
        saveAnnouncements();

        // Tell the recipient their need has been matched
        if (notificationManager != null) {
            notificationManager.notify(
                    announcements[index].getRecipientID(),
                    Notification.APPROVED,
                    "A donor has responded to your request for "
                            + announcements[index].getFoodName()
                            + " (" + annID + "). Please arrange collection.");
        }
        return true;
    }

    // ---------- Donor: "I can donate" flow (D5) ----------

    // Validate that a donor may respond to an announcement: it must be
    // OPEN and the donor must not be the poster themselves.
    // Returns the announcement, or throws with the reason.
    public FoodAnnouncement validateDonationIntent(String annID, String donorID)
            throws IllegalArgumentException {

        FoodAnnouncement ann = findAnnouncementByID(annID);
        if (ann == null) {
            throw new IllegalArgumentException("Announcement not found.");
        }
        if (!FoodAnnouncement.OPEN.equals(ann.getStatus())) {
            throw new IllegalArgumentException(
                    "This community request is no longer open.");
        }
        if (ann.getRecipientID().equals(donorID)) {
            throw new IllegalArgumentException(
                    "You cannot donate to your own community request.");
        }
        return ann;
    }

    // Called after the donor's donation (created from this announcement)
    // is successfully saved: marks the announcement FULFILLED and
    // notifies the recipient with the donation details.
    public boolean respondWithDonation(String annID, String donorID,
                                       String donationID, int quantityDonated) {
        int index = findIndex(annID);
        if (index == -1) {
            return false;
        }
        FoodAnnouncement ann = announcements[index];
        if (!FoodAnnouncement.OPEN.equals(ann.getStatus())) {
            return false;
        }

        ann.setStatus(FoodAnnouncement.FULFILLED);
        saveAnnouncements();

        if (notificationManager != null) {
            notificationManager.notify(ann.getRecipientID(),
                    Notification.APPROVED,
                    "Donor " + donorID + " donated " + quantityDonated
                            + " units of " + ann.getFoodName()
                            + " for your request (" + annID
                            + ", donation " + donationID
                            + "). Please arrange collection.");
        }
        return true;
    }

    public int getAnnouncementCount() {
        return count;
    }

    private int findIndex(String annID) {
        for (int i = 0; i < count; i++) {
            if (announcements[i] != null && announcements[i].getAnnID().equals(annID)) {
                return i;
            }
        }
        return -1;
    }

    // ---------- File I/O ----------

    public boolean saveAnnouncements() {
        File tempFile = new File(fileName + ".tmp");
        try {
            FileWriter writer = new FileWriter(tempFile);
            try {
                for (int i = 0; i < count; i++) {
                    writer.write(announcements[i].toFileString() + "\n");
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
            System.out.println("Error saving announcements: " + e.getMessage());
            return false;
        }
    }

    public void loadAnnouncements() {
        count = 0;
        File file = new File(fileName);
        if (!file.exists()) {
            return;
        }
        try {
            Scanner reader = new Scanner(file);
            while (reader.hasNextLine() && count < announcements.length) {
                String line = reader.nextLine();
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] data = line.split("\\|", -1);
                if (data.length == 9) {
                    try {
                        int qty = Integer.parseInt(data[4]);
                        if (qty <= 0) {
                            System.out.println("Invalid announcement quantity: " + line);
                            continue;
                        }
                        if (!data[7].equals(FoodAnnouncement.OPEN)
                                && !data[7].equals(FoodAnnouncement.FULFILLED)
                                && !data[7].equals(FoodAnnouncement.CLOSED)) {
                            System.out.println("Invalid announcement status: " + line);
                            continue;
                        }
                        announcements[count] = new FoodAnnouncement(
                                data[0], data[1], data[2], data[3], qty,
                                data[5], data[6], data[7], data[8]);
                        count++;
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid announcement record: " + line);
                    }
                } else {
                    System.out.println("Invalid announcement format: " + line);
                }
            }
            reader.close();
            System.out.println("Total announcements loaded: " + count);
        } catch (IOException e) {
            System.out.println("Error loading announcements: " + e.getMessage());
        }
    }
}
