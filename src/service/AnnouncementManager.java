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

    // Give units back to an announcement when a linked request is
    // cancelled (Bug fix: offered count was stuck after cancellation).
    public void reverseDonation(String annID, int quantity) {
        int index = findIndex(annID);
        if (index == -1 || quantity <= 0) {
            return;
        }
        FoodAnnouncement ann = announcements[index];
        int before = ann.getQuantityReceived();
        ann.setQuantityReceived(Math.max(0, before - quantity));
        if (FoodAnnouncement.FULFILLED.equals(ann.getStatus())
                && ann.getQuantityReceived() < ann.getQuantityNeeded()) {
            ann.setStatus(FoodAnnouncement.OPEN);
        }
        saveAnnouncements();
        if (notificationManager != null && before != ann.getQuantityReceived()) {
            notificationManager.notify(ann.getRecipientID(),
                    Notification.INFO,
                    "A donation for your request " + ann.getFoodName()
                            + " (" + annID + ") was cancelled. Progress back to "
                            + ann.getQuantityReceived() + "/"
                            + ann.getQuantityNeeded() + " units.");
        }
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
                // remaining units still needed, not the original amount (B4)
                quantities[n] = a.getQuantityRemaining();
                n++;
            } else {
                quantities[found] += a.getQuantityRemaining();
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

    // Total distinct open needs and total units still needed (B4:
    // remaining quantity, so partially fulfilled needs count correctly)
    public int[] getDemandTotals() {
        int needs = 0;
        int units = 0;
        for (int i = 0; i < count; i++) {
            FoodAnnouncement a = announcements[i];
            if (a != null && FoodAnnouncement.OPEN.equals(a.getStatus())) {
                needs++;
                units += a.getQuantityRemaining();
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

        boolean justCompleted = ann.recordDonation(quantityDonated);
        saveAnnouncements();

        if (notificationManager != null) {
            if (justCompleted) {
                notificationManager.notify(ann.getRecipientID(),
                        Notification.APPROVED,
                        "Your request for " + ann.getQuantityNeeded()
                                + " units of " + ann.getFoodName()
                                + " (" + annID + ") is now fully fulfilled! "
                                + "Donor " + donorID + " donated the remaining "
                                + quantityDonated + " units (donation "
                                + donationID + "). Please arrange collection.");
            } else {
                notificationManager.notify(ann.getRecipientID(),
                        Notification.INFO,
                        "Donor " + donorID + " donated " + quantityDonated
                                + " units of " + ann.getFoodName()
                                + " for your request (" + annID
                                + ", donation " + donationID + "). Progress: "
                                + ann.getQuantityReceived() + "/"
                                + ann.getQuantityNeeded()
                                + " units. Still need "
                                + ann.getQuantityRemaining() + ".");
            }
        }
        return true;
    }

    public String[][] getOpenAnnouncementRows() {
        FoodAnnouncement[] open = getOpenAnnouncements();
        String[][] result = new String[open.length][10];
        for (int i = 0; i < open.length; i++) {
            FoodAnnouncement a = open[i];
            result[i][0] = a.getAnnID();
            result[i][1] = a.getFoodName();
            result[i][2] = a.getCategory();
            result[i][3] = String.valueOf(a.getQuantityNeeded());
            result[i][4] = String.valueOf(a.getQuantityReceived());
            result[i][5] = String.valueOf(a.getQuantityRemaining());
            result[i][6] = String.valueOf((int) Math.round(a.getProgress() * 100));
            result[i][7] = a.getArea();
            result[i][8] = a.getRecipientID();
            result[i][9] = String.valueOf(a.isUrgent());
        }
        return result;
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
                // New 10-field format ends with qtyReceived (B4);
                // old 9-field lines load with received = 0
                if (data.length == 11 || data.length == 10 || data.length == 9) {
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
                        int qtyReceived = data.length == 10
                                ? Integer.parseInt(data[9]) : 0;
                        if (qtyReceived < 0 || qtyReceived > qty) {
                            System.out.println("Invalid received quantity: " + line);
                            continue;
                        }
                        announcements[count] = new FoodAnnouncement(
                                data[0], data[1], data[2], data[3], qty,
                                data[5], data[6], data[7], data[8],
                                qtyReceived);
                        if (data.length >= 11) {
                            announcements[count].setPhotoPath(data[10]);
                        }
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
