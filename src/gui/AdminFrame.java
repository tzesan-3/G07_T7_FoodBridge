package gui;

import javax.swing.*;
import java.awt.*;
import java.lang.reflect.Array;
import java.lang.reflect.Method;

import exception.MatchingException;
import model.Admin;
import model.FoodDonation;
import model.DonationRequest;

import service.UserManager;
import service.DonationManager;
import service.RequestManager;
import service.DonationMatcher;
import service.ReportFileStorage;

public class AdminFrame extends JFrame {

    private final Admin admin;
    private final UserManager userManager;
    private final DonationManager donationManager;
    private final RequestManager requestManager;
    private final DonationMatcher matcher;
    private final ReportFileStorage reportStorage;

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
        this.reportStorage = new ReportFileStorage();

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

        JLabel welcome = new JLabel("Welcome, " + getAdminDisplayName());
        welcome.setForeground(Color.WHITE);
        welcome.setFont(new Font("Arial", Font.PLAIN, 14));

        header.add(title, BorderLayout.WEST);
        header.add(welcome, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Sidebar
        JPanel sidebar = new JPanel(new GridLayout(7, 1, 6, 6));
        sidebar.setPreferredSize(new Dimension(210, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));

        JButton dashboardButton = new JButton("Dashboard & Stats");
        JButton usersButton = new JButton("Manage Users");
        JButton donationsButton = new JButton("Manage Donations");
        JButton requestsButton = new JButton("Manage Requests");
        JButton matchingButton = new JButton("AI Recommendations");
        JButton reportButton = new JButton("Save & Load Report");
        JButton logoutButton = new JButton("Logout");

        sidebar.add(dashboardButton);
        sidebar.add(usersButton);
        sidebar.add(donationsButton);
        sidebar.add(requestsButton);
        sidebar.add(matchingButton);
        sidebar.add(reportButton);
        sidebar.add(logoutButton);
        add(sidebar, BorderLayout.WEST);

        // Main output area
        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        outputArea.setMargin(new Insets(15, 15, 15, 15));

        JScrollPane scrollPane = new JScrollPane(outputArea);
        add(scrollPane, BorderLayout.CENTER);

        // Listeners
        dashboardButton.addActionListener(e -> showDashboard());
        usersButton.addActionListener(e -> manageUsers());
        donationsButton.addActionListener(e -> manageDonations());
        requestsButton.addActionListener(e -> manageRequests());
        matchingButton.addActionListener(e -> showRecommendations());
        reportButton.addActionListener(e -> handleReportActions());
        logoutButton.addActionListener(e -> logout());

        showDashboard();
    }

    private String getAdminDisplayName() {
        if (admin == null) {
            return "Admin";
        }
        Object name = invokeFirstAvailable(admin, "getName", "getname", "getUsername", "getEmail");
        return (name != null && !name.toString().trim().isEmpty()) ? name.toString() : "Admin";
    }

    // 1. Dashboard & Basic Statistics
    private void showDashboard() {
        outputArea.setText("");

        FoodDonation[] donations = getSafeDonations();
        int totalDonations = donations.length;
        int availableCount = 0;
        int reservedCount = 0;
        int otherDonationCount = 0;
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
            } else {
                otherDonationCount++;
            }
        }

        int totalRequests = (requestManager != null) ? requestManager.getRequestCount() : 0;
        int pendingRequests = countRequestsSafe("Pending");
        int approvedRequests = countRequestsSafe("Approved");
        int completedRequests = countRequestsSafe("Completed");
        int rejectedRequests = countRequestsSafe("Rejected");

        Object[] users = getUsersArray();

        outputArea.append("========================================================\n");
        outputArea.append("                 FOODBRIDGE ADMIN DASHBOARD\n");
        outputArea.append("========================================================\n\n");
        outputArea.append("Logged in as: " + getAdminDisplayName() + "\n\n");

        outputArea.append("SYSTEM OVERVIEW & STATISTICS\n");
        outputArea.append("--------------------------------------------------------\n");
        outputArea.append("Registered Users:         " + users.length + "\n");
        outputArea.append("Total Donations:          " + totalDonations + "\n");
        outputArea.append("  - Available:            " + availableCount + "\n");
        outputArea.append("  - Reserved:             " + reservedCount + "\n");
        outputArea.append("  - Other/Closed:         " + otherDonationCount + "\n");
        outputArea.append("Total Remaining Quantity: " + totalRemainingQty + "\n\n");

        outputArea.append("REQUEST STATISTICS\n");
        outputArea.append("--------------------------------------------------------\n");
        outputArea.append("Total Requests:           " + totalRequests + "\n");
        outputArea.append("  - Pending:              " + pendingRequests + "\n");
        outputArea.append("  - Approved:             " + approvedRequests + "\n");
        outputArea.append("  - Completed:            " + completedRequests + "\n");
        outputArea.append("  - Rejected:             " + rejectedRequests + "\n\n");

        outputArea.append("Use the sidebar to manage users, donations, requests,\n");
        outputArea.append("run AI matching recommendations, or save/load reports.\n");
    }

    private int countRequestsSafe(String status) {
        if (requestManager == null) {
            return 0;
        }
        try {
            return requestManager.countRequestsByStatus(status);
        } catch (Exception ex) {
            return 0;
        }
    }

    // 2. Manage Users
    private void manageUsers() {
        Object[] users = getUsersArray();
        outputArea.setText("");
        outputArea.append("========================================================\n");
        outputArea.append("                     MANAGE USERS\n");
        outputArea.append("========================================================\n\n");

        if (users.length == 0) {
            outputArea.append("No users retrieved from UserManager.\n");
            outputArea.append("Ensure UserManager exposes a user array/getter such as getAllUsers().\n");
            return;
        }

        for (int i = 0; i < users.length; i++) {
            outputArea.append((i + 1) + ". " + formatUser(users[i]) + "\n");
            outputArea.append("--------------------------------------------------------\n");
        }

        String[] options = {"View Only", "Update User Status"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Select a user management action:",
                "Manage Users",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 1) {
            String targetId = JOptionPane.showInputDialog(this, "Enter User ID or Email to update status:");
            if (targetId == null || targetId.trim().isEmpty()) {
                return;
            }
            String newStatus = JOptionPane.showInputDialog(this, "Enter new status (e.g., ACTIVE, SUSPENDED):");
            if (newStatus == null || newStatus.trim().isEmpty()) {
                return;
            }

            if (updateUserStatus(targetId.trim(), newStatus.trim())) {
                JOptionPane.showMessageDialog(this, "User status updated.");
                manageUsers();
            } else {
                JOptionPane.showMessageDialog(this, "Could not update user status.");
            }
        }
    }

    private Object[] getUsersArray() {
        if (userManager == null) {
            return new Object[0];
        }
        Object raw = invokeFirstAvailable(userManager, "getAllUsers", "getUsers", "getUserList", "getRegisteredUsers");
        if (raw == null) {
            return new Object[0];
        }
        if (raw.getClass().isArray()) {
            int len = Array.getLength(raw);
            Object[] arr = new Object[len];
            int count = 0;
            for (int i = 0; i < len; i++) {
                Object item = Array.get(raw, i);
                if (item != null) {
                    arr[count] = item;
                    count++;
                }
            }
            Object[] trimmed = new Object[count];
            for (int i = 0; i < count; i++) {
                trimmed[i] = arr[i];
            }
            return trimmed;
        }
        return new Object[0];
    }

    private String formatUser(Object u) {
        if (u == null) {
            return "null";
        }
        Object id = invokeFirstAvailable(u, "getUserId", "getId", "getID");
        Object name = invokeFirstAvailable(u, "getName", "getname", "getFullName", "getUsername");
        Object email = invokeFirstAvailable(u, "getEmail");
        Object role = invokeFirstAvailable(u, "getRole", "getUserType");
        Object status = invokeFirstAvailable(u, "getStatus", "isActive");

        if (id != null || name != null || email != null) {
            return "ID: " + (id != null ? id : "N/A")
                    + " | Name: " + (name != null ? name : "N/A")
                    + " | Email: " + (email != null ? email : "N/A")
                    + " | Role: " + (role != null ? role : "N/A")
                    + " | Status: " + (status != null ? status : "N/A");
        }
        return u.toString();
    }

    private boolean updateUserStatus(String identifier, String newStatus) {
        if (userManager == null) {
            return false;
        }
        try {
            Method m = userManager.getClass().getMethod("updateUserStatus", String.class, String.class);
            m.invoke(userManager, identifier, newStatus);
            return true;
        } catch (Exception ignored) {
        }

        Object[] users = getUsersArray();
        for (int i = 0; i < users.length; i++) {
            Object u = users[i];
            if (u == null) continue;
            Object id = invokeFirstAvailable(u, "getUserId", "getId", "getID");
            Object email = invokeFirstAvailable(u, "getEmail");
            boolean matches = (id != null && id.toString().equalsIgnoreCase(identifier))
                    || (email != null && email.toString().equalsIgnoreCase(identifier));
            if (matches) {
                try {
                    Method setter = u.getClass().getMethod("setStatus", String.class);
                    setter.invoke(u, newStatus);
                    return true;
                } catch (Exception ignored) {
                }
            }
        }
        return false;
    }

    // 3. Manage Donations
    private void manageDonations() {
        String[] options = {"List All Donations", "Search by Donation ID", "Update Donation Status"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Choose a donation action:",
                "Manage Donations",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 0) {
            listAllDonations();
        } else if (choice == 1) {
            searchDonationById();
        } else if (choice == 2) {
            updateDonationStatus();
        }
    }

    private void listAllDonations() {
        FoodDonation[] donations = getSafeDonations();
        outputArea.setText("");
        outputArea.append("========================================================\n");
        outputArea.append("                    ALL DONATIONS (" + donations.length + ")\n");
        outputArea.append("========================================================\n\n");

        if (donations.length == 0) {
            outputArea.append("No donations found.\n");
            return;
        }

        for (int i = 0; i < donations.length; i++) {
            FoodDonation d = donations[i];
            if (d == null) continue;
            outputArea.append("#" + (i + 1) + "\n");
            outputArea.append(d.toString() + "\n");
            outputArea.append("--------------------------------------------------------\n");
        }
    }

    private void searchDonationById() {
        String donationID = JOptionPane.showInputDialog(this, "Enter Donation ID:");
        if (donationID == null || donationID.trim().isEmpty()) {
            return;
        }

        FoodDonation donation = donationManager != null
                ? donationManager.findDonationByID(donationID.trim())
                : null;

        outputArea.setText("");
        outputArea.append("========== DONATION DETAILS ==========\n\n");
        if (donation == null) {
            outputArea.append("Donation not found.\n");
        } else {
            outputArea.append(donation.toString() + "\n");
        }
    }

    private void updateDonationStatus() {
        String donationID = JOptionPane.showInputDialog(this, "Enter Donation ID to update:");
        if (donationID == null || donationID.trim().isEmpty()) {
            return;
        }

        String trimmedId = donationID.trim();
        FoodDonation donation = donationManager != null
                ? donationManager.findDonationByID(trimmedId)
                : null;

        if (donation == null) {
            JOptionPane.showMessageDialog(this, "Donation not found.");
            return;
        }

        String[] statuses = {"AVAILABLE", "RESERVED", "EXPIRED", "COMPLETED"};
        String selectedStatus = (String) JOptionPane.showInputDialog(
                this,
                "Current Status: " + donation.getStatus() + "\nSelect new status:",
                "Update Donation Status",
                JOptionPane.PLAIN_MESSAGE,
                null,
                statuses,
                statuses[0]
        );

        if (selectedStatus == null) {
            return;
        }

        try {
            Method m = donationManager.getClass().getMethod("updateDonationStatus", String.class, String.class);
            m.invoke(donationManager, trimmedId, selectedStatus);
        } catch (Exception e) {
            try {
                Method setter = donation.getClass().getMethod("setStatus", String.class);
                setter.invoke(donation, selectedStatus);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Unable to update donation status automatically.");
                return;
            }
        }

        FoodDonation updated = donationManager.findDonationByID(trimmedId);
        outputArea.setText("");
        outputArea.append("========== UPDATED DONATION ==========\n\n");
        outputArea.append((updated != null ? updated : donation).toString() + "\n");
    }

    // 4. Manage Requests & Approval/Rejection/Status
    private void manageRequests() {
        String[] options = {"List All Requests", "Approve / Reject by ID", "Set Custom Status by ID"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Choose a request management action:",
                "Manage Requests",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[1]
        );

        if (choice == 0) {
            listAllRequests();
        } else if (choice == 1) {
            approveOrRejectRequest();
        } else if (choice == 2) {
            setCustomRequestStatus();
        }
    }

    private void listAllRequests() {
        DonationRequest[] requests = getRequestsArray();
        outputArea.setText("");
        outputArea.append("========================================================\n");
        outputArea.append("                    ALL REQUESTS (" + requests.length + ")\n");
        outputArea.append("========================================================\n\n");

        if (requests.length == 0) {
            outputArea.append("No requests available to display.\n");
            return;
        }

        for (int i = 0; i < requests.length; i++) {
            outputArea.append((i + 1) + ". ");
            renderRequestDetails(requests[i]);
            outputArea.append("--------------------------------------------------------\n");
        }
    }

    private void approveOrRejectRequest() {
        String requestID = JOptionPane.showInputDialog(this, "Enter Request ID:");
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

        if (!"Pending".equalsIgnoreCase(request.getStatus())) {
            outputArea.append("\nThis request has already been processed (Status: " + request.getStatus() + ").\n");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Approve this request?\nChoose Yes to approve, No to reject.",
                "Manage Request",
                JOptionPane.YES_NO_CANCEL_OPTION
        );

        try {
            if (choice == JOptionPane.YES_OPTION) {
                requestManager.approveRequest(trimmedId);
                DonationRequest updated = requestManager.getRequest(trimmedId);
                outputArea.setText("");
                renderRequestDetails(updated != null ? updated : request);
                outputArea.append("\nRequest approved.\n");
            } else if (choice == JOptionPane.NO_OPTION) {
                requestManager.rejectRequest(trimmedId);
                DonationRequest updated = requestManager.getRequest(trimmedId);
                outputArea.setText("");
                renderRequestDetails(updated != null ? updated : request);
                outputArea.append("\nRequest rejected.\n");
            } else {
                outputArea.append("\nNo changes made.\n");
            }
        } catch (Exception ex) {
            outputArea.append("\nError: " + ex.getMessage() + "\n");
        }
    }

    private void setCustomRequestStatus() {
        String requestID = JOptionPane.showInputDialog(this, "Enter Request ID:");
        if (requestID == null || requestID.trim().isEmpty()) {
            return;
        }

        String trimmedId = requestID.trim();
        DonationRequest request = requestManager.getRequest(trimmedId);
        if (request == null) {
            JOptionPane.showMessageDialog(this, "Request not found.");
            return;
        }

        String[] statuses = {"Pending", "Approved", "Completed", "Rejected"};
        String selected = (String) JOptionPane.showInputDialog(
                this,
                "Current Status: " + request.getStatus() + "\nSelect new status:",
                "Update Request Status",
                JOptionPane.PLAIN_MESSAGE,
                null,
                statuses,
                request.getStatus()
        );

        if (selected == null) {
            return;
        }

        try {
            if ("Approved".equalsIgnoreCase(selected)) {
                requestManager.approveRequest(trimmedId);
            } else if ("Rejected".equalsIgnoreCase(selected)) {
                requestManager.rejectRequest(trimmedId);
            } else {
                try {
                    Method m = requestManager.getClass().getMethod("updateRequestStatus", String.class, String.class);
                    m.invoke(requestManager, trimmedId, selected);
                } catch (Exception ignored) {
                    Method setter = request.getClass().getMethod("setStatus", String.class);
                    setter.invoke(request, selected);
                }
            }

            DonationRequest updated = requestManager.getRequest(trimmedId);
            outputArea.setText("");
            renderRequestDetails(updated != null ? updated : request);
            outputArea.append("\nStatus updated to: " + selected + "\n");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error updating status: " + ex.getMessage());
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
            int quantity = Integer.parseInt(quantityField.getText().trim());
            String location = locationField.getText().trim();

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

            if (matches.length == 0) {
                outputArea.append("No suitable donation matches found.\n");
            } else {
                for (int i = 0; i < matches.length; i++) {
                    outputArea.append("Recommendation #" + (i + 1) + "\n");
                    outputArea.append(matches[i].toString() + "\n\n");
                }
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantity must be a valid number.");
        } catch (MatchingException ex) {
            JOptionPane.showMessageDialog(this, "Matching error: " + ex.getMessage());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    // 6. Summary Report with Text File I/O
    private void handleReportActions() {
        String[] options = {"Generate & Save Report to File", "Reload Saved Report from File"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Choose a report file action:",
                "Admin Summary Report",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 0) {
            FoodDonation[] donations = getSafeDonations();
            int totalRemainingQty = 0;
            for (int i = 0; i < donations.length; i++) {
                if (donations[i] != null) {
                    totalRemainingQty += donations[i].getRemainingQuantity();
                }
            }

            String report = "FOODBRIDGE ADMIN SUMMARY REPORT\n"
                    + "========================================================\n"
                    + "Generated by:      " + getAdminDisplayName() + "\n"
                    + "Total Users:         " + getUsersArray().length + "\n"
                    + "Total Donations:     " + donations.length + "\n"
                    + "Remaining Quantity:  " + totalRemainingQty + "\n"
                    + "Total Requests:      " + (requestManager != null ? requestManager.getRequestCount() : 0) + "\n"
                    + "Pending Requests:    " + countRequestsSafe("Pending") + "\n"
                    + "Approved Requests:   " + countRequestsSafe("Approved") + "\n"
                    + "Completed Requests:  " + countRequestsSafe("Completed") + "\n"
                    + "Rejected Requests:   " + countRequestsSafe("Rejected") + "\n"
                    + "========================================================\n";

            try {
                reportStorage.saveReport(report);
                outputArea.setText(report + "\nSaved to text file successfully.");
            } catch (MatchingException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        } else if (choice == 1) {
            try {
                String loaded = reportStorage.loadReport();
                outputArea.setText(loaded);
            } catch (MatchingException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    // Helpers using plain arrays only
    private FoodDonation[] getSafeDonations() {
        if (donationManager == null) {
            return new FoodDonation[0];
        }
        FoodDonation[] donations = donationManager.getAllDonations();
        return donations != null ? donations : new FoodDonation[0];
    }

    private DonationRequest[] getRequestsArray() {
        if (requestManager == null) {
            return new DonationRequest[0];
        }
        Object raw = invokeFirstAvailable(requestManager, "getAllRequests", "getRequests", "getRequestList");
        if (raw == null || !raw.getClass().isArray()) {
            return new DonationRequest[0];
        }
        int len = Array.getLength(raw);
        DonationRequest[] temp = new DonationRequest[len];
        int count = 0;
        for (int i = 0; i < len; i++) {
            Object item = Array.get(raw, i);
            if (item instanceof DonationRequest) {
                temp[count] = (DonationRequest) item;
                count++;
            }
        }
        DonationRequest[] result = new DonationRequest[count];
        for (int i = 0; i < count; i++) {
            result[i] = temp[i];
        }
        return result;
    }

    private Object invokeFirstAvailable(Object target, String... methodNames) {
        if (target == null) {
            return null;
        }
        for (int i = 0; i < methodNames.length; i++) {
            try {
                Method m = target.getClass().getMethod(methodNames[i]);
                return m.invoke(target);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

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