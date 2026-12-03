



package main;

import javax.swing.SwingUtilities;

import service.UserManager;
import service.DonationManager;
import service.RequestManager;
import service.DonationMatcher;
import service.FileManager;

import gui.LoginFrame;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            UserManager userManager = new UserManager();
            DonationManager donationManager = new DonationManager();
            RequestManager requestManager = new RequestManager();

            // Load existing users
            FileManager.loadUsers(userManager);

            // Create default Admin if it does not exist
            userManager.createDefaultAdmin();

            // Load donations
            donationManager.loadDonations();

            // Connect RequestManager
            requestManager.setDonationManager(donationManager);
            requestManager.loadRequests();

            // Initialise matcher
            DonationMatcher matcher = new DonationMatcher();

            // Open login page
            new LoginFrame(
                userManager,
                donationManager,
                requestManager,
                matcher
            );
        });
    }
}
