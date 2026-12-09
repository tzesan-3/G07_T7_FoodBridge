package service;

import model.User;
import model.Donor;
import model.Recipient;

public class UserManager {

    private User[] users;
    private int userCount;

    public UserManager() {
        users = new User[100];
        userCount = 0;
    }

    // Check whether email is already registered
    public boolean isEmailRegistered(String email) {

        for (int i = 0; i < userCount; i++) {

            if (users[i].getemail().equalsIgnoreCase(email)) {
                return true;
            }
        }

        return false;
    }

    // Check whether the email is already registered with a SPECIFIC role
    // (the same email may hold one Donor AND one Recipient account)
    public boolean isEmailRegisteredWithRole(String email, String role) {

        for (int i = 0; i < userCount; i++) {

            if (users[i].getemail().equalsIgnoreCase(email)
                    && users[i].getRole().equalsIgnoreCase(role)) {
                return true;
            }
        }

        return false;
    }

    // Check whether email format is valid
    public boolean isValidEmail(String email) {

        String emailRegex =
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

        return email != null && email.matches(emailRegex);
    }

    // Generate User ID automatically
    private String generateUserID() {

        int maxID = 0;

        for (int i = 0; i < userCount; i++) {

            String id = users[i].getUserID();

            if (id != null && id.matches("U\\d+")) {

                int number = Integer.parseInt(id.substring(1));

                if (number > maxID) {
                    maxID = number;
                }
            }
        }

        return String.format("U%03d", maxID + 1);
    }

    // Register a new user
    public boolean registerUser(String name,
                                String email, String password,
                                String role, String donorType) {

        if (name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()
                || role == null || role.isBlank()) {

            System.out.println("Please fill in all required fields.");
            return false;
        }

        // Validate email format
        if (!isValidEmail(email)) {
            System.out.println("Invalid email format.");
            return false;
        }

        // Check duplicate: the same email may register both roles,
        // but each role only once
        if (isEmailRegisteredWithRole(email, role)) {
            System.out.println("This email is already registered as a "
                    + role + ".");
            return false;
        }

        // Check user limit
        if (userCount >= users.length) {
            System.out.println("Registration is unavailable. User limit reached.");
            return false;
        }

        // Generate User ID automatically
        String userID = generateUserID();

        User newUser;

        if (role.equalsIgnoreCase("Donor")) {

            if (donorType == null
                    || (!donorType.equalsIgnoreCase("Individual")
                    && !donorType.equalsIgnoreCase("Organisation"))) {

                System.out.println("Please select a valid donor type.");
                return false;
            }

            newUser = new Donor(userID, name, email, password, donorType);

        } else if (role.equalsIgnoreCase("Recipient")) {

            newUser = new Recipient(userID, name, email, password);

        } else {

            System.out.println("Invalid role. Please select Donor or Recipient.");
            return false;
        }

        users[userCount] = newUser;
        userCount++;

        // Save newly registered user
        FileManager.saveUser(newUser);

        System.out.println("Registration successful!");
        System.out.println("Your User ID is: " + userID);

        return true;
    }

    // Add user loaded from users.txt (6-field old format or 10-field new format)
    public boolean addUserFromFile(String userID, String name,
                                   String email, String password,
                                   String role, String donorType) {
        return addUserFromFile(userID, name, email, password, role, donorType,
                "", "", "", "");
    }

    // Add user loaded from users.txt with profile fields (A5)
    public boolean addUserFromFile(String userID, String name,
                                   String email, String password,
                                   String role, String donorType,
                                   String phone, String preferredArea,
                                   String aboutMe, String profilePic) {

        if (userID == null || userID.isBlank()
                || name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()
                || role == null || role.isBlank()) {

            return false;
        }

        // Validate email format
        if (!isValidEmail(email)) {
            return false;
        }

        if (isEmailRegisteredWithRole(email, role) || userCount >= users.length) {
            return false;
        }

        User newUser;

        if (role.equalsIgnoreCase("Donor")) {

            if (!"Individual".equalsIgnoreCase(donorType)
                    && !"Organisation".equalsIgnoreCase(donorType)) {

                return false;
            }

            newUser = new Donor(userID, name, email, password, donorType);

        } else if (role.equalsIgnoreCase("Recipient")) {

            newUser = new Recipient(userID, name, email, password);

        } else {

            return false;
        }

        newUser.updateProfile(phone, preferredArea, aboutMe, profilePic);

        users[userCount] = newUser;
        userCount++;

        // Do not save again because user is already in the file
        return true;
    }

    // Update a user's profile fields and rewrite users.txt (A5)
    public boolean updateProfile(String userID, String phone,
                                 String preferredArea, String aboutMe,
                                 String profilePic) {

        for (int i = 0; i < userCount; i++) {

            if (users[i].getUserID().equals(userID)) {

                // Remove the old uploaded picture if a new path is set (B8)
                String oldPic = users[i].getProfilePic();
                if (profilePic != null && !profilePic.isBlank()
                        && oldPic != null
                        && oldPic.startsWith("data/photos/")
                        && !oldPic.equals(profilePic)) {
                    new PhotoUploadService().deletePhoto(oldPic);
                }

                users[i].updateProfile(phone, preferredArea, aboutMe, profilePic);
                return rewriteUsersFile();
            }
        }
        return false;
    }

    // Upload a profile picture (B8): validates the file (PNG, JPEG or
    // WebP, max 1 MB, real image content), stores it under
    // data/photos/ and sets it as the user's profile picture.
    // Throws IllegalArgumentException with a clear reason on failure.
    public String uploadProfilePicture(String userID, java.io.File photo)
            throws IllegalArgumentException {

        User user = null;
        for (int i = 0; i < userCount; i++) {
            if (users[i] != null && users[i].getUserID().equals(userID)) {
                user = users[i];
                break;
            }
        }
        if (user == null) {
            throw new IllegalArgumentException("User not found.");
        }

        PhotoUploadService photoService = new PhotoUploadService();
        String path = photoService.storePhoto(photo, userID + "_profile");

        // Remove a previously uploaded picture, if any
        String oldPic = user.getProfilePic();
        if (oldPic != null && oldPic.startsWith("data/photos/")
                && !oldPic.equals(path)) {
            photoService.deletePhoto(oldPic);
        }

        user.setProfilePic(path);
        if (!rewriteUsersFile()) {
            throw new IllegalArgumentException(
                    "Profile saved but users.txt could not be updated.");
        }
        return path;
    }

    // Reset a user's password (admin action, "forgot password" Option A).
    // Validation mirrors registration: blank passwords are rejected.
    public boolean resetPassword(String userID, String newPassword) {

        if (newPassword == null || newPassword.isBlank()) {
            return false;
        }

        for (int i = 0; i < userCount; i++) {

            if (users[i] != null && users[i].getUserID().equals(userID)) {

                users[i].setpassword(newPassword.trim());
                return rewriteUsersFile();
            }
        }
        return false;
    }

    // Rewrite the whole users.txt from memory
    private boolean rewriteUsersFile() {

        try (java.io.BufferedWriter writer = new java.io.BufferedWriter(
                new java.io.FileWriter("data/users.txt"))) {

            for (int i = 0; i < userCount; i++) {
                writer.write(users[i].toFileString());
                writer.newLine();
            }
            return true;

        } catch (java.io.IOException e) {
            System.out.println("Error saving users: " + e.getMessage());
            return false;
        }
    }

    // Login user. Returns every account matching the email and password
    // (the same email may hold one Donor and one Recipient account, so
    // the caller lets the user choose which role to enter as).
    public User[] loginUser(String email, String password) {

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {

            System.out.println("Please enter email and password.");
            return new User[0];
        }

        // Validate email format
        if (!isValidEmail(email)) {
            System.out.println("Invalid email format.");
            return new User[0];
        }

        User[] matches = new User[userCount];
        int n = 0;

        for (int i = 0; i < userCount; i++) {

            if (users[i].getemail().equalsIgnoreCase(email)
                    && users[i].getpassword().equals(password)) {
                matches[n] = users[i];
                n++;
            }
        }

        User[] result = new User[n];
        for (int i = 0; i < n; i++) {
            result[i] = matches[i];
        }

        if (n == 0) {
            System.out.println("Invalid email or password.");
        } else {
            System.out.println("Login successful! " + n
                    + " account(s) found for this email.");
        }

        return result;
    }

    // Convenience method: log in and return the account for ONE role.
    // Returns null when no account matches. The login screen can use
    // loginUser() instead when it wants to offer a role choice.
    public User loginUserAs(String email, String password, String role) {

        User[] accounts = loginUser(email, password);

        for (int i = 0; i < accounts.length; i++) {
            if (accounts[i].getRole().equalsIgnoreCase(role)) {
                return accounts[i];
            }
        }
        return null;
    }

    // Get all registered users
    public User[] getAllUsers() {

        User[] allUsers = new User[userCount];

        for (int i = 0; i < userCount; i++) {
            allUsers[i] = users[i];
        }

        return allUsers;
    }

    // ---------- A8: public user info (never exposes passwords) ----------

    // One row per user: userID, name, email, role, phone, area, pic.
    // Passwords are intentionally excluded so the admin screens and the
    // who-donated / who-requested displays never show them.
    public String[][] getPublicUserRows() {
        String[][] rows = new String[userCount][7];
        for (int i = 0; i < userCount; i++) {
            User u = users[i];
            if (u == null) {
                continue;
            }
            rows[i][0] = u.getUserID();
            rows[i][1] = u.getname();
            rows[i][2] = u.getemail();
            rows[i][3] = u.getRole();
            rows[i][4] = u.getPhone();
            rows[i][5] = u.getPreferredArea();
            rows[i][6] = u.getProfilePic();
        }
        return rows;
    }

    // Public info for one user by ID (null when not found).
    // Row: userID, name, email, role, phone, area, pic - no password.
    public String[] getPublicUserInfo(String userID) {
        for (int i = 0; i < userCount; i++) {
            if (users[i] != null && users[i].getUserID().equals(userID)) {
                User u = users[i];
                return new String[]{
                        u.getUserID(), u.getname(), u.getemail(),
                        u.getRole(), u.getPhone(), u.getPreferredArea(),
                        u.getProfilePic()};
            }
        }
        return null;
    }

    // ---------- Searchable accounts + activity counts (B5) ----------

    // Set by Main so account rows can include activity counts
    private DonationManager donationManager;
    private RequestManager requestManager;

    public void setDonationManager(DonationManager manager) {
        this.donationManager = manager;
    }

    public void setRequestManager(RequestManager manager) {
        this.requestManager = manager;
    }

    // Account table for the admin "manage users" screen, searchable by
    // name, email or role (case-insensitive partial match; blank query
    // returns all). Each row: userID, name, email, role, phone, area,
    // pic, donationCount, requestCount, receivedCount - no password.
    public String[][] searchUserRows(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();

        String[][] all = new String[userCount][10];
        int n = 0;
        for (int i = 0; i < userCount; i++) {
            User u = users[i];
            if (u == null) {
                continue;
            }
            if (!q.isEmpty()
                    && !u.getname().toLowerCase().contains(q)
                    && !u.getemail().toLowerCase().contains(q)
                    && !u.getRole().toLowerCase().contains(q)) {
                continue;
            }
            all[n][0] = u.getUserID();
            all[n][1] = u.getname();
            all[n][2] = u.getemail();
            all[n][3] = u.getRole();
            all[n][4] = u.getPhone();
            all[n][5] = u.getPreferredArea();
            all[n][6] = u.getProfilePic();
            all[n][7] = String.valueOf(countDonationsBy(u.getUserID()));
            all[n][8] = String.valueOf(countRequestsBy(u.getUserID()));
            all[n][9] = String.valueOf(countCompletedRequestsBy(u.getUserID()));
            n++;
        }

        String[][] result = new String[n][10];
        for (int i = 0; i < n; i++) {
            result[i] = all[i];
        }
        return result;
    }

    private int countDonationsBy(String userID) {
        if (donationManager == null) {
            return 0;
        }
        return donationManager.getDonationsByDonor(userID).length;
    }

    private int countRequestsBy(String userID) {
        if (requestManager == null) {
            return 0;
        }
        return requestManager.getRecipientRequests(userID).length;
    }

    private int countCompletedRequestsBy(String userID) {
        if (requestManager == null) {
            return 0;
        }
        model.DonationRequest[] mine = requestManager.getRecipientRequests(userID);
        int n = 0;
        for (int i = 0; i < mine.length; i++) {
            if (mine[i] != null && "Completed".equals(mine[i].getStatus())) {
                n++;
            }
        }
        return n;
    }
}
