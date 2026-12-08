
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
import service.AdminManager;
import exception.InvalidRequestException;

public class AdminFrame extends JFrame {

    private final Admin admin;
    private final UserManager userManager;
    private final DonationManager donationManager;
    private final RequestManager requestManager;
    private final DonationMatcher matcher;

    private JTextArea outputArea;

    // CardLayout components
    private JPanel centerPanel;
    private JPanel dashboardPanel;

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
        setSize(980, 650);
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

        String adminName = (admin != null && admin.getname() != null)
                ? admin.getname() : "Admin";

        JLabel welcome = new JLabel("Welcome, " + adminName);
        welcome.setForeground(Color.WHITE);
        welcome.setFont(new Font("Arial", Font.PLAIN, 14));

        header.add(title, BorderLayout.WEST);
        header.add(welcome, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Sidebar
        JPanel sidebar = new JPanel(new GridLayout(8, 1, 6, 6));
        sidebar.setPreferredSize(new Dimension(210, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));

        JButton dashboardButton = new JButton("Dashboard & Stats");
        JButton usersButton = new JButton("Manage Users");
        JButton donationsButton = new JButton("Manage Donations");
        JButton requestsButton = new JButton("Manage Requests");
        JButton matchingButton = new JButton("AI Recommendations");
        JButton reportButton = new JButton("Save & Load Report");
        JButton refreshButton = new JButton("Refresh Dashboard");
        JButton logoutButton = new JButton("Logout");

        sidebar.add(dashboardButton);
        sidebar.add(usersButton);
        sidebar.add(donationsButton);
        sidebar.add(requestsButton);
        sidebar.add(matchingButton);
        sidebar.add(reportButton);
        sidebar.add(refreshButton);
        sidebar.add(logoutButton);

        add(sidebar, BorderLayout.WEST);

        // Main content area
        centerPanel = new JPanel(new CardLayout());

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        outputArea.setMargin(new Insets(15, 15, 15, 15));

        JScrollPane scrollPane = new JScrollPane(outputArea);
        centerPanel.add(scrollPane, "OUTPUT");

        add(centerPanel, BorderLayout.CENTER);

        // Sidebar listeners
        dashboardButton.addActionListener(e -> showDashboard());

        usersButton.addActionListener(e -> {
            showOutputArea();
            showUsers();
        });

        donationsButton.addActionListener(e -> {
            showOutputArea();
            manageDonations();
        });

        requestsButton.addActionListener(e -> {
            showOutputArea();
            manageRequests();
        });

        matchingButton.addActionListener(e -> {
            showOutputArea();
            showRecommendations();
        });

        reportButton.addActionListener(e -> {
            showOutputArea();
            handleReportActions();
        });

        refreshButton.addActionListener(e -> showDashboard());

        logoutButton.addActionListener(e -> logout());

        showDashboard();
    }

    // Switch to normal output area
    private void showOutputArea() {
        CardLayout layout = (CardLayout) centerPanel.getLayout();
        layout.show(centerPanel, "OUTPUT");
    }

    // 1. Dashboard & Basic Statistics
    private void showDashboard() {

        FoodDonation[] donations = (donationManager != null)
                ? donationManager.getAllDonations() : new FoodDonation[0];

        int totalDonations = donations.length;
        int availableCount = 0;
        int reservedCount = 0;
        int completedDonationCount = 0;
        int totalRemainingQty = 0;

        for (int i = 0; i < donations.length; i++) {
            FoodDonation d = donations[i];

            if (d == null) {
                continue;
            }

            totalRemainingQty += d.getRemainingQuantity();

            String st = d.getStatus();

            if ("AVAILABLE".equalsIgnoreCase(st)) {
                availableCount++;
            } else if ("RESERVED".equalsIgnoreCase(st)) {
                reservedCount++;
            } else if ("COMPLETED".equalsIgnoreCase(st)) {
                completedDonationCount++;
            }
        }

        int totalRequests = (requestManager != null)
                ? requestManager.getRequestCount() : 0;

        int pendingRequests = (requestManager != null)
                ? requestManager.countRequestsByStatus("Pending") : 0;

        int approvedRequests = (requestManager != null)
                ? requestManager.countRequestsByStatus("Approved") : 0;

        int rejectedRequests = (requestManager != null)
                ? requestManager.countRequestsByStatus("Rejected") : 0;
        
        int handedOverRequests = (requestManager != null)
        ? requestManager.countRequestsByStatus("Handed Over") : 0;
       
        int completedRequests = (requestManager != null)
                ? requestManager.countRequestsByStatus("Completed") : 0;

        User[] users = (userManager != null)
                ? userManager.getAllUsers() : new User[0];

        String adminName = (admin != null && admin.getname() != null)
                ? admin.getname() : "Admin";

        // Remove old dashboard before creating a new one
        if (dashboardPanel != null) {
            centerPanel.remove(dashboardPanel);
        }

        // Create dashboard panel
        dashboardPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        dashboardPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        // System Statistics
        JTextArea systemStats = new JTextArea();
        systemStats.setEditable(false);
        systemStats.setFont(new Font("Monospaced", Font.PLAIN, 14));
        systemStats.setMargin(new Insets(15, 15, 15, 15));

        systemStats.setText(
                "SYSTEM STATISTICS\n\n"
                + "Welcome, " + adminName + "\n\n"
                + "Registered Users: " + users.length + "\n"
                + "Total Donations: " + totalDonations + "\n\n"
                + "Available Donations: " + availableCount + "\n"
                + "Reserved Donations: " + reservedCount + "\n"
                + "Fully Allocated Donations: " + completedDonationCount + "\n"
                + "Unallocated Quantity: " + totalRemainingQty
        );

        systemStats.setBorder(
                BorderFactory.createTitledBorder("System Statistics")
        );

        // Request Statistics
        JTextArea requestStats = new JTextArea();
        requestStats.setEditable(false);
        requestStats.setFont(new Font("Monospaced", Font.PLAIN, 14));
        requestStats.setMargin(new Insets(15, 15, 15, 15));

        requestStats.setText(
                "REQUEST STATISTICS\n\n"
                + "Total Requests: " + totalRequests + "\n\n"
                + "Pending Requests: " + pendingRequests + "\n"
                + "Approved Requests: " + approvedRequests + "\n"
                + "Rejected Requests: " + rejectedRequests + "\n"
                + "Handed Over Requests: " + handedOverRequests + "\n"
                + "Completed Requests: " + completedRequests
        );

        requestStats.setBorder(
                BorderFactory.createTitledBorder("Request Statistics")
        );

        dashboardPanel.add(new JScrollPane(systemStats));
        dashboardPanel.add(new JScrollPane(requestStats));

        centerPanel.add(dashboardPanel, "DASHBOARD");

        CardLayout layout = (CardLayout) centerPanel.getLayout();
        layout.show(centerPanel, "DASHBOARD");

        centerPanel.revalidate();
        centerPanel.repaint();
    }

    // 2. View Users
    private void showUsers() {
        User[] users = (userManager != null)
                ? userManager.getAllUsers() : new User[0];

        outputArea.setText("");
        outputArea.append("========================================================\n");
        outputArea.append("                   REGISTERED USERS (" + users.length + ")\n");
        outputArea.append("========================================================\n\n");

        if (users.length == 0) {
            outputArea.append("No registered users found.\n");
            return;
        }

        for (int i = 0; i < users.length; i++) {
            User u = users[i];

            if (u == null) {
                continue;
            }

            outputArea.append((i + 1) + ". ID: " + u.getUserID()
                    + " | Name: " + u.getname()
                    + " | Email: " + u.getemail()
                    + " | Role: " + u.getRole() + "\n");

            outputArea.append("--------------------------------------------------------\n");
        }
    }

    // 3. Manage Donations
    private void manageDonations() {
        String[] options = {
            "List All Donations",
            "Search by Donation ID"
        };

        int choice = JOptionPane.showOptionDialog(
                this,
                "Choose a donation action. Status is updated automatically.",
                "Manage Donations",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 0) {
            FoodDonation[] donations = (donationManager != null)
                    ? donationManager.getAllDonations() : new FoodDonation[0];

            outputArea.setText("");
            outputArea.append("========================================================\n");
            outputArea.append("                    ALL DONATIONS (" + donations.length + ")\n");
            outputArea.append("========================================================\n\n");

            if (donations.length == 0) {
                outputArea.append("No donations found.\n");
                return;
            }

            for (int i = 0; i < donations.length; i++) {
                if (donations[i] != null) {
                    outputArea.append("#" + (i + 1) + " "
                            + donations[i].toString() + "\n");

                    outputArea.append("--------------------------------------------------------\n");
                }
            }

        } else if (choice == 1) {
            String donationID = JOptionPane.showInputDialog(
                    this, "Enter Donation ID:");

            if (donationID == null || donationID.trim().isEmpty()) {
                return;
            }

            FoodDonation donation = (donationManager != null)
                    ? donationManager.findDonationByID(donationID.trim())
                    : null;

            outputArea.setText("");
            outputArea.append("========== DONATION DETAILS ==========\n\n");
            outputArea.append(donation == null
                    ? "Donation not found.\n"
                    : donation.toString() + "\n");
        }
    }

    // 4. Manage Requests
    private void manageRequests() {

        if (requestManager == null) {
            outputArea.setText("Request Manager is not available.\n");
            return;
        }

        String[] options = {
            "List All Requests",
            "Approve / Reject by ID"
        };

        int choice = JOptionPane.showOptionDialog(
                this,
                "Choose a request action:",
                "Manage Requests",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 0) {
            DonationRequest[] requests = requestManager.getAllRequests();

            outputArea.setText("");
            outputArea.append("========================================================\n");
            outputArea.append("                    ALL REQUESTS (" + requests.length + ")\n");
            outputArea.append("========================================================\n\n");

            if (requests.length == 0) {
                outputArea.append("No requests found.\n");
                return;
            }

            for (int i = 0; i < requests.length; i++) {
                if (requests[i] != null) {
                    outputArea.append("#" + (i + 1) + "\n");
                    renderRequestDetails(requests[i]);
                    outputArea.append("--------------------------------------------------------\n");
                }
            }
            return;
        }

        if (choice != 1) {
            return;
        }

        String requestID = JOptionPane.showInputDialog(
                this, "Enter Request ID:");

        if (requestID == null || requestID.trim().isEmpty()) {
            return;
        }

        String trimmedId = requestID.trim();
        DonationRequest request = requestManager.getRequest(trimmedId);

        outputArea.setText("");

        if (request == null) {
            outputArea.append("Request not found.\n");
            return;
        }

        renderRequestDetails(request);

        // Only Pending requests can be approved or rejected
        if (!"Pending".equalsIgnoreCase(request.getStatus())) {
            outputArea.append("\nOnly Pending requests can be approved or rejected.\n");
            return;
        }

        int action = JOptionPane.showConfirmDialog(
                this,
                "Approve this request?\nChoose Yes to approve, No to reject.",
                "Manage Request",
                JOptionPane.YES_NO_CANCEL_OPTION
        );

        try {
            if (action == JOptionPane.YES_OPTION) {

                requestManager.approveRequest(trimmedId);

                boolean requestSaved = requestManager.saveRequests();

                DonationRequest updated = requestManager.getRequest(trimmedId);

                outputArea.setText("");
                renderRequestDetails(updated != null ? updated : request);
                outputArea.append("\nRequest approved.\n");

                if (!requestSaved) {
                    outputArea.append("Warning: Request data could not be saved.\n");
                }

            } else if (action == JOptionPane.NO_OPTION) {

                requestManager.rejectRequest(trimmedId);

                boolean requestSaved = requestManager.saveRequests();

                DonationRequest updated = requestManager.getRequest(trimmedId);

                outputArea.setText("");
                renderRequestDetails(updated != null ? updated : request);
                outputArea.append("\nRequest rejected.\n");

                if (!requestSaved) {
                    outputArea.append("Warning: Request data could not be saved.\n");
                }

            } else {
                outputArea.append("\nNo changes made.\n");
            }

        } catch (InvalidRequestException ex) {
            outputArea.append("\nError: " + ex.getMessage() + "\n");
        }
    }

    private void renderRequestDetails(DonationRequest request) {
        outputArea.append("Request ID:   " + request.getRequestId() + "\n");
        outputArea.append("Recipient ID: " + request.getRecipientId() + "\n");
        outputArea.append("Donation ID:  " + request.getDonationId() + "\n");
        outputArea.append("Quantity:     " + request.getQuantity() + "\n");
        outputArea.append("Status:       " + request.getStatus() + "\n");
    }

    // 5. AI Recommendations Screen
    private void showRecommendations() {
        if (matcher == null || donationManager == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Recommendation service or donation manager is not available.",
                    "Service Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        String[] categories = {
            "Bakery", "Cooked Food", "Fruits", "Vegetables",
            "Grains", "Canned Food", "Drinks", "Other"
        };

        JComboBox<String> categoryBox = new JComboBox<>(categories);
        JTextField quantityField = new JTextField();
        JTextField locationField = new JTextField();

        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 10));
        panel.add(new JLabel("Food Category:"));
        panel.add(categoryBox);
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
            String category = (String) categoryBox.getSelectedItem();
            int quantity = Integer.parseInt(quantityField.getText().trim());
            String location = locationField.getText().trim();

            if (category == null || category.trim().isEmpty() || location.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Food category and collection location cannot be empty.",
                        "Input Error",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            if (quantity <= 0) {
                JOptionPane.showMessageDialog(
                        this,
                        "Required quantity must be greater than zero.",
                        "Input Error",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            DonationMatcher.MatchResult[] matches = matcher.findMatches(
                    donationManager,
                    category,
                    quantity,
                    location
            );

            outputArea.setText("");
            outputArea.append("========================================================\n");
            outputArea.append("               AI DONATION RECOMMENDATIONS\n");
            outputArea.append("========================================================\n\n");

            if (matches == null || matches.length == 0) {
                outputArea.append("No suitable donation matches found.\n");
                return;
            }

            for (int i = 0; i < matches.length; i++) {
                DonationMatcher.MatchResult match = matches[i];

                if (match == null) {
                    continue;
                }

                outputArea.append("========================================\n");
                outputArea.append("RANK: #" + (i + 1) + "\n");
                outputArea.append("MATCH SCORE: " + match.getScore() + " / 100\n");
                outputArea.append("========================================\n");
                outputArea.append("Donation ID:        " + match.getDonationID() + "\n");
                outputArea.append("Food:               " + match.getFoodName() + "\n");
                outputArea.append("Category:           " + match.getCategory() + "\n");
                outputArea.append("Available Quantity: " + match.getQuantityAvailable() + "\n");
                outputArea.append("Requested Quantity: " + match.getQuantityRequested() + "\n");
                outputArea.append("Location:           " + match.getLocation() + "\n");
                outputArea.append("Expiry Date:        " + match.getExpiryDate() + "\n\n");
                outputArea.append("REASON FOR MATCHING:\n");
                outputArea.append(match.getExplanation() + "\n\n");
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Quantity must be a valid number.",
                    "Input Error",
                    JOptionPane.ERROR_MESSAGE
            );
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Matching failed: " + ex.getMessage(),
                    "Matching Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // 6. Save & Load Report
    private void handleReportActions() {
        String[] options = {
            "Generate & Save Report",
            "Reload Saved Report"
        };

        int choice = JOptionPane.showOptionDialog(
                this,
                "Choose a report action:",
                "Admin Report",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 0) {
            FoodDonation[] donations = (donationManager != null)
                    ? donationManager.getAllDonations() : new FoodDonation[0];

            int totalRemainingQty = 0;

            for (int i = 0; i < donations.length; i++) {
                if (donations[i] != null) {
                    totalRemainingQty += donations[i].getRemainingQuantity();
                }
            }

            int userCount = (userManager != null)
                    ? userManager.getAllUsers().length : 0;

            String adminName = (admin != null && admin.getname() != null)
                    ? admin.getname() : "Admin";

            int totalRequests = (requestManager != null)
                    ? requestManager.getRequestCount() : 0;

            int pendingRequests = (requestManager != null)
                    ? requestManager.countRequestsByStatus("Pending") : 0;

            int approvedRequests = (requestManager != null)
                    ? requestManager.countRequestsByStatus("Approved") : 0;

            int rejectedRequests = (requestManager != null)
                    ? requestManager.countRequestsByStatus("Rejected") : 0;
            
            int handedOverRequests = (requestManager != null)
                    ? requestManager.countRequestsByStatus("Handed Over") : 0;

            int completedRequests = (requestManager != null)
                    ? requestManager.countRequestsByStatus("Completed") : 0;

            String report = "FOODBRIDGE ADMIN SUMMARY REPORT\n"
                    + "========================================================\n"
                    + "Generated by:         " + adminName + "\n"
                    + "Total Users:          " + userCount + "\n"
                    + "Total Donations:      " + donations.length + "\n"
                    + "Unallocated Quantity: " + totalRemainingQty + "\n"
                    + "Total Requests:       " + totalRequests + "\n"
                    + "Pending Requests:     " + pendingRequests + "\n"
                    + "Approved Requests:    " + approvedRequests + "\n"
                    + "Rejected Requests:    " + rejectedRequests + "\n"
                    + "Handed Over Requests: " + handedOverRequests + "\n"
                    + "Completed Requests:   " + completedRequests + "\n"
                    + "========================================================\n";

            try {
                AdminManager.saveAdminReport(report);
                outputArea.setText(report + "\nSaved to text file successfully.");

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Failed to save report: " + ex.getMessage(),
                        "Report Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }

        } else if (choice == 1) {
            try {
                String loaded = AdminManager.loadAdminReport();
                outputArea.setText(loaded);

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Failed to load report: " + ex.getMessage(),
                        "Report Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    // 7. Logout
    private void logout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Logout",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {
            new LoginFrame(
                    userManager,
                    new AdminManager(),
                    donationManager,
                    requestManager,
                    matcher
            );

            dispose();
        }
    }
}
