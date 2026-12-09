package service;

import model.FoodDonation;
import model.Notification;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

//Manages notifications for all users
public class NotificationManager {

    private Notification[] notifications = new Notification[1000];
    private int count = 0;
    private String fileName = "data/notifications.txt";

    public NotificationManager() {
        loadNotifications();
    }

    // ---------- Creating notifications ----------
    // Generate the next unique notification ID
    private String generateNotifID() {
        int number = 1;
        String id;
        while (true) {
            id = String.format("N%03d", number);
            if (findIndex(id) == -1) {
                return id;
            }
            number++;
        }
    }

    // Send a notification to one user; returns the created notification
    public Notification notify(String userID, String type, String message) {
        if (count >= notifications.length) {
            System.out.println("Notification storage is full.");
            return null;
        }
        Notification n = new Notification(generateNotifID(), userID, type, message);
        notifications[count] = n;
        count++;
        saveNotifications();
        return n;
    }

    // Notify the donor of every newly-expired donation (A1 wiring)
    public void notifyExpiredDonations(FoodDonation[] newlyExpired) {
        for (int i = 0; i < newlyExpired.length; i++) {
            FoodDonation d = newlyExpired[i];
            if (d == null) {
                continue;
            }
            notify(d.getDonorID(), Notification.ALERT,
                    "Your " + d.getFoodName() + " donation ("
                            + d.getDonationID() + ") has expired and was removed from the available list.");
        }
    }

    // Expiry reminders for recipients (B6): for every donation that is
    // reserved and expires within 1 day (RED urgency), notify each
    // recipient holding a pending request on it.
    public void notifyRecipientExpiryReminders(FoodDonation[] urgentReserved,
                                               RequestManager requestManager) {
        for (int i = 0; i < urgentReserved.length; i++) {
            FoodDonation d = urgentReserved[i];
            if (d == null) {
                continue;
            }
            model.DonationRequest[] pending =
                    requestManager.getAllRequests();
            for (int j = 0; j < pending.length; j++) {
                model.DonationRequest r = pending[j];
                if (r == null || !"Pending".equals(r.getStatus())) {
                    continue;
                }
                if (r.getDonationId().equals(d.getDonationID())) {
                    notify(r.getRecipientId(), Notification.ALERT,
                            "Reminder: the " + d.getFoodName()
                                    + " you requested (" + r.getRequestId()
                                    + ") expires on " + d.getExpiryDate()
                                    + ". Please collect it soon.");
                }
            }
        }
    }

    // ---------- Queries for the notification centre ----------
    // All notifications for one user, newest first
    public Notification[] getNotifications(String userID) {
        Notification[] all = new Notification[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (notifications[i] != null && notifications[i].getUserID().equals(userID)) {
                all[n] = notifications[i];
                n++;
            }
        }
        Notification[] result = new Notification[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[n - 1 - i];   // newest first
        }
        return result;
    }

    // Number of unread notifications for one user (badge count)
    public int getUnreadCount(String userID) {
        int unread = 0;
        for (int i = 0; i < count; i++) {
            if (notifications[i] != null
                    && notifications[i].getUserID().equals(userID)
                    && !notifications[i].isRead()) {
                unread++;
            }
        }
        return unread;
    }

    // Mark all of a user's notifications as read
    public void markAllRead(String userID) {
        boolean changed = false;
        for (int i = 0; i < count; i++) {
            if (notifications[i] != null
                    && notifications[i].getUserID().equals(userID)
                    && !notifications[i].isRead()) {
                notifications[i].markRead();
                changed = true;
            }
        }
        if (changed) {
            saveNotifications();
        }
    }

    // ---------- Filters and individual read state (B3) ----------

    // Mark ONE notification as read by its ID (individual action)
    public boolean markOneRead(String notifID) {
        int index = findIndex(notifID);
        if (index == -1 || notifications[index].isRead()) {
            return false;
        }
        notifications[index].markRead();
        return saveNotifications();
    }

    // Filtered notifications for one user, newest first.
    // filter: "All" (default), "Unread" or "Read"
    public Notification[] getNotifications(String userID, String filter) {
        boolean unreadOnly = "Unread".equalsIgnoreCase(filter);
        boolean readOnly = "Read".equalsIgnoreCase(filter);

        Notification[] all = new Notification[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            Notification notif = notifications[i];
            if (notif == null || !notif.getUserID().equals(userID)) {
                continue;
            }
            if (unreadOnly && notif.isRead()) {
                continue;
            }
            if (readOnly && !notif.isRead()) {
                continue;
            }
            all[n] = notif;
            n++;
        }
        Notification[] result = new Notification[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[n - 1 - i];   // newest first
        }
        return result;
    }

    // All notifications
    public Notification[] getAllNotifications() {
        Notification[] result = new Notification[count];
        for (int i = 0; i < count; i++) {
            result[i] = notifications[i];
        }
        return result;
    }

    // Recent activity for the admin
    public Notification[] getRecentActivity(int limit) {
        int n = count < limit ? count : limit;
        Notification[] result = new Notification[n];
        for (int i = 0; i < n; i++) {
            result[i] = notifications[count - 1 - i];  
        }
        return result;
    }

    private int findIndex(String notifID) {
        for (int i = 0; i < count; i++) {
            if (notifications[i] != null && notifications[i].getNotifID().equals(notifID)) {
                return i;
            }
        }
        return -1;
    }

    public boolean saveNotifications() {
        File tempFile = new File(fileName + ".tmp");
        try {
            FileWriter writer = new FileWriter(tempFile);
            try {
                for (int i = 0; i < count; i++) {
                    writer.write(notifications[i].toFileString() + "\n");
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
            System.out.println("Error saving notifications: " + e.getMessage());
            return false;
        }
    }

    public void loadNotifications() {
        count = 0;
        File file = new File(fileName);
        if (!file.exists()) {
            return;
        }
        try {
            Scanner reader = new Scanner(file);
            while (reader.hasNextLine() && count < notifications.length) {
                String line = reader.nextLine();
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] data = line.split("\\|", -1);
                if (data.length == 6) {
                    try {
                        boolean read = data[5].equals("1");
                        // Validate the stored timestamp so bad lines are skipped
                        LocalDateTime.parse(data[4],
                                DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
                        notifications[count] = new Notification(
                                data[0], data[1], data[2], data[3], data[4], read);
                        count++;
                    } catch (Exception e) {
                        System.out.println("Invalid notification record: " + line);
                    }
                } else {
                    System.out.println("Invalid notification format: " + line);
                }
            }
            reader.close();
            System.out.println("Total notifications loaded: " + count);
        } catch (IOException e) {
            System.out.println("Error loading notifications: " + e.getMessage());
        }
    }
}
