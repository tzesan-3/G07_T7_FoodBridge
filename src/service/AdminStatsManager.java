package service;

import model.DonationRequest;
import model.FoodDonation;
import model.User;

//Data layer for the admin home dashboard (A3).
public class AdminStatsManager {

    private final DonationManager donationManager;
    private final RequestManager requestManager;
    private final UserManager userManager;

    public AdminStatsManager(DonationManager donationManager,
                             RequestManager requestManager,
                             UserManager userManager) {
        this.donationManager = donationManager;
        this.requestManager = requestManager;
        this.userManager = userManager;
    }

    // ---------- Inventory summary ----------
    public int countDonationsByStatus(String status) {
        FoodDonation[] all = donationManager.getAllDonations();
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i] != null && all[i].getStatus().equalsIgnoreCase(status)) {
                n++;
            }
        }
        return n;
    }

    // Total units listed and total units still unreserved across all donations
    public int[] getInventoryQuantities() {
        FoodDonation[] all = donationManager.getAllDonations();
        int total = 0;
        int remaining = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i] == null) {
                continue;
            }
            total += all[i].getQuantity();
            remaining += all[i].getRemainingQuantity();
        }
        return new int[]{total, remaining};
    }

    // ---------- Request statistics ----------
    public int countRequestsByStatus(String status) {
        return requestManager.countRequestsByStatus(status);
    }

    public int getTotalRequests() {
        return requestManager.getRequestCount();
    }

    // ---------- Collected units ----------
    public String[][] getCollectedRecords() {
        DonationRequest[] all = requestManager.getAllRequests();

        String[][] rows = new String[all.length][5];
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            DonationRequest r = all[i];
            if (r == null || !r.getStatus().equals("Completed")) {
                continue;
            }
            FoodDonation food = donationManager.findDonationByID(r.getDonationId());

            rows[n][0] = r.getRecipientId();
            rows[n][1] = getUserName(r.getRecipientId());
            rows[n][2] = food != null ? food.getFoodName() : r.getDonationId();
            rows[n][3] = r.getDonationId();
            rows[n][4] = String.valueOf(r.getQuantity());
            n++;
        }

        String[][] result = new String[n][5];
        for (int i = 0; i < n; i++) {
            result[i] = rows[n - 1 - i];   // newest first
        }
        return result;
    }

    // Total units successfully collected platform-wide
    public int getTotalCollectedUnits() {
        DonationRequest[] all = requestManager.getAllRequests();
        int total = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i] != null && all[i].getStatus().equals("Completed")) {
                total += all[i].getQuantity();
            }
        }
        return total;
    }

    // ---------- Expiry urgency (for the expiry panel) ----------
    // Counts by urgency level: {RED, ORANGE, GREEN, EXPIRED}
    // RED = 1 day or less, ORANGE = 2-3 days, GREEN = more than 3 days
    public int[] getExpiryUrgencyCounts() {
        FoodDonation[] all = donationManager.getAllDonations();
        int[] counts = new int[4];
        for (int i = 0; i < all.length; i++) {
            if (all[i] == null) {
                continue;
            }
            String urgency = all[i].getExpiryUrgency();
            if ("RED".equals(urgency)) {
                counts[0]++;
            } else if ("ORANGE".equals(urgency)) {
                counts[1]++;
            } else if ("GREEN".equals(urgency)) {
                counts[2]++;
            } else if ("EXPIRED".equals(urgency)) {
                counts[3]++;
            }
        }
        return counts;
    }

    // ---------- User counts ----------
    public int[] getUserCounts() {
        User[] users = userManager.getAllUsers();
        int donors = 0;
        int recipients = 0;
        for (int i = 0; i < users.length; i++) {
            if (users[i] == null) {
                continue;
            }
            if ("Donor".equals(users[i].getRole())) {
                donors++;
            } else if ("Recipient".equals(users[i].getRole())) {
                recipients++;
            }
        }
        return new int[]{users.length, donors, recipients};
    }

    // ---------- Helpers ----------
    public String getUserName(String userID) {
        if (userID == null || "admin".equals(userID)) {
            return "Admin";
        }
        User[] users = userManager.getAllUsers();
        for (int i = 0; i < users.length; i++) {
            if (users[i] != null && users[i].getUserID().equals(userID)) {
                return users[i].getname();
            }
        }
        return userID;
    }

    // Plain-text summary the admin report can embed
    public String getSummaryText() {
        int[] inv = getInventoryQuantities();
        int[] urg = getExpiryUrgencyCounts();
        int[] users = getUserCounts();

        return "PLATFORM SUMMARY\n"
                + "Users: " + users[0] + " (" + users[1] + " donors, "
                + users[2] + " recipients)\n"
                + "Donations: " + donationManager.getAllDonations().length
                + " (available " + countDonationsByStatus("AVAILABLE")
                + ", reserved " + countDonationsByStatus("RESERVED")
                + ", expired " + countDonationsByStatus("EXPIRED") + ")\n"
                + "Units listed: " + inv[0] + ", still available: " + inv[1] + "\n"
                + "Units collected: " + getTotalCollectedUnits() + "\n"
                + "Requests: " + getTotalRequests()
                + " (pending " + countRequestsByStatus("Pending")
                + ", completed " + countRequestsByStatus("Completed")
                + ", cancelled " + countRequestsByStatus("Cancelled") + ")\n"
                + "Expiry alerts: " + urg[0] + " urgent (red), "
                + urg[1] + " soon (orange), "
                + urg[3] + " expired";
    }
}
