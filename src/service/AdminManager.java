
package service;

import java.io.*;
import model.Admin;

public class AdminManager {

    private Admin admin;

    private static final String ADMIN_REPORT_FILE =
            "data/admin_report.txt";

    public AdminManager() {
        createDefaultAdmin();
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
