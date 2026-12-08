package main;

import javax.swing.SwingUtilities;

import service.UserManager;
import service.AdminManager;
import service.DonationManager;
import service.RequestManager;
import service.DonationMatcher;
import service.FileManager;

import gui.LoginFrame;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            // Create managers
            UserManager userManager = new UserManager();
            AdminManager adminManager = new AdminManager();
            DonationManager donationManager = new DonationManager();
            RequestManager requestManager = new RequestManager();

            // Load existing data
            FileManager.loadUsers(userManager);
            donationManager.loadDonations();
            requestManager.setDonationManager(donationManager);
            donationManager.setRequestManager(requestManager);
            requestManager.loadRequests();

            // Mark past-expiry donations as EXPIRED on startup
            donationManager.markExpiredDonations();

            // Create Donation Matcher
            DonationMatcher matcher = new DonationMatcher();

            // Open Login Frame
            new LoginFrame(userManager, adminManager,
                    donationManager, requestManager, matcher);
        });
    }
}