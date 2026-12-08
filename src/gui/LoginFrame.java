package gui;

import javax.swing.*;
import java.awt.*;

import model.User;
import model.Donor;
import model.Admin;
import service.UserManager;
import service.DonationManager;
import service.RequestManager;
import service.AdminManager;
import service.DonationMatcher;

public class LoginFrame extends JFrame {

    private JTextField emailField;
    private JPasswordField passwordField;

    private UserManager userManager;
    private DonationManager donationManager;
    private RequestManager requestManager;
    private AdminManager adminManager;
    private DonationMatcher matcher;

    public LoginFrame(UserManager userManager, AdminManager adminManager,
                      DonationManager donationManager,
                      RequestManager requestManager, DonationMatcher matcher) {

        this.userManager = userManager;
        this.adminManager = adminManager;
        this.donationManager = donationManager;
        this.requestManager = requestManager;
        this.matcher = matcher;

        // Window settings
        setTitle("FoodBridge - Login");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        // Main panel
        JPanel panel = new JPanel();
        panel.setLayout(new GridLayout(5, 1, 10, 10));
        panel.setBorder(
            BorderFactory.createEmptyBorder(20, 30, 20, 30)
        );

        // Title
        JLabel titleLabel = new JLabel(
            "Welcome to FoodBridge",
            SwingConstants.CENTER
        );

        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));

        // Email
        JLabel emailLabel = new JLabel("Email:");
        emailField = new JTextField();

        // Password
        JLabel passwordLabel = new JLabel("Password:");
        passwordField = new JPasswordField();

        // Login button
        JButton loginButton = new JButton("Login");

        // Register button
        JButton registerButton = new JButton("Register");

        // Button panel
        JPanel buttonPanel = new JPanel();
        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);

        // Add components
        panel.add(titleLabel);
        panel.add(emailLabel);
        panel.add(emailField);
        panel.add(passwordLabel);
        panel.add(passwordField);

        add(panel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        // Login button action
        loginButton.addActionListener(e -> login());

        // Register button action
        registerButton.addActionListener(e -> register());

        setVisible(true);
    }

    // Login method
    private void login() {

        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());

        // Validate email format
        if (!userManager.isValidEmail(email)) {

            JOptionPane.showMessageDialog(
                this,
                "Invalid email format. Please enter a valid email address (e.g. example@gmail.com).",
                "Invalid Email",
                JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        // Admin login
        Admin admin = adminManager.loginAdmin(email, password);

        if (admin != null) {

            new AdminFrame(admin, userManager, donationManager,
                    requestManager, matcher);
            dispose();
            return;
        }

        // Normal Donor / Recipient login: one email may hold both
        // a Donor and a Recipient account, so the user picks a role
        User[] accounts = userManager.loginUser(email, password);

        if (accounts.length == 0) {

            JOptionPane.showMessageDialog(
                this,
                "Invalid email or password.",
                "Login Failed",
                JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        User loggedInUser = accounts[0];

        // Both roles exist for this email: let the user choose
        if (accounts.length > 1) {

            String[] roleOptions = new String[accounts.length];

            for (int i = 0; i < accounts.length; i++) {
                roleOptions[i] = accounts[i].getRole() + " ("
                        + accounts[i].getUserID() + ")";
            }

            String chosen = (String) JOptionPane.showInputDialog(
                this,
                "This email has both accounts.\nLogin as:",
                "Choose Role",
                JOptionPane.QUESTION_MESSAGE,
                null,
                roleOptions,
                roleOptions[0]
            );

            if (chosen == null) {
                return;   // cancelled, stay on the login screen
            }

            for (int i = 0; i < accounts.length; i++) {
                if (roleOptions[i].equals(chosen)) {
                    loggedInUser = accounts[i];
                    break;
                }
            }
        }

        String role = loggedInUser.getRole();

        JOptionPane.showMessageDialog(
            this,
            "Welcome, " + loggedInUser.getname()
            + "\nRole: " + role
        );

        if (role.equalsIgnoreCase("Donor")) {

            new DonorFrame((Donor) loggedInUser, donationManager);
            dispose();

        } else if (role.equalsIgnoreCase("Recipient")) {

            new RecipientFrame(
                    loggedInUser.getUserID(),
                    requestManager,
                    donationManager,
                    () -> new LoginFrame(userManager, adminManager,
                            donationManager, requestManager, matcher)
            ).setVisible(true);

            dispose();

        } else if (role.equalsIgnoreCase("Admin")) {

            JOptionPane.showMessageDialog(
                this, "Admin login successful!"
            );
        }
    }

    // Registration method
    private void register() {

        // Enter name
        String name = JOptionPane.showInputDialog(
            this, "Enter your name:"
        );

        if (name == null) return;

        // Enter email
        String email = JOptionPane.showInputDialog(
            this, "Enter your email:"
        );

        if (email == null) return;

        email = email.trim();

        // Validate email format
        if (!userManager.isValidEmail(email)) {

            JOptionPane.showMessageDialog(
                this,
                "Invalid email format. Please enter a valid email address (e.g. example@gmail.com).",
                "Invalid Email",
                JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        // Password input with hidden characters
        JPasswordField passwordInput = new JPasswordField();

        int result = JOptionPane.showConfirmDialog(
            this,
            passwordInput,
            "Enter your password:",
            JOptionPane.OK_CANCEL_OPTION
        );

        if (result != JOptionPane.OK_OPTION) return;

        String password = new String(passwordInput.getPassword());

        // Select user role
        String[] roles = {"Donor", "Recipient"};

        String role = (String) JOptionPane.showInputDialog(
            this,
            "Select your role:",
            "Registration",
            JOptionPane.QUESTION_MESSAGE,
            null,
            roles,
            roles[0]
        );

        if (role == null) return;

        String donorType = null;

        // Ask donor type only if user selects Donor
        if (role.equals("Donor")) {

            String[] donorTypes = {
                "Individual", "Organisation"
            };

            donorType = (String) JOptionPane.showInputDialog(
                this,
                "Select your donor type:",
                "Donor Type",
                JOptionPane.QUESTION_MESSAGE,
                null,
                donorTypes,
                donorTypes[0]
            );

            if (donorType == null) return;
        }

        // Register user using automatic User ID generation
        boolean success = userManager.registerUser(
            name,
            email,
            password,
            role,
            donorType
        );

        if (success) {

            // Find the newly registered user (match email AND role,
            // because one email can hold two accounts)
            User[] allUsers = userManager.getAllUsers();
            String newUserID = "";

            for (User user : allUsers) {

                if (user.getemail().equalsIgnoreCase(email)
                        && user.getRole().equalsIgnoreCase(role)) {
                    newUserID = user.getUserID();
                    break;
                }
            }

            JOptionPane.showMessageDialog(
                this,
                "Registration successful!\n"
                + "Your User ID is: " + newUserID
                + "\nYou can now login."
            );

        } else {

            JOptionPane.showMessageDialog(
                this,
                "Registration failed. Please check your details.",
                "Registration Failed",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
