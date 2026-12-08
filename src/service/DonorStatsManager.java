package service;

import model.DonationRequest;
import model.FoodAnnouncement;
import model.FoodDonation;

public class DonorStatsManager {

    private final DonationManager donationManager;
    private final RequestManager requestManager;
    private final AnnouncementManager announcementManager;

    public DonorStatsManager(DonationManager donationManager,
                             RequestManager requestManager,
                             AnnouncementManager announcementManager) {
        this.donationManager = donationManager;
        this.requestManager = requestManager;
        this.announcementManager = announcementManager;
    }

    // ---------- My donations ----------
    public int countMyDonationsByStatus(String donorID, String status) {
        FoodDonation[] mine = donationManager.getDonationsByDonor(donorID);
        int n = 0;
        for (int i = 0; i < mine.length; i++) {
            if (mine[i] != null && mine[i].getStatus().equalsIgnoreCase(status)) {
                n++;
            }
        }
        return n;
    }

    public int countMyDonations(String donorID) {
        return donationManager.getDonationsByDonor(donorID).length;
    }

    public String[][] getMyDonationRows(String donorID) {
        FoodDonation[] mine = donationManager.getDonationsByDonor(donorID);
        String[][] rows = new String[mine.length][8];
        for (int i = 0; i < mine.length; i++) {
            FoodDonation d = mine[i];
            rows[i][0] = d.getDonationID();
            rows[i][1] = d.getFoodName();
            rows[i][2] = d.getCategory();
            rows[i][3] = String.valueOf(d.getQuantity());
            rows[i][4] = String.valueOf(d.getRemainingQuantity());
            rows[i][5] = d.getExpiryDate();
            rows[i][6] = d.getExpiryUrgency();
            rows[i][7] = d.getStatus();
        }
        return rows;
    }

    public int[] getMyQuantities(String donorID) {
        FoodDonation[] mine = donationManager.getDonationsByDonor(donorID);
        int total = 0;
        int remaining = 0;
        for (int i = 0; i < mine.length; i++) {
            total += mine[i].getQuantity();
            remaining += mine[i].getRemainingQuantity();
        }
        return new int[]{total, remaining};
    }

    // My request status counts: {pending, completed, cancelled}
    public int[] getMyRequestCounts(String donorID) {
        DonationRequest[] mine = getRequestsForMyDonations(donorID);
        int[] counts = new int[3];
        for (int i = 0; i < mine.length; i++) {
            String s = mine[i].getStatus();
            if ("Pending".equals(s)) {
                counts[0]++;
            } else if ("Completed".equals(s)) {
                counts[1]++;
            } else if ("Cancelled".equals(s)) {
                counts[2]++;
            }
        }
        return counts;
    }

    // All requests placed on my donations
    private DonationRequest[] getRequestsForMyDonations(String donorID) {
        FoodDonation[] mine = donationManager.getDonationsByDonor(donorID);
        DonationRequest[] all = requestManager.getAllRequests();
        DonationRequest[] result = new DonationRequest[all.length];
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i] == null) {
                continue;
            }
            for (int j = 0; j < mine.length; j++) {
                if (mine[j] != null
                        && all[i].getDonationId().equals(mine[j].getDonationID())) {
                    result[n] = all[i];
                    n++;
                    break;
                }
            }
        }
        DonationRequest[] trimmed = new DonationRequest[n];
        for (int i = 0; i < n; i++) {
            trimmed[i] = result[i];
        }
        return trimmed;
    }

    // My pending requests, newest first, with food details:
    // requestID, foodName, quantity, status, recipientID
    public String[][] getMyPendingRequestRows(String donorID) {
        DonationRequest[] mine = getRequestsForMyDonations(donorID);
        String[][] rows = new String[mine.length][5];
        int n = 0;
        for (int i = 0; i < mine.length; i++) {
            DonationRequest r = mine[i];
            if (r == null || !"Pending".equals(r.getStatus())) {
                continue;
            }
            FoodDonation food = donationManager.findDonationByID(r.getDonationId());
            rows[n][0] = r.getRequestId();
            rows[n][1] = food != null ? food.getFoodName() : r.getDonationId();
            rows[n][2] = String.valueOf(r.getQuantity());
            rows[n][3] = r.getStatus();
            rows[n][4] = r.getRecipientId();
            n++;
        }
        String[][] result = new String[n][5];
        for (int i = 0; i < n; i++) {
            result[i] = rows[n - 1 - i];   // newest first
        }
        return result;
    }

    // ---------- Community request stats ----------
    // Open community needs: {openNeeds, unitsNeeded, fulfilledSoFar, topCategory}
    public String[] getCommunityStats() {
        int[] totals = announcementManager.getDemandTotals();
        String top = "None";
        String[][] demand = announcementManager.getCommunityDemandByCategory();
        if (demand.length > 0) {
            top = demand[0][0] + " (" + demand[0][1] + " units)";
        }
        return new String[]{
                String.valueOf(totals[0]),
                String.valueOf(totals[1]),
                String.valueOf(announcementManager.countFulfilled()),
                top};
    }

    public FoodAnnouncement[] getOpenCommunityRequests() {
        return announcementManager.getOpenAnnouncements();
    }
}
