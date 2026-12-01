


package service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeParseException;

public class DonationMatcher {

    private final int MAX_DONATIONS = 1000;
    private final int MAX_REQUESTS = 1000;

    // Donation information
    private String[] donationIds;
    private String[] foodCategories;
    private int[] quantitiesAvailable;
    private String[] donationLocations;
    private LocalDate[] expiryDates;
    private LocalDate[] useByDates;
    private String[] donationStatuses;

    // Recipient request information
    private String[] requestIds;
    private String[] requestedCategories;
    private int[] quantitiesRequested;
    private String[] recipientLocations;

    private int donationCount;
    private int requestCount;

    // Constructor
    public DonationMatcher() {

        donationIds = new String[MAX_DONATIONS];
        foodCategories = new String[MAX_DONATIONS];
        quantitiesAvailable = new int[MAX_DONATIONS];
        donationLocations = new String[MAX_DONATIONS];
        expiryDates = new LocalDate[MAX_DONATIONS];
        useByDates = new LocalDate[MAX_DONATIONS];
        donationStatuses = new String[MAX_DONATIONS];

        requestIds = new String[MAX_REQUESTS];
        requestedCategories = new String[MAX_REQUESTS];
        quantitiesRequested = new int[MAX_REQUESTS];
        recipientLocations = new String[MAX_REQUESTS];

        donationCount = 0;
        requestCount = 0;
    }

    // Add donation information
    // Date format: YYYY-MM-DD
    public void addDonation(String donationId,
                            String category,
                            int quantity,
                            String location,
                            String expiryDate,
                            String useByDate,
                            String status)
                            throws InvalidMatchDataException {

        if (isEmpty(donationId) || isEmpty(category)
                || isEmpty(location) || isEmpty(status)) {
            throw new InvalidMatchDataException(
                    "Donation information cannot be empty.");
        }

        if (quantity <= 0) {
            throw new InvalidMatchDataException(
                    "Available quantity must be greater than zero.");
        }

        if (donationCount >= MAX_DONATIONS) {
            throw new InvalidMatchDataException(
                    "Donation storage is full.");
        }

        for (int i = 0; i < donationCount; i++) {
            if (donationIds[i].equalsIgnoreCase(donationId.trim())) {
                throw new InvalidMatchDataException(
                        "Donation ID already exists.");
            }
        }

        LocalDate expiry = parseDate(expiryDate);
        LocalDate useBy = parseDate(useByDate);

        if (expiry == null && useBy == null) {
            throw new InvalidMatchDataException(
                    "At least one expiry or use-by date is required.");
        }

        donationIds[donationCount] = donationId.trim();
        foodCategories[donationCount] = category.trim();
        quantitiesAvailable[donationCount] = quantity;
        donationLocations[donationCount] = location.trim();
        expiryDates[donationCount] = expiry;
        useByDates[donationCount] = useBy;
        donationStatuses[donationCount] = status.trim();

        donationCount++;
    }

    // Add recipient request information
    public void addRequest(String requestId,
                           String category,
                           int quantity,
                           String location)
                           throws InvalidMatchDataException {

        if (isEmpty(requestId) || isEmpty(category)
                || isEmpty(location)) {
            throw new InvalidMatchDataException(
                    "Request information cannot be empty.");
        }

        if (quantity <= 0) {
            throw new InvalidMatchDataException(
                    "Requested quantity must be greater than zero.");
        }

        if (requestCount >= MAX_REQUESTS) {
            throw new InvalidMatchDataException(
                    "Request storage is full.");
        }

        for (int i = 0; i < requestCount; i++) {
            if (requestIds[i].equalsIgnoreCase(requestId.trim())) {
                throw new InvalidMatchDataException(
                        "Request ID already exists.");
            }
        }

        requestIds[requestCount] = requestId.trim();
        requestedCategories[requestCount] = category.trim();
        quantitiesRequested[requestCount] = quantity;
        recipientLocations[requestCount] = location.trim();

        requestCount++;
    }

    // Find suitable donation-request matches
    public MatchResult[] findMatches(String currentDate)
            throws InvalidMatchDataException {

        LocalDate today = parseDate(currentDate);

        if (today == null) {
            throw new InvalidMatchDataException(
                    "Invalid current date. Use YYYY-MM-DD.");
        }

        MatchResult[] results =
                new MatchResult[donationCount * requestCount];

        int matchCount = 0;

        for (int i = 0; i < donationCount; i++) {

            for (int j = 0; j < requestCount; j++) {

                boolean categoryMatch =
                        foodCategories[i].equalsIgnoreCase(
                                requestedCategories[j]);

                boolean sufficientQuantity =
                        quantitiesAvailable[i] >=
                                quantitiesRequested[j];

                boolean available =
                        donationStatuses[i].equalsIgnoreCase(
                                "Available");

                LocalDate deadline = getDeadline(i);

                boolean notExpired =
                        !deadline.isBefore(today);

                if (categoryMatch && sufficientQuantity
                        && available && notExpired) {

                    int quantityScore = calculateQuantityScore(
                            quantitiesAvailable[i],
                            quantitiesRequested[j]);

                    int locationScore = calculateLocationScore(
                            donationLocations[i],
                            recipientLocations[j]);

                    int timeScore = calculateTimeScore(
                            deadline, today);

                    int totalScore = 30
                            + quantityScore
                            + locationScore
                            + timeScore;

                    String explanation = generateExplanation(
                            i, j, deadline, today,
                            quantityScore, locationScore);

                    results[matchCount] = new MatchResult(
                            donationIds[i],
                            requestIds[j],
                            foodCategories[i],
                            quantitiesAvailable[i],
                            quantitiesRequested[j],
                            donationLocations[i],
                            deadline,
                            totalScore,
                            explanation
                    );

                    matchCount++;
                }
            }
        }

        // Store only successful matches
        MatchResult[] matches = new MatchResult[matchCount];

        for (int i = 0; i < matchCount; i++) {
            matches[i] = results[i];
        }

        sortMatches(matches);

        return matches;
    }

    // Quantity suitability score (25 points maximum)
    private int calculateQuantityScore(int available,
                                       int requested) {

        if (available == requested) {
            return 25;
        }

        double surplus =
                ((double) (available - requested) / requested) * 100;

        if (surplus <= 25) {
            return 22;
        } else if (surplus <= 50) {
            return 18;
        } else {
            return 12;
        }
    }

    // Collection location score (20 points maximum)
    private int calculateLocationScore(String donationLocation,
                                       String recipientLocation) {

        String donation = donationLocation.trim().toLowerCase();
        String recipient = recipientLocation.trim().toLowerCase();

        if (donation.equals(recipient)) {
            return 20;
        }

        if (donation.contains(recipient)
                || recipient.contains(donation)) {
            return 10;
        }

        return 0;
    }

    // Expiry and use-by urgency score (25 points maximum)
    private int calculateTimeScore(LocalDate deadline,
                                   LocalDate today) {

        long daysLeft = ChronoUnit.DAYS.between(
                today, deadline);

        if (daysLeft <= 1) {
            return 25;
        } else if (daysLeft <= 3) {
            return 22;
        } else if (daysLeft <= 7) {
            return 18;
        } else if (daysLeft <= 14) {
            return 12;
        } else {
            return 5;
        }
    }

    // Find the earliest applicable deadline
    private LocalDate getDeadline(int index) {

        LocalDate expiry = expiryDates[index];
        LocalDate useBy = useByDates[index];

        if (expiry == null) {
            return useBy;
        }

        if (useBy == null) {
            return expiry;
        }

        if (expiry.isBefore(useBy)) {
            return expiry;
        }

        return useBy;
    }

    // Generate explanation for recommendation
    private String generateExplanation(int donationIndex,
                                       int requestIndex,
                                       LocalDate deadline,
                                       LocalDate today,
                                       int quantityScore,
                                       int locationScore) {

        String explanation =
                "Food category matches the request. ";

        if (quantityScore == 25) {
            explanation +=
                    "Available quantity exactly matches the request. ";
        } else {
            explanation +=
                    "Sufficient food quantity is available. ";
        }

        if (locationScore == 20) {
            explanation +=
                    "Collection locations match. ";
        } else if (locationScore == 10) {
            explanation +=
                    "Location names partially match. ";
        } else {
            explanation +=
                    "Collection locations differ; transportation "
                    + "arrangements should be checked. ";
        }

        long daysLeft = ChronoUnit.DAYS.between(
                today, deadline);

        if (daysLeft == 0) {
            explanation += "Collection deadline is today.";
        } else if (daysLeft == 1) {
            explanation += "Only 1 day remains before the deadline.";
        } else {
            explanation += "Time remaining before deadline: "
                    + daysLeft + " days.";
        }

        return explanation;
    }

    // Bubble Sort: highest score first
    private void sortMatches(MatchResult[] matches) {

        for (int i = 0; i < matches.length - 1; i++) {

            for (int j = 0; j < matches.length - i - 1; j++) {

                if (matches[j].getScore()
                        < matches[j + 1].getScore()) {

                    MatchResult temp = matches[j];
                    matches[j] = matches[j + 1];
                    matches[j + 1] = temp;
                }
            }
        }
    }

    // Check empty strings
    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    // Parse date
    private LocalDate parseDate(String date)
            throws InvalidMatchDataException {

        if (date == null || date.trim().isEmpty()) {
            return null;
        }

        try {
            return LocalDate.parse(date.trim());
        } catch (DateTimeParseException e) {
            throw new InvalidMatchDataException(
                    "Invalid date. Use YYYY-MM-DD.");
        }
    }

    // Getters
    public int getDonationCount() {
        return donationCount;
    }

    public int getRequestCount() {
        return requestCount;
    }

    // Matching result class
    public static class MatchResult {

        private String donationId;
        private String requestId;
        private String category;
        private int quantityAvailable;
        private int quantityRequested;
        private String location;
        private LocalDate deadline;
        private int score;
        private String explanation;

        public MatchResult(String donationId,
                           String requestId,
                           String category,
                           int quantityAvailable,
                           int quantityRequested,
                           String location,
                           LocalDate deadline,
                           int score,
                           String explanation) {

            this.donationId = donationId;
            this.requestId = requestId;
            this.category = category;
            this.quantityAvailable = quantityAvailable;
            this.quantityRequested = quantityRequested;
            this.location = location;
            this.deadline = deadline;
            this.score = score;
            this.explanation = explanation;
        }

        public String getDonationId() {
            return donationId;
        }

        public String getRequestId() {
            return requestId;
        }

        public String getCategory() {
            return category;
        }

        public int getQuantityAvailable() {
            return quantityAvailable;
        }

        public int getQuantityRequested() {
            return quantityRequested;
        }

        public String getLocation() {
            return location;
        }

        public LocalDate getDeadline() {
            return deadline;
        }

        public int getScore() {
            return score;
        }

        public String getExplanation() {
            return explanation;
        }
    }

    // Custom exception
    public static class InvalidMatchDataException extends Exception {

        public InvalidMatchDataException(String message) {
            super(message);
        }
    }
}
