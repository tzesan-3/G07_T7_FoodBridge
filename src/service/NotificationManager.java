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
