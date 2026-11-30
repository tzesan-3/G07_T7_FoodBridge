/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package service;

import java.io.*;
import model.User;
import model.Donor;
import model.Recipient;

public class FileManager {
    
    private static final String USER_FILE = "data/users.txt";
    
    //Save user information into users.txt
    public static void saveUser(User user) {

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(USER_FILE, true))) {

            String donorType = "-";

            if (user instanceof Donor) {
                donorType = ((Donor) user).getDonorType();
            }

            writer.write(
                user.getUserID() + ","
                + user.getname() + ","
                + user.getemail() + ","
                + user.getpassword() + ","
                + user.getRole() + ","
                + donorType
            );

            writer.newLine();

        } catch (IOException e) {
            System.out.println("Error saving user: " + e.getMessage());
        }
    }

    // Load users from users.txt
    public static void loadUsers(UserManager userManager) {

        File file = new File(USER_FILE);

        if (!file.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new FileReader(file))) {

            String line;

            while ((line = reader.readLine()) != null) {

                String[] data = line.split(",", -1);

                if (data.length == 6) {

                    String userID = data[0];
                    String name = data[1];
                    String email = data[2];
                    String password = data[3];
                    String role = data[4];
                    String donorType = data[5];

                    userManager.registerUser(
                        userID, name, email,
                        password, role, donorType
                    );
                }
            }

        } catch (IOException e) {
            System.out.println("Error loading users: " + e.getMessage());
        }
    }
}


