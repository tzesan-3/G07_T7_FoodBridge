package gui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import model.DonationRequest;
import model.FoodDonation;
import service.RequestManager;
import service.DonationManager;
import exception.InvalidRequestException;

public class RecipientFrame extends JFrame {
    private final JPanel contentPanel = new JPanel(new BorderLayout(10, 10));
    private final RequestManager requestManager;
    private final DonationManager donationManager;
    private final String recipientId;
    private final Runnable onLogout;

    // Standalone testing constructor
    public RecipientFrame(String id, RequestManager rm, DonationManager dm) {
        this(id, rm, dm, null);
    }

    // Integrated constructor: use the shared managers from Main.
    public RecipientFrame(String id, RequestManager rm, DonationManager dm,
                          Runnable onLogout) {
        recipientId = id;
        requestManager = rm;
        donationManager = dm;
        this.onLogout = onLogout;
        setTitle("FoodBridge - Recipient Dashboard");
        setSize(980, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                logout();
            }
        });
        // Main window layout
        setLayout(new BorderLayout());

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(39, 90, 65));
        header.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        JLabel title = new JLabel("FoodBridge Recipient Dashboard");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        JLabel role = new JLabel("Welcome, " + recipientId);
        role.setFont(new Font("Arial", Font.PLAIN, 14));
        role.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);
        header.add(role, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Navigation sidebar
        JPanel menu = new JPanel(new GridLayout(4, 1, 10, 10));
        menu.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
        JButton home = new JButton("Home");
        JButton available = new JButton("Available Food");
        JButton history = new JButton("My Requests");
        JButton logout = new JButton("Logout");
        menu.add(home);
        menu.add(available);
        menu.add(history);
        menu.add(logout);
        home.addActionListener(e -> showHomeDashboard());
        available.addActionListener(e -> showAvailableFood());
        history.addActionListener(e -> showMyRequests());
        logout.addActionListener(e -> logout());
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(210, 0));
        sidebar.add(menu, BorderLayout.NORTH);
        add(sidebar, BorderLayout.WEST);

        // Main content area
        contentPanel.setBackground(Color.WHITE);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        add(contentPanel, BorderLayout.CENTER);
        showHomeDashboard();
    }

    // ---------- GUI helper methods ----------
    private JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 24));
        return label;
    }

    private void refreshContent() {
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    // ---------- Home dashboard ----------
    private int[] calculateRequestStatistics() {
        DonationRequest[] requests = requestManager.getRecipientRequests(recipientId);
        int[] stats = {requests.length, 0, 0, 0, 0};
        for (int i = 0; i < requests.length; i++) {
            String status = requests[i].getStatus();
            if ("Pending".equals(status)) {
                stats[1]++;
            } else if ("Approved".equals(status)) {
                stats[2]++;
            } else if ("Rejected".equals(status)) {
                stats[3]++;
            }else if ("Completed".equals(status)) {
                stats[4]++;
            }
        }
        return stats;
    }

    private JPanel createStatisticCard(String title, int number, Color color) {
        JPanel card = new JPanel(new GridLayout(2, 1));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createLineBorder(color, 2));
        JLabel name = new JLabel(title, JLabel.CENTER);
        name.setFont(new Font("Arial", Font.BOLD, 18));
        JLabel value = new JLabel(String.valueOf(number), JLabel.CENTER);
        value.setFont(new Font("Arial", Font.BOLD, 36));
        value.setForeground(color);
        card.add(name);
        card.add(value);
        return card;
    }

    private void showHomeDashboard() {
        contentPanel.removeAll();
        int[] stats = calculateRequestStatistics();
        JPanel welcome = new JPanel(new GridLayout(2, 1));
        welcome.setBackground(Color.WHITE);
        welcome.add(heading("My Request Overview"));
        welcome.add(new JLabel("Find available food and manage your requests."));
        JPanel cards = new JPanel(new GridLayout(3, 2, 15, 15));
        cards.setBackground(Color.WHITE);
        cards.add(createStatisticCard("Total Requests", stats[0], Color.BLUE));
        cards.add(createStatisticCard("Pending", stats[1], Color.ORANGE));
        cards.add(createStatisticCard("Approved", stats[2], new Color(36, 130, 64)));
        cards.add(createStatisticCard("Rejected", stats[3], Color.RED));
        cards.add(createStatisticCard("Completed", stats[4], new Color(0, 128, 128))); 
        contentPanel.add(welcome, BorderLayout.NORTH);
        contentPanel.add(cards, BorderLayout.CENTER);
        refreshContent();
    }

    // ---------- Available Food screen ----------
    private void showAvailableFood() {
        contentPanel.removeAll();
        FoodDonation[] foods = donationManager.getAvailableDonations();
        String[] columns = {"Donation ID", "Food Name", "Category", "Remaining Qty", "Expiry Date", "Location"};
        Object[][] data = new Object[foods.length][columns.length];
        for (int i = 0; i < foods.length; i++) {
            data[i][0] = foods[i].getDonationID();
            data[i][1] = foods[i].getFoodName();
            data[i][2] = foods[i].getCategory();
            data[i][3] = foods[i].getRemainingQuantity();
            data[i][4] = foods[i].getExpiryDate();
            data[i][5] = foods[i].getLocation();
        }
        JTable table = createReadOnlyTable(data, columns);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> showAvailableFood());

        // Request form below the food table
        JPanel form = new JPanel(new BorderLayout(10, 10));
        form.setBorder(BorderFactory.createTitledBorder("Submit Food Request"));
        JLabel name = new JLabel(foods.length == 0
                ? "No food donations are currently available."
                : "Select a food donation from the table above.");
        JLabel available = new JLabel();
        JPanel details = new JPanel(new GridLayout(2, 1, 5, 5));
        details.add(name);
        details.add(available);

        JTextField quantity = new JTextField();
        JButton submit = new JButton("Submit Request");
        quantity.setEnabled(false);
        submit.setEnabled(false);
        JPanel inputPanel = new JPanel(new BorderLayout(5, 5));
        inputPanel.add(new JLabel("Requested Quantity:"), BorderLayout.NORTH);
        inputPanel.add(quantity, BorderLayout.CENTER);
        inputPanel.add(submit, BorderLayout.SOUTH);

        // Update the food information when a table row is selected
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            quantity.setText("");
            if (row >= 0) {
                FoodDonation food = foods[table.convertRowIndexToModel(row)];
                name.setText("Selected Food: " + food.getDonationID()
                        + " - " + food.getFoodName());
                available.setText("Available Quantity: " + food.getRemainingQuantity());
                quantity.setEnabled(true);
                submit.setEnabled(true);
            } else {
                name.setText("Select a food donation from the table above.");
                available.setText("");
                quantity.setEnabled(false);
                submit.setEnabled(false);
            }
            refreshContent();
        });
        submit.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int index = table.convertRowIndexToModel(row);
                submitFoodRequest(foods[index].getDonationID(), quantity);
            }
        });
        form.add(details, BorderLayout.CENTER);
        form.add(inputPanel, BorderLayout.SOUTH);

        JPanel bottom = new JPanel(new BorderLayout(10, 10));
        JPanel refreshPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        refreshPanel.add(refresh);
        bottom.add(refreshPanel, BorderLayout.NORTH);
        bottom.add(form, BorderLayout.CENTER);
        contentPanel.add(heading("Available Food"), BorderLayout.NORTH);
        if (foods.length == 0) {
            JLabel noFood = new JLabel(
                    "No food available at the moment. Please check again later.",JLabel.CENTER);
            noFood.setFont(new Font("Arial", Font.BOLD, 18));
            noFood.setForeground(Color.GRAY);
            contentPanel.add(noFood, BorderLayout.CENTER);
        } else {
            contentPanel.add(new JScrollPane(table), BorderLayout.CENTER);
        }
        contentPanel.add(bottom, BorderLayout.SOUTH);
        refreshContent();
    }

    // Submit the selected donation using the existing backend
    private void submitFoodRequest(String donationId, JTextField quantity) {
        try {
            int qty = Integer.parseInt(quantity.getText().trim());
            requestManager.submitRequest(recipientId, donationId, qty);
            JOptionPane.showMessageDialog(this, "Request submitted successfully!");
            showMyRequests();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter a valid whole number.",
                    "Invalid Quantity", JOptionPane.ERROR_MESSAGE);
        } catch (InvalidRequestException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Request Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------- My Requests screen ----------
    private void showMyRequests() {
        contentPanel.removeAll();
        DonationRequest[] requests =
            requestManager.getRecipientRequests(recipientId);
        
        String[] columns = {
        "Request ID", "Donation ID", "Quantity", "Status"
    };
        
        Object[][] data = new Object[requests.length][columns.length];

        for (int i = 0; i < requests.length; i++) {
            data[i][0] = requests[i].getRequestId();
            data[i][1] = requests[i].getDonationId();
            data[i][2] = requests[i].getQuantity();
            data[i][3] = requests[i].getStatus();
        }

        JTable table = createReadOnlyTable(data, columns);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton refresh = new JButton("Refresh");
        JButton cancel = new JButton("Cancel Request");
        JButton complete = new JButton("Confirm Received");

        cancel.setEnabled(false);
        complete.setEnabled(false);

        refresh.addActionListener(e -> showMyRequests());

        // Enable buttons based on the selected request status
        table.getSelectionModel().addListSelectionListener(e -> {

            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();

            if (row >= 0) {
                int index = table.convertRowIndexToModel(row);

                String status = requests[index].getStatus();

                cancel.setEnabled("Pending".equals(status));
                complete.setEnabled("Approved".equals(status));

            } else {
                cancel.setEnabled(false);
                complete.setEnabled(false);
            }
        });
    
        // Cancel the selected request
        cancel.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
            return;
            }
            int index = table.convertRowIndexToModel(row);
            String requestId = requests[index].getRequestId();

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to cancel request " 
                            + requestId + "?",
                    "Cancel Request",
                    JOptionPane.YES_NO_OPTION
            );

            if (choice == JOptionPane.YES_OPTION) {
                try {
                    requestManager.cancelRequest(requestId, recipientId);

                    JOptionPane.showMessageDialog(
                            this,
                            "Request cancelled successfully!"
                    );

                    showMyRequests();

                } catch (InvalidRequestException ex) {
                    JOptionPane.showMessageDialog(
                            this,
                            ex.getMessage(),
                            "Cancellation Error",
                            JOptionPane.ERROR_MESSAGE
                    );

                    showMyRequests();
                }
            }
        });
        
        // Complete the selected approved request
        complete.addActionListener(e -> {
            int row = table.getSelectedRow();

            if (row < 0) {
                return;
            }

            int index = table.convertRowIndexToModel(row);
            String requestId = requests[index].getRequestId();

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Have you received the food for request "
                            + requestId + "?",
                    "Confirm Food Received",
                    JOptionPane.YES_NO_OPTION
            );

            if (choice == JOptionPane.YES_OPTION) {
                try {
                    requestManager.completeRequest(requestId, recipientId);

                    JOptionPane.showMessageDialog(
                            this,
                            "Request completed successfully!"
                    );

                    showMyRequests();

                } catch (InvalidRequestException ex) {
                    JOptionPane.showMessageDialog(
                            this,
                            ex.getMessage(),
                            "Completion Error",
                            JOptionPane.ERROR_MESSAGE
                    );

                    showMyRequests();
                }
            }
        });

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        bottom.add(refresh);
        bottom.add(cancel);
        bottom.add(complete);
        
        contentPanel.add(heading("My Requests"), BorderLayout.NORTH);
        contentPanel.add(new JScrollPane(table), BorderLayout.CENTER);
        contentPanel.add(bottom, BorderLayout.SOUTH);

        refreshContent();
    }

    // ---------- Read-only table helper ----------
    private JTable createReadOnlyTable(Object[][] data, String[] columns) {
        DefaultTableModel model = new DefaultTableModel(data, columns) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setRowHeight(30);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    // ---------- Logout ----------
    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Logout", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            dispose();
            if (onLogout != null) {
                onLogout.run();
            }
        }
    }
}
