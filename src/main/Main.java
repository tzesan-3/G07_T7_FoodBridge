package main;

import javax.swing.SwingUtilities;

import service.UserManager;
import service.AdminManager;
import service.DonationManager;
import service.RequestManager;
import service.DonationMatcher;
import service.FileManager;
import service.NotificationManager;
import service.FeedbackManager;
import service.AnnouncementManager;
import service.AdminStatsManager;
import service.GeminiService;
import service.CollectionManager;
import service.RecipientStatsManager;

import gui.LoginFrame;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            // Create managers
            UserManager userManager = new UserManager();
            AdminManager adminManager = new AdminManager();
            DonationManager donationManager = new DonationManager();
            RequestManager requestManager = new RequestManager();
            NotificationManager notificationManager = new NotificationManager();
            FeedbackManager feedbackManager = new FeedbackManager();
            AnnouncementManager announcementManager = new AnnouncementManager();
            AdminStatsManager statsManager = new AdminStatsManager(
                    donationManager, requestManager, userManager);
            GeminiService geminiService = new GeminiService();
            CollectionManager collectionManager = new CollectionManager();
            RecipientStatsManager recipientStats = new RecipientStatsManager(
                    donationManager, requestManager,
                    collectionManager, announcementManager);

            // Load existing data
            FileManager.loadUsers(userManager);
            donationManager.loadDonations();
            requestManager.setDonationManager(donationManager);
            donationManager.setRequestManager(requestManager);
            requestManager.loadRequests();
            requestManager.setNotificationManager(notificationManager);
            donationManager.setNotificationManager(notificationManager);
            announcementManager.setNotificationManager(notificationManager);

            // Collection bookings
            collectionManager.setRequestManager(requestManager);
            collectionManager.setDonationManager(donationManager);
            collectionManager.setUserManager(userManager);
            collectionManager.setNotificationManager(notificationManager);
            requestManager.setCollectionManager(collectionManager);
            feedbackManager.setRequestManager(requestManager);
            userManager.setDonationManager(donationManager);
            userManager.setRequestManager(requestManager);

            notificationManager.notifyExpiredDonations(
                    donationManager.markExpiredDonations());

            // Expiry reminders for recipients holding pending requests
            // on food that expires within 1 day
            notificationManager.notifyRecipientExpiryReminders(
                    donationManager.getUrgentReservedDonations(),
                    requestManager);

            // Tell the admin whether the AI features are liv
            if (geminiService.isConfigured()) {
                notificationManager.notify("admin", "INFO",
                        "AI features are LIVE: Gemini API key detected.");
            } else {
                notificationManager.notify("admin", "ALERT",
                        "AI features are OFFLINE: running in rule-based fallback mode. "
                                + "Add a Gemini API key to data/config.txt to enable live AI.");
            }

            // Create Donation Matcher
            DonationMatcher matcher = new DonationMatcher();

            // Open Login Frame
            new LoginFrame(userManager, adminManager,
                    donationManager, requestManager, matcher);
        });
    }
}