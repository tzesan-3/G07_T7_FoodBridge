package main;

import gui.LoginFrame;
import service.UserManager;
import service.DonationManager;
import service.FileManager;
import service.RequestManager;

public class Main {

    public static void main(String[] args) {

        // Create UserManager
        UserManager userManager = new UserManager();
        FileManager.loadUsers(userManager);

        // Create DonationManager
        DonationManager donationManager = new DonationManager();
        donationManager.loadDonations();

        // Create RequestManager
        RequestManager requestManager = new RequestManager();
        requestManager.setDonationManager(donationManager);
        requestManager.loadRequests();

        // Open LoginFrame
        new LoginFrame(userManager, donationManager, requestManager);
    }
}