/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package service;

import model.User;
import model.Donor;
import model.Recipient;
import service.FileManager;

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

    // Register a new user
    public boolean registerUser(String userID, String name,
                                String email, String password,
                                String role, String donorType) {

        // Check required fields
        if (userID == null || userID.isBlank()
                || name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()
                || role == null || role.isBlank()) {

            System.out.println("Please fill in all required fields.");
            return false;
        }

        // Check duplicate email
        if (isEmailRegistered(email)) {
            System.out.println("Email is already registered.");
            return false;
        }

        // Check array capacity
        if (userCount >= users.length) {
            System.out.println("Registration is unavailable. User limit reached.");
            return false;
        }

        User newUser;

        // Create user based on selected role
        if (role.equalsIgnoreCase("Donor")) {

            // Validate donor type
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

        // Store user in array
        users[userCount] = newUser;
        userCount++;
        
        FileManager.saveUser(newUser);

        System.out.println("Registration successful!");
        return true;
    }

    // Login user
    public User loginUser(String email, String password) {

        // Check empty login details
        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {

            System.out.println("Please enter email and password.");
            return null;
        }

        // Check registered users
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
}
