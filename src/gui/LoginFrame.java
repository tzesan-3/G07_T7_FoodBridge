
package gui;

import javax.swing.*;
import java.awt.*;

import model.User;
import model.Admin;

import service.UserManager;
import service.DonationManager;
import service.RequestManager;
import service.DonationMatcher;

public class LoginFrame extends JFrame {

    private JTextField emailField;
    private JPasswordField passwordField;

    private UserManager userManager;
    private DonationManager donationManager;
    private RequestManager requestManager;
    private DonationMatcher matcher;

    public LoginFrame(UserManager userManager,
                      DonationManager donationManager,
                      RequestManager requestManager,
                      DonationMatcher matcher) {

        this.userManager = userManager;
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

        // Buttons
        JButton loginButton = new JButton("Login");
        JButton registerButton = new JButton("Register");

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

        // Button actions
        loginButton.addActionListener(e -> login());
        registerButton.addActionListener(e -> register());

        setVisible(true);
    }

    // Login method
    private void login() {

        String email = emailField.getText().trim();

        String password =
            new String(passwordField.getPassword());

        User loggedInUser =
            userManager.loginUser(email, password);

        if (loggedInUser != null) {

            String role = loggedInUser.getRole();

            JOptionPane.showMessageDialog(
                this,
                "Welcome, " + loggedInUser.getname()
                + "\nRole: " + role
            );

            // Donor login
            if (role.equalsIgnoreCase("Donor")) {

                JOptionPane.showMessageDialog(
                    this,
                    "Donor login successful!"
                );

            // Recipient login
            } else if (role.equalsIgnoreCase("Recipient")) {

                JOptionPane.showMessageDialog(
                    this,
                    "Recipient login successful!"
                );

            // Admin login
            } else if (role.equalsIgnoreCase("Admin")) {

                if (!(loggedInUser instanceof Admin)) {
                    JOptionPane.showMessageDialog(
                        this,
                        "Invalid admin account configuration."
                    );
                    return;
                }

                Admin admin = (Admin) loggedInUser;

                new AdminFrame(
                    admin,
                    userManager,
                    donationManager,
                    requestManager,
                    matcher
                );

                dispose();
            }

        } else {

            JOptionPane.showMessageDialog(
                this,
                "Invalid email or password.",
                "Login Failed",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Registration method
    private void register() {

        String userID = JOptionPane.showInputDialog(
            this, "Enter your User ID:"
        );

        if (userID == null || userID.trim().isEmpty()) return;

        String name = JOptionPane.showInputDialog(
            this, "Enter your name:"
        );

        if (name == null || name.trim().isEmpty()) return;

        String email = JOptionPane.showInputDialog(
            this, "Enter your email:"
        );

        if (email == null || email.trim().isEmpty()) return;

        // Password input
        JPasswordField passwordInput = new JPasswordField();

        int result = JOptionPane.showConfirmDialog(
            this,
            passwordInput,
            "Enter your password:",
            JOptionPane.OK_CANCEL_OPTION
        );

        if (result != JOptionPane.OK_OPTION) return;

        String password =
            new String(passwordInput.getPassword());

        if (password.isEmpty()) return;

        // Select role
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

        // Select donor type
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

        // Register user
        boolean success = userManager.registerUser(
            userID,
            name,
            email,
            password,
            role,
            donorType
        );

        if (success) {

            JOptionPane.showMessageDialog(
                this,
                "Registration successful! You can now login."
            );

        } else {

            JOptionPane.showMessageDialog(
                this,
                "Registration failed. Please check your details."
            );
        }
    }
}
