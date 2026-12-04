package model;

public class Admin extends User {

    private String adminLevel;

    // Full constructor (with admin level)
    public Admin(String userID, String name, String email,
                 String password, String adminLevel) {

        super(userID, name, email, password);
        this.adminLevel = adminLevel;
    }

    // Convenience constructor (default admin level)
    public Admin(String userID, String name, String email,
                 String password) {

        this(userID, name, email, password, "Super Admin");
    }

    public String getAdminLevel() {
        return adminLevel;
    }

    public void setAdminLevel(String adminLevel) {
        this.adminLevel = adminLevel;
    }

    @Override
    public String getRole() {
        return "Admin";
    }

    @Override
    public void displayUserInfo() {
        super.displayUserInfo();
        System.out.println("Admin Level: " + adminLevel);
    }
}