package service;

import model.CollectionBooking;
import model.DonationRequest;
import model.FoodAnnouncement;
import model.FoodDonation;

public class RecipientStatsManager {

    private final DonationManager donationManager;
    private final RequestManager requestManager;
    private final CollectionManager collectionManager;
    private final AnnouncementManager announcementManager;

    public RecipientStatsManager(DonationManager donationManager,
                                 RequestManager requestManager,
                                 CollectionManager collectionManager,
                                 AnnouncementManager announcementManager) {
        this.donationManager = donationManager;
        this.requestManager = requestManager;
        this.collectionManager = collectionManager;
        this.announcementManager = announcementManager;
    }

    // ---------- My requests ----------
    public int countMyRequests(String recipientID) {
        return requestManager.getRecipientRequests(recipientID).length;
    }

    // My request status counts: {pending, completed, cancelled}
    public int[] getMyRequestCounts(String recipientID) {
        DonationRequest[] mine = requestManager.getRecipientRequests(recipientID);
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

    public int getUnitsReceived(String recipientID) {
        DonationRequest[] mine = requestManager.getRecipientRequests(recipientID);
        int total = 0;
        for (int i = 0; i < mine.length; i++) {
            if (mine[i] != null && "Completed".equals(mine[i].getStatus())) {
                total += mine[i].getQuantity();
            }
        }
        return total;
    }

    public String[][] getMyRequestRows(String recipientID) {
        DonationRequest[] mine = requestManager.getRecipientRequests(recipientID);

        String[][] rows = new String[mine.length][8];
        for (int i = 0; i < mine.length; i++) {
            DonationRequest r = mine[i];
            FoodDonation food = donationManager.findDonationByID(r.getDonationId());

            CollectionBooking booking =
                    collectionManager.getBookingByRequest(r.getRequestId());
            String stage = "Reserved";
            String date = "";
            String time = "";
            String mapsUrl = "";
            if (booking != null) {
                stage = booking.getStageLabel();
                date = booking.getCollectionDate();
                time = booking.getCollectionTime();
                mapsUrl = booking.getMapsUrl();
            }

            rows[i][0] = r.getRequestId();
            rows[i][1] = food != null ? food.getFoodName() : r.getDonationId();
            rows[i][2] = String.valueOf(r.getQuantity());
            rows[i][3] = r.getStatus();
            rows[i][4] = stage;
            rows[i][5] = date;
            rows[i][6] = time;
            rows[i][7] = mapsUrl;
        }

        String[][] result = new String[rows.length][8];
        for (int i = 0; i < rows.length; i++) {
            result[i] = rows[rows.length - 1 - i];
        }
        return result;
    }

    // My collection progress: only pending requests with their
    // sub-stages (reserved / collection / received)
    public String[][] getMyCollectionProgress(String recipientID) {
        DonationRequest[] mine = requestManager.getRecipientRequests(recipientID);

        String[][] rows = new String[mine.length][8];
        int n = 0;
        for (int i = 0; i < mine.length; i++) {
            DonationRequest r = mine[i];
            if (r == null || !"Pending".equals(r.getStatus())) {
                continue;
            }
            FoodDonation food = donationManager.findDonationByID(r.getDonationId());
            CollectionBooking booking =
                    collectionManager.getBookingByRequest(r.getRequestId());

            rows[n][0] = r.getRequestId();
            rows[n][1] = food != null ? food.getFoodName() : r.getDonationId();
            rows[n][2] = String.valueOf(r.getQuantity());
            rows[n][3] = booking != null ? booking.getStageLabel() : "Reserved";
            rows[n][4] = booking != null ? booking.getCollectionDate() : "";
            rows[n][5] = booking != null ? booking.getCollectionTime() : "";
            rows[n][6] = booking != null ? booking.getLocation()
                    : (food != null ? food.getLocation() : "");
            rows[n][7] = booking != null ? booking.getMapsUrl() : "";
            n++;
        }

        String[][] result = new String[n][8];
        for (int i = 0; i < n; i++) {
            result[i] = rows[n - 1 - i];   // newest first
        }
        return result;
    }

    // ---------- Available food ----------
    public String[][] getAvailableFoodByCategory() {
        FoodDonation[] available = donationManager.getAvailableDonations();

        String[] categories = new String[available.length];
        int[] items = new int[available.length];
        int[] units = new int[available.length];
        int n = 0;

        for (int i = 0; i < available.length; i++) {
            FoodDonation d = available[i];
            if (d == null) {
                continue;
            }
            int found = -1;
            for (int j = 0; j < n; j++) {
                if (categories[j].equalsIgnoreCase(d.getCategory())) {
                    found = j;
                    break;
                }
            }
            if (found == -1) {
                categories[n] = d.getCategory();
                items[n] = 1;
                units[n] = d.getRemainingQuantity();
                n++;
            } else {
                items[found]++;
                units[found] += d.getRemainingQuantity();
            }
        }

        for (int i = 0; i < n - 1; i++) {
            int max = i;
            for (int j = i + 1; j < n; j++) {
                if (units[j] > units[max]) {
                    max = j;
                }
            }
            if (max != i) {
                String tc = categories[i];
                categories[i] = categories[max];
                categories[max] = tc;
                int ti = items[i];
                items[i] = items[max];
                items[max] = ti;
                int tu = units[i];
                units[i] = units[max];
                units[max] = tu;
            }
        }

        String[][] result = new String[n][3];
        for (int i = 0; i < n; i++) {
            result[i][0] = categories[i];
            result[i][1] = String.valueOf(items[i]);
            result[i][2] = String.valueOf(units[i]);
        }
        return result;
    }

    // ---------- Community requests ----------
    public int[] getCommunityStats() {
        return announcementManager.getDemandTotals();
    }

    public FoodAnnouncement[] getOpenCommunityRequests() {
        return announcementManager.getOpenAnnouncements();
    }
}