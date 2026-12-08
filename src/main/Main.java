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

            // Load existing data
            FileManager.loadUsers(userManager);
            donationManager.loadDonations();
            requestManager.setDonationManager(donationManager);
            donationManager.setRequestManager(requestManager);
            requestManager.loadRequests();
            requestManager.setNotificationManager(notificationManager);
            donationManager.setNotificationManager(notificationManager);
            announcementManager.setNotificationManager(notificationManager);

            // Mark past-expiry donations as EXPIRED on startup
            // and notify their donors
            notificationManager.notifyExpiredDonations(
                    donationManager.markExpiredDonations());

            // Create Donation Matcher
            DonationMatcher matcher = new DonationMatcher();

            // Open Login Frame
            new LoginFrame(userManager, adminManager,
                    donationManager, requestManager, matcher);
        });
    }
}