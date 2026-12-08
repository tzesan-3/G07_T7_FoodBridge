package service;

import java.io.*;
import model.User;
import model.Donor;

public class FileManager {

    private static final String USER_FILE = "data/users.txt";

    // Save user information into users.txt (append for new registrations)
    public static void saveUser(User user) {

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(USER_FILE, true))) {

            writer.write(user.toFileString());
            writer.newLine();

        } catch (IOException e) {
            System.out.println("Error saving user: " + e.getMessage());
        }
    }

    // Load users from users.txt.
    // Accepts both the old 6-field format and the new 10-field format.
    public static void loadUsers(UserManager userManager) {

        File file = new File(USER_FILE);

        if (!file.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new FileReader(file))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] data = line.split("\\|", -1);

                if (data.length >= 6) {

                    String userID = data[0];
                    String name = data[1];
                    String email = data[2];
                    String password = data[3];
                    String role = data[4];
                    String donorType = data[5];

                    // Profile fields: empty when loading an old 6-field line
                    String phone = data.length > 6 ? data[6] : "";
                    String area = data.length > 7 ? data[7] : "";
                    String about = data.length > 8 ? data[8] : "";
                    String pic = data.length > 9 ? data[9] : "";

                    userManager.addUserFromFile(
                        userID, name, email,
                        password, role, donorType,
                        phone, area, about, pic
                    );
                }
            }

        } catch (IOException e) {
            System.out.println("Error loading users: " + e.getMessage());
        }
    }
}
