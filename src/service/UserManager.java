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

        // Check duplicate email
        if (isEmailRegistered(email)) {
            System.out.println("Email is already registered.");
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

        if (isEmailRegistered(email) || userCount >= users.length) {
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

                users[i].updateProfile(phone, preferredArea, aboutMe, profilePic);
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

    // Login user
    public User loginUser(String email, String password) {

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {

            System.out.println("Please enter email and password.");
            return null;
        }

        // Validate email format
        if (!isValidEmail(email)) {
            System.out.println("Invalid email format.");
            return null;
        }

        for (int i = 0; i < userCount; i++) {

            if (users[i].getemail().equalsIgnoreCase(email)
                    && users[i].getpassword().equals(password)) {

                System.out.println("Login successful!");
                System.out.println("Welcome, " + users[i].getname());

                return users[i];
            }
        }

        System.out.println("Invalid email or password.");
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
}
