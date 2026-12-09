package service;

import model.CollectionBooking;
import model.DonationRequest;
import model.FoodDonation;
import model.Notification;
import model.User;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Scanner;

public class CollectionManager {

    private CollectionBooking[] bookings = new CollectionBooking[1000];
    private int count = 0;
    private String fileName = "data/bookings.txt";

    private RequestManager requestManager;
    private DonationManager donationManager;
    private UserManager userManager;
    private NotificationManager notificationManager;

    public void setRequestManager(RequestManager manager) {
        this.requestManager = manager;
    }

    public void setDonationManager(DonationManager manager) {
        this.donationManager = manager;
    }

    public void setUserManager(UserManager manager) {
        this.userManager = manager;
    }

    public void setNotificationManager(NotificationManager manager) {
        this.notificationManager = manager;
    }

    public CollectionManager() {
        loadBookings();
    }

    // Generate the next unique booking ID 
    private String generateBookingID() {
        int number = 1;
        String id;
        while (true) {
            id = String.format("B%03d", number);
            if (findIndex(id) == -1) {
                return id;
            }
            number++;
        }
    }

    private void fireNotification(String userID, String type, String message) {
        if (notificationManager != null) {
            notificationManager.notify(userID, type, message);
        }
    }

    private String userName(String userID) {
        if (userManager == null) {
            return userID;
        }
        User[] users = userManager.getAllUsers();
        for (int i = 0; i < users.length; i++) {
            if (users[i] != null && users[i].getUserID().equals(userID)) {
                return users[i].getname();
            }
        }
        return userID;
    }

    // ---------- Booking lifecycle ----------
    // Create a RESERVED booking for a new pending request.
    // Called by the wiring when a recipient submits a request.
    public CollectionBooking createBooking(String requestID, String location) {
        if (findIndexByRequest(requestID) != -1) {
            return bookings[findIndexByRequest(requestID)]; 
        }
        if (count >= bookings.length) {
            System.out.println("Booking storage is full.");
            return null;
        }
        CollectionBooking booking = new CollectionBooking(
                generateBookingID(), requestID, location);
        bookings[count] = booking;
        count++;
        saveBookings();
        return booking;
    }

    // Recipient schedules the collection: any date + time
    public void scheduleCollection(String requestID, String recipientID,
                                   String date, String time)
            throws IllegalArgumentException {

        DonationRequest request = getCheckedRequest(requestID, recipientID);

        CollectionBooking booking = getBookingByRequest(requestID);
        if (booking == null) {
            throw new IllegalArgumentException("No collection booking found for this request.");
        }
        if (!CollectionBooking.STAGE_RESERVED.equals(booking.getStage())) {
            throw new IllegalArgumentException(
                    "This collection has already been scheduled.");
        }

        // Date validation: dd-MM-yyyy
        if (date == null || !date.matches("\\d{2}-\\d{2}-\\d{4}")) {
            throw new IllegalArgumentException(
                    "Collection date must be in format dd-mm-yyyy.");
        }
        LocalDate collectionDate;
        try {
            collectionDate = LocalDate.parse(date, FoodDonation.DATE_FORMAT);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Invalid calendar date, e.g. 31-02-2026 does not exist.");
        }
        if (collectionDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Collection date cannot be in the past.");
        }

        // The collection date cannot exceed the food's expiry date
        FoodDonation food = donationManager != null
                ? donationManager.findDonationByID(request.getDonationId()) : null;
        if (food == null) {
            throw new IllegalArgumentException("Donation not found.");
        }
        LocalDate expiry;
        try {
            expiry = LocalDate.parse(food.getExpiryDate(), FoodDonation.DATE_FORMAT);
        } catch (Exception e) {
            throw new IllegalArgumentException("Donation has an invalid expiry date.");
        }
        if (collectionDate.isAfter(expiry)) {
            throw new IllegalArgumentException(
                    "Collection date cannot be after the food's expiry date ("
                            + food.getExpiryDate() + ").");
        }

        // Time validation: HH:mm 24-hour
        if (time == null || !time.matches("([01]\\d|2[0-3]):[0-5]\\d")) {
            throw new IllegalArgumentException(
                    "Collection time must be in 24-hour format HH:mm, e.g. 14:30.");
        }

        booking.schedule(date, time);
        saveBookings();

        fireNotification(food.getDonorID(), Notification.PENDING,
                "Recipient " + recipientID + " scheduled collection of "
                        + request.getQuantity() + " units of "
                        + food.getFoodName() + " (" + requestID + ") on "
                        + date + " " + time + " at " + booking.getLocation() + ".");
    }

    // Recipient confirms the food was received: booking -> RECEIVED,
    // request -> Completed (delegates to RequestManager.completeRequest).
    public void confirmReceived(String requestID, String recipientID)
            throws IllegalArgumentException {

        DonationRequest request = getCheckedRequest(requestID, recipientID);

        CollectionBooking booking = getBookingByRequest(requestID);
        if (booking == null) {
            throw new IllegalArgumentException("No collection booking found for this request.");
        }
        if (!CollectionBooking.STAGE_SCHEDULED.equals(booking.getStage())) {
            throw new IllegalArgumentException(
                    "Please schedule the collection before confirming receipt.");
        }
        if (!"Pending".equals(request.getStatus())) {
            throw new IllegalArgumentException(
                    "Only pending requests can be completed.");
        }

        booking.markReceived();
        saveBookings();

        // The request status becomes Completed; completeRequest also
        // notifies the donor (COMPLETED, green)
        if (requestManager != null) {
            try {
                requestManager.completeRequest(requestID, recipientID);
            } catch (Exception e) {
                // revert booking stage if the request could not complete
                booking.schedule(booking.getCollectionDate(), booking.getCollectionTime());
                saveBookings();
                throw new IllegalArgumentException(e.getMessage());
            }
        }
    }

    // Remove a booking (called when a request is cancelled or rejected).
    // Notifies nobody: the cancel flow already sends its own notifications.
    public boolean removeBooking(String requestID) {
        int index = findIndexByRequest(requestID);
        if (index == -1) {
            return false;
        }
        for (int i = index; i < count - 1; i++) {
            bookings[i] = bookings[i + 1];
        }
        bookings[count - 1] = null;
        count--;
        saveBookings();
        return true;
    }

    // ---------- Missed-collection scan (C2) ----------

    // Grace period after the scheduled time before a collection counts
    // as missed: 3 hours.
    public static final int MISSED_GRACE_HOURS = 3;

    // Auto-cancel every scheduled booking whose collection time passed
    // more than 3 hours ago without the food being received (C2).
    // Run on startup and on screen refreshes, like the expiry scan.
    //
    // For each missed collection:
    //   - request becomes Cancelled (the recipient sees it in their list)
    //   - booking is removed
    //   - the reserved quantity returns to the donation - UNLESS the
    //     donation expired or completed meanwhile (expired food never
    //     restocks, matching restoreQuantity's guard)
    //   - recipient, donor and admin are notified with the reason
    //
    // Returns the number of missed collections processed.
    public int processMissedCollections() {
        int processed = 0;

        // Snapshot the missed request IDs first; cancelling modifies
        // the bookings array while we iterate over it
        String[] missedRequestIDs = new String[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (bookings[i] != null && bookings[i].isMissed(MISSED_GRACE_HOURS)) {
                missedRequestIDs[n] = bookings[i].getRequestID();
                n++;
            }
        }

        for (int i = 0; i < n; i++) {
            String requestID = missedRequestIDs[i];
            DonationRequest request = requestManager != null
                    ? requestManager.getRequest(requestID) : null;
            if (request == null || !"Pending".equals(request.getStatus())) {
                // request already finished or gone: just drop the booking
                removeBooking(requestID);
                continue;
            }

            CollectionBooking booking = getBookingByRequest(requestID);
            String scheduledFor = booking != null
                    ? booking.getCollectionDate() + " " + booking.getCollectionTime()
                    : "the scheduled time";

            FoodDonation food = donationManager != null
                    ? donationManager.findDonationByID(request.getDonationId()) : null;

            try {
                forceCancelForMissedCollection(request);
            } catch (Exception e) {
                System.out.println("Could not auto-cancel " + requestID
                        + ": " + e.getMessage());
                continue;
            }
            removeBooking(requestID);
            processed++;

            String restockedNote = "";
            if (food != null) {
                boolean restocked = "AVAILABLE".equals(food.getStatus())
                        || "RESERVED".equals(food.getStatus());
                restockedNote = restocked
                        ? " The quantity was returned to the available food."
                        : " The food expired meanwhile and cannot be restocked.";
            }

            // Recipient: the request now shows Cancelled, explain why
            fireNotification(request.getRecipientId(), Notification.CANCELLED,
                    "Your request " + requestID + " was cancelled: collection "
                            + "window missed (scheduled " + scheduledFor + ")."
                            + restockedNote);

            // Donor: their food is free again (or expired)
            if (food != null) {
                fireNotification(food.getDonorID(), Notification.CANCELLED,
                        "Recipient " + request.getRecipientId()
                                + " missed the collection for " + requestID
                                + " (scheduled " + scheduledFor + ")."
                                + restockedNote);
            }

            // Admin: monitoring view of the incident
            fireNotification("admin", Notification.INFO,
                    "Missed collection: request " + requestID + " ("
                            + request.getRecipientId() + ", scheduled "
                            + scheduledFor + ") was auto-cancelled."
                            + restockedNote);
        }

        return processed;
    }

    private void forceCancelForMissedCollection(DonationRequest request)
            throws exception.InvalidRequestException {
        requestManager.forceCancel(request.getRequestId());
    }

    // ---------- Queries ----------
    public CollectionBooking getBookingByRequest(String requestID) {
        int index = findIndexByRequest(requestID);
        return index == -1 ? null : bookings[index];
    }

    public int getBookingCount() {
        return count;
    }

    // Count bookings by stage: RESERVED / SCHEDULED / RECEIVED
    public int countByStage(String stage) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (bookings[i] != null && bookings[i].getStage().equals(stage)) {
                n++;
            }
        }
        return n;
    }

    public String[][] getCollectionRows(String scopeDonor, String scopeRecipient) {
        String[][] rows = new String[count][13];
        int n = 0;

        for (int i = 0; i < count; i++) {
            CollectionBooking b = bookings[i];
            if (b == null) {
                continue;
            }
            DonationRequest request = requestManager != null
                    ? requestManager.getRequest(b.getRequestID()) : null;
            if (request == null) {
                continue;   
            }
            FoodDonation food = donationManager != null
                    ? donationManager.findDonationByID(request.getDonationId()) : null;
            String donorID = food != null ? food.getDonorID() : "?";

            if (scopeDonor != null && !donorID.equals(scopeDonor)) {
                continue;
            }
            if (scopeRecipient != null
                    && !request.getRecipientId().equals(scopeRecipient)) {
                continue;
            }

            rows[n][0] = b.getBookingID();
            rows[n][1] = b.getRequestID();
            rows[n][2] = food != null ? food.getFoodName() : request.getDonationId();
            rows[n][3] = String.valueOf(request.getQuantity());
            rows[n][4] = donorID;
            rows[n][5] = userName(donorID);
            rows[n][6] = request.getRecipientId();
            rows[n][7] = userName(request.getRecipientId());
            rows[n][8] = b.getCollectionDate();
            rows[n][9] = b.getCollectionTime();
            rows[n][10] = b.getLocation();
            rows[n][11] = b.getStageLabel();
            rows[n][12] = b.getMapsUrl();
            n++;
        }

        String[][] result = new String[n][13];
        for (int i = 0; i < n; i++) {
            result[i] = rows[n - 1 - i];
        }
        return result;
    }

    // Full collection progress for one recipient's pending requests:
    // requestID, foodName, quantity, stageLabel, date, time, location, mapsUrl
    public String[][] getRecipientCollectionProgress(String recipientID) {
        String[][] all = getCollectionRows(null, recipientID);
        String[][] rows = new String[all.length][8];
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            rows[n][0] = all[i][1];
            rows[n][1] = all[i][2];
            rows[n][2] = all[i][3];
            rows[n][3] = all[i][11];
            rows[n][4] = all[i][8];
            rows[n][5] = all[i][9];
            rows[n][6] = all[i][10];
            rows[n][7] = all[i][12];
            n++;
        }
        return rows;
    }

    public boolean saveBookings() {
        File tempFile = new File(fileName + ".tmp");
        try {
            FileWriter writer = new FileWriter(tempFile);
            try {
                for (int i = 0; i < count; i++) {
                    writer.write(bookings[i].toFileString() + "\n");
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
            System.out.println("Error saving bookings: " + e.getMessage());
            return false;
        }
    }

    public void loadBookings() {
        count = 0;
        File file = new File(fileName);
        if (!file.exists()) {
            return;
        }
        try {
            Scanner reader = new Scanner(file);
            while (reader.hasNextLine() && count < bookings.length) {
                String line = reader.nextLine();
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] data = line.split("\\|", -1);
                if (data.length == 7) {
                    String stage = data[5];
                    if (!stage.equals(CollectionBooking.STAGE_RESERVED)
                            && !stage.equals(CollectionBooking.STAGE_SCHEDULED)
                            && !stage.equals(CollectionBooking.STAGE_RECEIVED)) {
                        System.out.println("Invalid booking stage: " + line);
                        continue;
                    }
                    bookings[count] = new CollectionBooking(
                            data[0], data[1], data[2], data[3],
                            data[4], data[5], data[6]);
                    count++;
                } else {
                    System.out.println("Invalid booking format: " + line);
                }
            }
            reader.close();
            System.out.println("Total bookings loaded: " + count);
        } catch (IOException e) {
            System.out.println("Error loading bookings: " + e.getMessage());
        }
    }

    // ---------- Helpers ----------
    private DonationRequest getCheckedRequest(String requestID, String recipientID)
            throws IllegalArgumentException {
        if (requestManager == null) {
            throw new IllegalArgumentException("Request manager is not connected.");
        }
        DonationRequest request = requestManager.getRequest(requestID);
        if (request == null) {
            throw new IllegalArgumentException("Request not found.");
        }
        if (!request.getRecipientId().equals(recipientID)) {
            throw new IllegalArgumentException(
                    "You can only manage your own requests.");
        }
        return request;
    }

    private int findIndex(String bookingID) {
        for (int i = 0; i < count; i++) {
            if (bookings[i] != null && bookings[i].getBookingID().equals(bookingID)) {
                return i;
            }
        }
        return -1;
    }

    private int findIndexByRequest(String requestID) {
        for (int i = 0; i < count; i++) {
            if (bookings[i] != null && bookings[i].getRequestID().equals(requestID)) {
                return i;
            }
        }
        return -1;
    }
}
