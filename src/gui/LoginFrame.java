package gui;

import javax.swing.*;
import java.awt.*;

import model.User;
import service.UserManager;
import model.Donor;
import service.DonationManager;
import service.RequestManager;

public class LoginFrame extends JFrame {
    
    private JTextField emailField;
    private JPasswordField passwordField;

    private UserManager userManager;
    private DonationManager donationManager;  
    private RequestManager requestManager;
    
    public LoginFrame(UserManager userManager,DonationManager donationManager,RequestManager requestManager) {
        this.userManager = userManager;
        this.donationManager = donationManager;
        this.requestManager = requestManager;
        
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

        String password =
            new String(passwordField.getPassword());

        // Check login details
        User loggedInUser =
            userManager.loginUser(email, password);

        if (loggedInUser != null) {

            String role = loggedInUser.getRole();

            JOptionPane.showMessageDialog(
                this,
                "Welcome, " + loggedInUser.getname()
                + "\nRole: " + role
            );

            // Role detection
            if (role.equalsIgnoreCase("Donor")) {

                new DonorFrame((Donor) loggedInUser, donationManager);
                dispose();

            } else if (role.equalsIgnoreCase("Recipient")) {
                RecipientFrame recipientFrame = new RecipientFrame(
                        loggedInUser.getUserID(),
                        requestManager,
                        donationManager,
                        () -> new LoginFrame(
                        userManager,
                        donationManager,
                        requestManager
                        )
                );
                recipientFrame.setVisible(true);
                dispose();
            
                } else if (role.equalsIgnoreCase("Admin")) {

                JOptionPane.showMessageDialog(
                    this, "Admin login successful!"
                );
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

        if (userID == null) return;

        String name = JOptionPane.showInputDialog(
            this, "Enter your name:"
        );

        if (name == null) return;

        String email = JOptionPane.showInputDialog(
            this, "Enter your email:"
        );

        if (email == null) return;

        // Password input with hidden characters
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

        // Register user using UserManager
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
