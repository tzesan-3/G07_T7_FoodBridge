package gui;

import javax.swing.*;
import java.awt.*;

import model.Donor;
import model.FoodDonation;
import service.DonationManager;
import exception.InvalidDonationException;

public class DonorFrame extends JFrame {

    private Donor donor;
    private DonationManager donationManager;

    // Add Donation form components
    private JTextField foodNameField;
    private JComboBox<String> categoryBox;
    private JTextField quantityField;
    private JTextField expiryField;
    private JTextField locationField;

    // My Donations list
    private DefaultListModel<String> listModel;
    private JList<String> donationList;

    public DonorFrame(Donor donor, DonationManager donationManager) {

        this.donor = donor;
        this.donationManager = donationManager;

        setTitle("FoodBridge - Donor: " + donor.getname());
        setSize(600, 450);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("My Donations", buildMyDonationsPanel());
        tabs.addTab("Add Donation", buildAddDonationPanel());

        add(tabs);

        refreshList();

        setVisible(true);
    }

    // ---------- My Donations screen ----------
    private JPanel buildMyDonationsPanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        listModel = new DefaultListModel<>();
        donationList = new JList<>(listModel);
        donationList.setFont(new Font("Monospaced", Font.PLAIN, 13));

        JScrollPane scroll = new JScrollPane(donationList);

        JButton refreshButton = new JButton("Refresh");
        JButton editButton = new JButton("Edit Selected");
        JButton removeButton = new JButton("Remove Selected");

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(refreshButton);
        buttonPanel.add(editButton);
        buttonPanel.add(removeButton);

        refreshButton.addActionListener(e -> refreshList());
        removeButton.addActionListener(e -> removeSelected());
        editButton.addActionListener(e -> editSelected());

        panel.add(new JLabel("Your donation listings:"), BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    // Reload this donor's donations into the list
    private void refreshList() {

        listModel.clear();

        FoodDonation[] mine =
                donationManager.getDonationsByDonor(donor.getUserID());

        for (int i = 0; i < mine.length; i++) {
            listModel.addElement(mine[i].toString());
        }

        if (mine.length == 0) {
            listModel.addElement("No donations yet. Add one from the Add Donation tab!");
        }
    }

    // ---------- Remove ----------
    private void removeSelected() {

        int index = donationList.getSelectedIndex();

        if (index < 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select a donation first.");
            return;
        }

        FoodDonation[] mine =
                donationManager.getDonationsByDonor(donor.getUserID());

        if (mine.length == 0) return;

        FoodDonation selected = mine[index];

        int confirm = JOptionPane.showConfirmDialog(this,
                "Remove donation " + selected.getDonationID() + " ("
                + selected.getFoodName() + ")?",
                "Confirm Removal",
                JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            donationManager.removeDonation(selected.getDonationID());
            refreshList();
        }
    }

    // ---------- Edit ----------
    private void editSelected() {

        int index = donationList.getSelectedIndex();

        if (index < 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select a donation first.");
            return;
        }

        FoodDonation[] mine =
                donationManager.getDonationsByDonor(donor.getUserID());

        if (mine.length == 0) return;

        FoodDonation selected = mine[index];

        String newFoodName = JOptionPane.showInputDialog(this,
                "Food name:", selected.getFoodName());
        if (newFoodName == null) return;
        newFoodName = newFoodName.trim();
        if (newFoodName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Food name cannot be empty.",
                    "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (newFoodName.contains(",")) {
            JOptionPane.showMessageDialog(this,
                    "Please list one food per donation.",
                    "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String newExpiry = JOptionPane.showInputDialog(this,
                "Expiry date (yyyy-MM-dd):", selected.getExpiryDate());
        if (newExpiry == null) return;
        newExpiry = newExpiry.trim();
        if (!newExpiry.matches("\\d{4}-\\d{2}-\\d{2}")) {
            JOptionPane.showMessageDialog(this,
                    "Expiry date must be yyyy-MM-dd, e.g. 2026-12-10.",
                    "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String newLocation = JOptionPane.showInputDialog(this,
                "Collection location:", selected.getLocation());
        if (newLocation == null) return;
        newLocation = newLocation.trim();
        if (newLocation.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Location cannot be empty.",
                    "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        selected.setFoodName(newFoodName);
        selected.setExpiryDate(newExpiry);
        selected.setLocation(newLocation);

        donationManager.saveDonations();
        refreshList();

        JOptionPane.showMessageDialog(this,
                "Donation " + selected.getDonationID() + " updated!");
    }

    // ---------- Add Donation screen ----------
    private JPanel buildAddDonationPanel() {

        JPanel panel = new JPanel(new GridLayout(7, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        foodNameField = new JTextField();
        categoryBox = new JComboBox<>(new String[] {
                "Bakery", "Cooked Food", "Fruits", "Vegetables",
                "Grains", "Canned Food", "Drinks", "Other"
        });
        quantityField = new JTextField();
        expiryField = new JTextField();
        locationField = new JTextField();

        JButton addButton = new JButton("Add Donation");

        panel.add(new JLabel("Food Name:"));
        panel.add(foodNameField);
        panel.add(new JLabel("Category:"));
        panel.add(categoryBox);
        panel.add(new JLabel("Quantity:"));
        panel.add(quantityField);
        panel.add(new JLabel("Expiry Date (yyyy-MM-dd):"));
        panel.add(expiryField);
        panel.add(new JLabel("Collection Location:"));
        panel.add(locationField);
        panel.add(new JLabel(""));
        panel.add(addButton);

        addButton.addActionListener(e -> addDonation());

        return panel;
    }

    // ---------- Add ----------
    private void addDonation() {

        String foodName = foodNameField.getText().trim();
        String category = (String) categoryBox.getSelectedItem();
        String location = locationField.getText().trim();
        String expiry = expiryField.getText().trim();

        int quantity;

        try {
            quantity = Integer.parseInt(quantityField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Quantity must be a whole number, e.g. 30.",
                    "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            FoodDonation newDonation = donationManager.addDonation(
                    donor.getUserID(), foodName, category,
                    quantity, expiry, location);

            JOptionPane.showMessageDialog(this,
                    "Donation added! Your ID is "
                    + newDonation.getDonationID());

            foodNameField.setText("");
            quantityField.setText("");
            expiryField.setText("");
            locationField.setText("");

            refreshList();

        } catch (InvalidDonationException e) {
            JOptionPane.showMessageDialog(this,
                    e.getMessage(),
                    "Invalid Donation",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}