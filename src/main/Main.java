package main;

import gui.LoginFrame;
import service.UserManager;
import service.DonationManager;
import service.FileManager;

public class Main {
    public static void main(String[] args) {

        //Create UserManager object
        UserManager userManager = new UserManager();
        FileManager.loadUsers(userManager);

        //Create DonationManager and load saved donations
        DonationManager donationManager = new DonationManager();
        donationManager.loadDonations();

        //Open LoginFrame
        new LoginFrame(userManager, donationManager);
    }
}
