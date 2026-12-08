
package service;

import model.FoodDonation;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class DonationMatcher {

    // Maximum score: 100
    private static final int CATEGORY_SCORE = 30;
    private static final int QUANTITY_SCORE = 25;
    private static final int LOCATION_SCORE = 20;
    private static final int TIME_SCORE = 25;

    // Find and rank suitable donations
    public MatchResult[] findMatches(
            DonationManager donationManager,
            String requestedCategory,
            int requestedQuantity,
            String recipientLocation) {

        if (donationManager == null ||
            requestedCategory == null ||
            requestedCategory.isBlank() ||
            recipientLocation == null ||
            recipientLocation.isBlank() ||
            requestedQuantity <= 0) {

            return new MatchResult[0];
        }

        // Retrieve all donations from DonationManager
        FoodDonation[] donations = donationManager.getAllDonations();

        MatchResult[] results = new MatchResult[donations.length];
        int matchCount = 0;

        LocalDate today = LocalDate.now();

        for (int i = 0; i < donations.length; i++) {

            FoodDonation donation = donations[i];

            if (donation == null) {
                continue;
            }

            // 1. FOOD CATEGORY
            if (donation.getCategory() == null ||
                !donation.getCategory().equalsIgnoreCase(
                    requestedCategory.trim())) {

                continue;
            }

            // 2. QUANTITY AVAILABLE
            int available = donation.getRemainingQuantity();

            if (available < requestedQuantity || available <= 0) {
                continue;
            }

            // Check donation status
            String status = donation.getStatus();

            if (status == null ||
                (!status.equalsIgnoreCase("AVAILABLE") &&
                 !status.equalsIgnoreCase("RESERVED"))) {

                continue;
            }

            // 3. EXPIRY DATE
            LocalDate expiryDate;

            try {
                expiryDate = LocalDate.parse(donation.getExpiryDate());
            } catch (Exception e) {
                continue;
            }

            // Exclude expired donations
            if (expiryDate.isBefore(today)) {
                continue;
            }

            long daysRemaining =
                ChronoUnit.DAYS.between(today, expiryDate);

            // Calculate individual scores
            int categoryPoints = CATEGORY_SCORE;

            int quantityPoints = calculateQuantityScore(
                available, requestedQuantity);

            int locationPoints = calculateLocationScore(
                donation.getLocation(), recipientLocation);

            int timePoints = calculateTimeScore(daysRemaining);

            // Calculate total score
            int totalScore = categoryPoints
                    + quantityPoints
                    + locationPoints
                    + timePoints;

            // Generate recommendation explanation
            String explanation = generateExplanation(
                donation,
                available,
                requestedQuantity,
                daysRemaining,
                categoryPoints,
                quantityPoints,
                locationPoints,
                timePoints
            );

            // Store recommendation
            results[matchCount] = new MatchResult(
                donation,
                requestedQuantity,
                totalScore,
                daysRemaining,
                explanation
            );

            matchCount++;
        }

        // Create array containing only valid matches
        MatchResult[] finalResults = new MatchResult[matchCount];

        for (int i = 0; i < matchCount; i++) {
            finalResults[i] = results[i];
        }

        // Rank recommendations by score
        sortMatches(finalResults);

        return finalResults;
    }

    // Calculate quantity suitability
    private int calculateQuantityScore(
            int available, int requested) {

        double surplusPercentage =
            ((double) (available - requested) / requested) * 100;

        if (available == requested) {
            return 25;
        } else if (surplusPercentage <= 25) {
            return 22;
        } else if (surplusPercentage <= 50) {
            return 18;
        } else {
            return 12;
        }
    }

    // Calculate collection location suitability
    private int calculateLocationScore(
            String donationLocation,
            String recipientLocation) {

        if (donationLocation == null ||
            recipientLocation == null ||
            donationLocation.isBlank() ||
            recipientLocation.isBlank()) {

            return 0;
        }

        String donation = donationLocation.trim();
        String recipient = recipientLocation.trim();

        if (donation.equalsIgnoreCase(recipient)) {
            return 20;
        } else if (
            donation.toLowerCase().contains(recipient.toLowerCase()) ||
            recipient.toLowerCase().contains(donation.toLowerCase())) {

            return 10;
        } else {
            return 0;
        }
    }

    // Calculate urgency based on expiry date
    private int calculateTimeScore(long daysRemaining) {

        if (daysRemaining <= 1) {
            return 25;
        } else if (daysRemaining <= 3) {
            return 22;
        } else if (daysRemaining <= 7) {
            return 18;
        } else if (daysRemaining <= 14) {
            return 12;
        } else {
            return 5;
        }
    }

    // Explain why a donation is recommended
    private String generateExplanation(
            FoodDonation donation,
            int available,
            int requested,
            long daysRemaining,
            int categoryPoints,
            int quantityPoints,
            int locationPoints,
            int timePoints) {

        String explanation = "";

        explanation += "Food category matches. ";

        explanation += "Available quantity: " + available
                + ", requested quantity: " + requested + ". ";

        if (locationPoints == 20) {
            explanation += "Collection location matches exactly. ";
        } else if (locationPoints == 10) {
            explanation += "Collection locations are similar. ";
        } else {
            explanation += "Collection locations are different. ";
        }

        explanation += "Expiry date: "
                + donation.getExpiryDate()
                + " (" + daysRemaining + " days remaining). ";

        explanation += "Score breakdown: Category "
                + categoryPoints
                + ", Quantity " + quantityPoints
                + ", Location " + locationPoints
                + ", Time " + timePoints + ".";

        return explanation;
    }

    // Sort recommendations from highest score to lowest score
    private void sortMatches(MatchResult[] results) {

        for (int i = 0; i < results.length - 1; i++) {

            for (int j = 0; j < results.length - i - 1; j++) {

                if (results[j].getScore()
                        < results[j + 1].getScore()) {

                    MatchResult temp = results[j];

                    results[j] = results[j + 1];

                    results[j + 1] = temp;
                }
            }
        }
    }

    // Store information about each recommendation
    public static class MatchResult {

        private FoodDonation donation;
        private int requestedQuantity;
        private int score;
        private long daysRemaining;
        private String explanation;

        public MatchResult(
                FoodDonation donation,
                int requestedQuantity,
                int score,
                long daysRemaining,
                String explanation) {

            this.donation = donation;
            this.requestedQuantity = requestedQuantity;
            this.score = score;
            this.daysRemaining = daysRemaining;
            this.explanation = explanation;
        }

        public FoodDonation getDonation() {
            return donation;
        }

        public String getDonationID() {
            return donation.getDonationID();
        }

        public String getFoodName() {
            return donation.getFoodName();
        }

        public String getCategory() {
            return donation.getCategory();
        }

        public int getQuantityAvailable() {
            return donation.getRemainingQuantity();
        }

        public int getQuantityRequested() {
            return requestedQuantity;
        }

        public String getLocation() {
            return donation.getLocation();
        }

        public String getExpiryDate() {
            return donation.getExpiryDate();
        }

        public int getScore() {
            return score;
        }

        public long getDaysRemaining() {
            return daysRemaining;
        }

        public String getExplanation() {
            return explanation;
        }

        @Override
        public String toString() {

            return "Donation ID: " + getDonationID()
                    + "\nFood: " + getFoodName()
                    + "\nCategory: " + getCategory()
                    + "\nAvailable Quantity: " + getQuantityAvailable()
                    + "\nRequested Quantity: " + requestedQuantity
                    + "\nLocation: " + getLocation()
                    + "\nExpiry Date: " + getExpiryDate()
                    + "\nMatch Score: " + score + "/100"
                    + "\nReason: " + explanation;
        }
    }
}

