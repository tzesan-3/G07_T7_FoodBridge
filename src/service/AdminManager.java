
package service;

import model.Admin;

public class AdminManager {

    private Admin admin;

    public AdminManager() {
        createDefaultAdmin();
    }

    // Create default Admin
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

        // Check email and password safely
        if ("admin@foodbridge.com".equalsIgnoreCase(email)
                && "admin123".equals(password)) {

            return admin;
        }

        return null;
    }

    public Admin getAdmin() {
        return admin;
    }
}
