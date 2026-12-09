
package service;

import java.io.*;
import model.Admin;

public class AdminManager {

    private Admin admin;

    private static final String ADMIN_REPORT_FILE =
            "data/admin_report.txt";

    public AdminManager() {
        createDefaultAdmin();
        loadAdminPhoto();
    }

    // Create default Admin account
    public void createDefaultAdmin() {

        admin = new Admin(
            "A002",
            "System Admin",
            "admin@foodbridge.com",
            "admin123"
        );
    }

    // Store the admin's profile picture and remember its path.
    public String uploadProfilePicture(java.io.File photo) {
        PhotoUploadService photoService = new PhotoUploadService();
        String path = photoService.storePhoto(photo, admin.getUserID() + "_profile");
        admin.setProfilePic(path);
        saveAdminPhoto(path);
        return path;
    }

    // Persist the admin's picture path in data/admin_photo.txt so it
    // survives restarts (the admin is not stored in users.txt).
    private void saveAdminPhoto(String path) {
        try (java.io.PrintWriter w = new java.io.PrintWriter(
                new java.io.FileWriter("data/admin_photo.txt"))) {
            w.println(admin.getUserID() + "|" + path);
        } catch (java.io.IOException e) {
            System.out.println("Could not save admin photo path: " + e.getMessage());
        }
    }

    // Load the saved admin photo path at startup.
    public void loadAdminPhoto() {
        java.io.File f = new java.io.File("data/admin_photo.txt");
        if (!f.exists()) {
            return;
        }
        try (java.util.Scanner r = new java.util.Scanner(f)) {
            if (r.hasNextLine()) {
                String[] parts = r.nextLine().trim().split("\\|", -1);
                if (parts.length >= 2 && parts[0].equals(admin.getUserID())) {
                    admin.setProfilePic(parts[1]);
                }
            }
        } catch (java.io.IOException e) {
            System.out.println("Could not load admin photo path: " + e.getMessage());
        }
    }

    // Admin login
    public Admin loginAdmin(String email, String password) {

        if (admin == null || email == null || password == null) {
            return null;
        }

        // Check default Admin credentials
        if ("admin@foodbridge.com".equalsIgnoreCase(email)
                && "admin123".equals(password)) {

            return admin;
        }

        return null;
    }

    // Get Admin information
    public Admin getAdmin() {
        return admin;
    }

    // Save Admin summary report
    public static void saveAdminReport(String report)
            throws IOException {

        File file = new File(ADMIN_REPORT_FILE);

        // Create data folder if it does not exist
        file.getParentFile().mkdirs();

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(file, false))) {

            writer.write(report);
        }
    }

    // Load saved Admin summary report
    public static String loadAdminReport()
            throws IOException {

        File file = new File(ADMIN_REPORT_FILE);

        if (!file.exists()) {
            throw new IOException("No saved Admin report found.");
        }

        StringBuilder report = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new FileReader(file))) {

            String line;

            while ((line = reader.readLine()) != null) {
                report.append(line).append("\n");
            }
        }

        return report.toString();
    }
}
