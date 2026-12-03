package gui;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class LoginFrame extends javax.swing.JFrame {

    private final UserManager userManager;
    private final DonationManager donationManager;
    private final RequestManager requestManager;
    private final DonationMatcher matcher;

    public LoginFrame(
            UserManager userManager,
            DonationManager donationManager,
            RequestManager requestManager,
            DonationMatcher matcher
    ) {
        this.userManager = userManager;
        this.donationManager = donationManager;
        this.requestManager = requestManager;
        this.matcher = matcher;
        initComponents();
        setLocationRelativeTo(null);
    }

    private void handleLoginAction() {
        String emailOrId = txtEmail.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (emailOrId.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both email/ID and password.");
            return;
        }

        // Replace this lookup with your actual UserManager authentication method
        User authenticatedUser = userManager.authenticate(emailOrId, password);

        if (authenticatedUser == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Invalid credentials.",
                    "Login Failed",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        if (!(authenticatedUser instanceof Admin)) {
            JOptionPane.showMessageDialog(
                    this,
                    "This account does not have admin access.",
                    "Access Denied",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        Admin admin = (Admin) authenticatedUser;

        SwingUtilities.invokeLater(() -> {
            AdminFrame adminFrame = new AdminFrame(
                    admin,
                    userManager,
                    donationManager,
                    requestManager,
                    matcher
            );
            adminFrame.setVisible(true);
        });

        dispose();
    }
}