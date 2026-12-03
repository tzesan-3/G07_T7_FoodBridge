
package gui;

import javax.swing.*;
import java.awt.*;

import model.Admin;
import model.User;
import model.FoodDonation;
import model.DonationRequest;

import service.UserManager;
import service.DonationManager;
import service.RequestManager;
import service.DonationMatcher;

public class AdminFrame extends JFrame {

    private Admin admin;

    private UserManager userManager;
    private DonationManager donationManager;
    private RequestManager requestManager;
    private DonationMatcher matcher;

    private JTextArea outputArea;

    public AdminFrame(Admin admin,
                      UserManager userManager,
                      DonationManager donationManager,
                      RequestManager requestManager,
                      DonationMatcher matcher) {

        this.admin = admin;
        this.userManager = userManager;
        this.donationManager = donationManager;
        this.requestManager = requestManager;
        this.matcher = matcher;

        setTitle("FoodBridge - Admin Dashboard");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        createGUI();

        setVisible(true);
    }

    private void createGUI() {

        setLayout(new BorderLayout());

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(39, 90, 65));
        header.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel("FoodBridge Admin Dashboard");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Arial", Font.BOLD, 22));

        JLabel welcome = new JLabel(
                "Welcome, " + admin.getname()
        );
        welcome.setForeground(Color.WHITE);

        header.add(title, BorderLayout.WEST);
        header.add(welcome, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        // Sidebar
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new GridLayout(6, 1, 5, 5));
        sidebar.setPreferredSize(new Dimension(190, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));

        JButton dashboardButton = new JButton("Dashboard");
        JButton usersButton = new JButton("Manage Users");
        JButton donationsButton = new JButton("Manage Donations");
        JButton requestsButton = new JButton("Manage Requests");
        JButton matchingButton = new JButton("AI Recommendations");
        JButton logoutButton = new JButton("Logout");

        sidebar.add(dashboardButton);
        sidebar.add(usersButton);
        sidebar.add(donationsButton);
        sidebar.add(requestsButton);
        sidebar.add(matchingButton);
        sidebar.add(logoutButton);

        add(sidebar, BorderLayout.WEST);

        // Main content
        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        outputArea.setMargin(new Insets(15, 15, 15, 15));

        JScrollPane scrollPane = new JScrollPane(outputArea);

        add(scrollPane, BorderLayout.CENTER);

        // Button actions
        dashboardButton.addActionListener(e -> showDashboard());

        usersButton.addActionListener(e -> showUsers());

        donationsButton.addActionListener(e -> searchDonation());

        requestsButton.addActionListener(e -> manageRequest());

        matchingButton.addActionListener(e -> showRecommendations());

        logoutButton.addActionListener(e -> logout());

        showDashboard();
    }

    // Dashboard
    private void showDashboard() {

        outputArea.setText("");

        outputArea.append("====================================\n");
        outputArea.append("          ADMIN DASHBOARD\n");
        outputArea.append("====================================\n\n");

        outputArea.append("Welcome, " + admin.getname() + "\n\n");

        outputArea.append("REQUEST STATISTICS\n");
        outputArea.append("------------------------------\n");

        outputArea.append(
                "Total Requests: "
                + requestManager.getRequestCount() + "\n"
        );

        outputArea.append(
                "Pending Requests: "
                + requestManager.countRequestsByStatus("Pending") + "\n"
        );

        outputArea.append(
                "Approved Requests: "
                + requestManager.countRequestsByStatus("Approved") + "\n"
        );

        outputArea.append(
                "Rejected Requests: "
                + requestManager.countRequestsByStatus("Rejected") + "\n"
        );

        outputArea.append("\n");
        outputArea.append("Select a function from the sidebar.\n");
    }

    // Manage users
    private void showUsers() {

        outputArea.setText("");

        outputArea.append("====================================\n");
        outputArea.append("             MANAGE USERS\n");
        outputArea.append("====================================\n\n");

        outputArea.append(
                "User registration and login are handled by UserManager.\n\n"
        );

        outputArea.append(
                "Your current UserManager does not provide a method\n"
                + "to retrieve all registered users.\n\n"
        );

        outputArea.append(
                "A user-listing function will require access to its\n"
                + "user array through a public getter.\n"
        );
    }

    // Manage donations
    private void searchDonation() {

        String donationID = JOptionPane.showInputDialog(
                this,
                "Enter Donation ID:"
        );

        if (donationID == null || donationID.isBlank()) {
            return;
        }

        FoodDonation donation =
                donationManager.findDonationByID(donationID.trim());

        outputArea.setText("");
        outputArea.append("========== DONATION DETAILS ==========\n\n");

        if (donation == null) {

            outputArea.append("Donation not found.");

        } else {

            outputArea.append(donation.toString());
        }
    }

    // Manage requests
    private void manageRequest() {

        String requestID = JOptionPane.showInputDialog(
                this,
                "Enter Request ID:"
        );

        if (requestID == null || requestID.isBlank()) {
            return;
        }

        DonationRequest request =
                requestManager.getRequest(requestID.trim());

        outputArea.setText("");

        if (request == null) {

            outputArea.append("Request not found.");
            return;
        }

        outputArea.append("========== REQUEST DETAILS ==========\n\n");

        outputArea.append("Request ID: " + request.getRequestId() + "\n");
        outputArea.append("Recipient ID: " + request.getRecipientId() + "\n");
        outputArea.append("Donation ID: " + request.getDonationId() + "\n");
        outputArea.append("Quantity: " + request.getQuantity() + "\n");
        outputArea.append("Status: " + request.getStatus() + "\n\n");

        if (!request.getStatus().equalsIgnoreCase("Pending")) {

            outputArea.append(
                    "This request has already been processed."
            );

            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Approve this request?\n"
                + "Choose Yes to approve, No to reject.",
                "Manage Request",
                JOptionPane.YES_NO_CANCEL_OPTION
        );

        try {

            if (choice == JOptionPane.YES_OPTION) {

                requestManager.approveRequest(requestID.trim());

                outputArea.append("\nRequest approved.");

            } else if (choice == JOptionPane.NO_OPTION) {

                requestManager.rejectRequest(requestID.trim());

                outputArea.append("\nRequest rejected.");

            } else {

                outputArea.append("\nNo changes made.");
            }

        } catch (Exception ex) {

            outputArea.append(
                    "\nError: " + ex.getMessage()
            );
        }
    }

    // AI donation recommendations
    private void showRecommendations() {

        JTextField categoryField = new JTextField();
        JTextField quantityField = new JTextField();
        JTextField locationField = new JTextField();

        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 10));

        panel.add(new JLabel("Food Category:"));
        panel.add(categoryField);

        panel.add(new JLabel("Required Quantity:"));
        panel.add(quantityField);

        panel.add(new JLabel("Collection Location:"));
        panel.add(locationField);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Find Suitable Donations",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            String category = categoryField.getText().trim();
            int quantity = Integer.parseInt(
                    quantityField.getText().trim()
            );
            String location = locationField.getText().trim();

            if (category.isEmpty()
                    || location.isEmpty()
                    || quantity <= 0) {

                JOptionPane.showMessageDialog(
                        this,
                        "Please enter valid information."
                );

                return;
            }

            var matches = matcher.findMatches(
                    donationManager,
                    category,
                    quantity,
                    location
            );

            outputArea.setText("");

            outputArea.append("====================================\n");
            outputArea.append("       AI DONATION RECOMMENDATIONS\n");
            outputArea.append("====================================\n\n");

            if (matches.length == 0) {

                outputArea.append(
                        "No suitable donation matches found."
                );

            } else {

                for (int i = 0; i < matches.length; i++) {

                    outputArea.append(
                            "Recommendation " + (i + 1) + "\n"
                    );

                    outputArea.append(
                            matches[i].toString() + "\n\n"
                    );
                }
            }

        } catch (NumberFormatException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Quantity must be a valid number."
            );

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Error: " + ex.getMessage()
            );
        }
    }

    // Logout
    private void logout() {

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Logout",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {
            dispose();
        }
    }
}
