package service;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import exception.InvalidRequestException;
import model.DonationRequest;
import model.FoodDonation;
import model.Notification;

public class RequestManager {

    private DonationRequest[] requests = new DonationRequest[1000];
    private int count = 0;
    private String fileName = "data/requests.txt";
    private boolean safeToSave = false;
    private DonationManager donationManager;
    private NotificationManager notificationManager;
    private CollectionManager collectionManager;

    public void setDonationManager(DonationManager manager) {
        donationManager = manager;
    }

    // Set by Main so request events create notifications
    public void setNotificationManager(NotificationManager manager) {
        notificationManager = manager;
    }

    // Set by Main so new requests get a collection booking (D4)
    public void setCollectionManager(CollectionManager manager) {
        collectionManager = manager;
    }

    // Fire a notification if the manager is wired; never breaks the flow
    private void fireNotification(String userID, String type, String message) {
        if (notificationManager != null) {
            notificationManager.notify(userID, type, message);
        }
    }

    public boolean hasActiveRequestsFor(String donationID) {
        for (int i = 0; i < count; i++) {
            DonationRequest r = requests[i];
            if (r != null && r.getDonationId().equals(donationID)
                    && r.getStatus().equals("Pending")) {
                return true;
            }
        }
        return false;
    }
    
    // Validate and add a request with an automatically generated ID
    private void addRequest(String rcpt, String donation, int qty)
            throws InvalidRequestException {
        if (isInvalidId(rcpt) || isInvalidId(donation)) {
            throw new InvalidRequestException("Invalid recipient or donation ID.");
        }
        if (qty <= 0) {
            throw new InvalidRequestException("Quantity must be greater than zero.");
        }
        if (count >= requests.length) {
            throw new InvalidRequestException("Request storage is full.");
        }
        validateDonation(donation, qty);
        DonationRequest request = new DonationRequest();
        request.createRequest(generateRequestId(), rcpt, donation, qty);
        requests[count] = request;
        count++;
    }

    // Submit a request and reserve food quantity
    public void submitRequest(String rcpt, String donation, int qty)
            throws InvalidRequestException {
        submitRequest(rcpt, donation, qty, "");
    }

    // Submit a request, optionally linked to a community announcement.
    public void submitRequest(String rcpt, String donation, int qty, String annID)
            throws InvalidRequestException {

        if (!safeToSave) {
            throw new InvalidRequestException("Request storage is not ready.");
        }

        FoodDonation food = validateDonation(donation, qty);

        int oldQuantity = food.getRemainingQuantity();
        String oldStatus = food.getStatus();

        addRequest(rcpt, donation, qty);
        requests[count - 1].setAnnID(annID);

        if (!food.reduceQuantity(qty)) {
            count--;
            requests[count] = null;
            throw new InvalidRequestException("Unable to reserve food quantity.");
        }

        updateDonationStatus(food);
        if (!donationManager.saveDonations()) {
            count--;
            requests[count] = null;
            food.setRemainingQuantity(oldQuantity);
            food.setStatus(oldStatus);
            restoreDonationFile();
            throw new InvalidRequestException("Unable to save donation.");
        }

        if (!saveRequests()) {
            count--;
            requests[count] = null;

            food.setRemainingQuantity(oldQuantity);
            food.setStatus(oldStatus);
            restoreDonationFile();
            throw new InvalidRequestException("Unable to save request.");
        }

        // Notify the donor that someone requested their food
        fireNotification(food.getDonorID(), Notification.NEW_REQUEST,
                "Recipient " + rcpt + " requested " + qty + " units of "
                        + food.getFoodName() + " (" + donation + ").");

        // Create the collection booking at stage RESERVED (D4)
        if (collectionManager != null) {
            collectionManager.createBooking(
                    requests[count - 1].getRequestId(), food.getLocation());
        }
    }

    // Complete an approved request
    public void completeRequest(String req, String rcpt)
            throws InvalidRequestException {

        if (!safeToSave) {
            throw new InvalidRequestException("Request storage is not ready.");
        }

        int index = searchRequest(req);

        if (index == -1) {
            throw new InvalidRequestException("Request not found.");
        }

        if (!requests[index].getRecipientId().equals(rcpt)) {
            throw new InvalidRequestException(
                    "You can only complete your own requests.");
        }

        if (!requests[index].getStatus().equals("Pending")) {
            throw new InvalidRequestException(
                    "Only pending requests can be completed.");
        }

        requests[index].setStatus("Completed");

        if (!saveRequests()) {
            requests[index].setStatus("Pending");
            throw new InvalidRequestException(
                    "Unable to complete request.");
        }

        // Notify the donor that the food was collected
        FoodDonation food = null;
        if (donationManager != null) {
            food = donationManager.findDonationByID(requests[index].getDonationId());
        }
        if (food != null) {
            fireNotification(food.getDonorID(), Notification.COMPLETED,
                    "Recipient " + rcpt + " completed the collection of "
                            + requests[index].getQuantity() + " units of "
                            + food.getFoodName() + " ("
                            + requests[index].getRequestId() + ").");
        }
    }

    public void cancelRequest(String req, String rcpt)
            throws InvalidRequestException {
        if (!safeToSave) {
            throw new InvalidRequestException("Request storage is not ready.");
        }

        int index = searchRequest(req);
        if (index == -1) {
            throw new InvalidRequestException("Request not found.");
        }

        if (!requests[index].getRecipientId().equals(rcpt)) {
            throw new InvalidRequestException("You can only cancel your own requests.");
        }

        if (!requests[index].getStatus().equals("Pending")) {
            throw new InvalidRequestException("Only pending requests can be cancelled.");
        }
        if (collectionManager != null) {
            model.CollectionBooking booking =
                    collectionManager.getBookingByRequest(req);
            if (booking != null
                    && model.CollectionBooking.STAGE_SCHEDULED.equals(booking.getStage())) {
                throw new InvalidRequestException(
                        "This request has a scheduled collection. "
                        + "Please contact the admin to cancel it.");
            }
        }
        if (donationManager == null) {
            throw new InvalidRequestException("DonationManager is not connected.");
       }
       String donation = requests[index].getDonationId();
       int qty = requests[index].getQuantity();
       FoodDonation food =donationManager.findDonationByID(donation);

       if (food == null) {
           throw new InvalidRequestException("Donation not found.");
       }
       if (qty > food.getQuantity() - food.getRemainingQuantity()) {
           throw new InvalidRequestException("Unable to restore reserved quantity.");
       }

       int oldQuantity = food.getRemainingQuantity();
       String oldStatus = food.getStatus();

       // Mark Cancelled instead of deleting the row
       requests[index].setStatus("Cancelled");

       food.restoreQuantity(qty);
       updateDonationStatus(food);
        if (!donationManager.saveDonations()) {
            requests[index].setStatus("Pending");
            food.setRemainingQuantity(oldQuantity);
            food.setStatus(oldStatus);

            restoreDonationFile();

            throw new InvalidRequestException("Unable to save donation.");
        }

           if (!saveRequests()) {
               requests[index].setStatus("Pending");
               food.setRemainingQuantity(oldQuantity);
               food.setStatus(oldStatus);
               restoreDonationFile();
               throw new InvalidRequestException("Unable to cancel request.");
           }

           // Notify the donor that the reservation was cancelled
           fireNotification(food.getDonorID(), Notification.CANCELLED,
                   "Recipient " + rcpt + " cancelled their request for "
                           + qty + " units of " + food.getFoodName()
                           + " (" + req + ").");

           // Remove the collection booking as well (D4)
           if (collectionManager != null) {
               collectionManager.removeBooking(req);
           }
    }

    public void forceCancel(String req)
            throws InvalidRequestException {
        if (!safeToSave) {
            throw new InvalidRequestException("Request storage is not ready.");
        }

        int index = searchRequest(req);
        if (index == -1) {
            throw new InvalidRequestException("Request not found.");
        }
        if (!requests[index].getStatus().equals("Pending")) {
            throw new InvalidRequestException("Only pending requests can be cancelled.");
        }
        if (donationManager == null) {
            throw new InvalidRequestException("DonationManager is not connected.");
        }

        FoodDonation food = donationManager.findDonationByID(
                requests[index].getDonationId());
        if (food == null) {
            throw new InvalidRequestException("Donation not found.");
        }
        int qty = requests[index].getQuantity();
        if (qty > food.getQuantity() - food.getRemainingQuantity()) {
            throw new InvalidRequestException("Unable to restore reserved quantity.");
        }

        int oldQuantity = food.getRemainingQuantity();
        String oldStatus = food.getStatus();

        requests[index].setStatus("Cancelled");
        food.restoreQuantity(qty);
        updateDonationStatus(food);

        if (!donationManager.saveDonations()) {
            requests[index].setStatus("Pending");
            food.setRemainingQuantity(oldQuantity);
            food.setStatus(oldStatus);
            restoreDonationFile();
            throw new InvalidRequestException("Unable to save donation.");
        }
        if (!saveRequests()) {
            requests[index].setStatus("Pending");
            food.setRemainingQuantity(oldQuantity);
            food.setStatus(oldStatus);
            restoreDonationFile();
            throw new InvalidRequestException("Unable to cancel request.");
        }
    }

    // Find the index of a request
    private int searchRequest(String req) {
        for (int i = 0; i < count; i++) {
            if (requests[i].getRequestId().equals(req)) {
                return i;
            }
        }
        return -1;
    }

    // Return a specific request
    public DonationRequest getRequest(String req) {
        int index = searchRequest(req);
        if (index == -1) {
            return null;
        } else {
            return requests[index];
        }
    }

    // Return all requests for the admin dashboard
    public DonationRequest[] getAllRequests() {
        DonationRequest[] result = new DonationRequest[count];
        for (int i = 0; i < count; i++) {
            result[i] = requests[i];
        }
        return result;
    }

    public DonationRequest[] getRequestsByCategory(String category,
                                                   DonationManager donationManager) {
        if (category == null || category.isBlank()
                || category.equalsIgnoreCase("All")) {
            return getAllRequests();
        }
        DonationRequest[] all = new DonationRequest[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (requests[i] == null) {
                continue;
            }
            FoodDonation food = donationManager != null
                    ? donationManager.findDonationByID(requests[i].getDonationId())
                    : null;
            if (food != null
                    && food.getCategory().equalsIgnoreCase(category)) {
                all[n] = requests[i];
                n++;
            }
        }
        DonationRequest[] result = new DonationRequest[n];
        for (int i = 0; i < n; i++) {
            result[i] = all[i];
        }
        return result;
    }

    // Return the total number of requests
    public int getRequestCount() {
        return count;
    }

    // Count requests for a specific recipient
    private int getRecipientRequestCount(String rcpt) {
        int total = 0;
        for (int i = 0; i < count; i++) {
            if (requests[i].getRecipientId().equals(rcpt)) {
                total++;
            }
        }
        return total;
    }

    // Return requests for a specific recipient
    public DonationRequest[] getRecipientRequests(String rcpt) {
        int total = getRecipientRequestCount(rcpt);
        DonationRequest[] result = new DonationRequest[total];
        int index = 0;
        for (int i = 0; i < count; i++) {
            if (requests[i].getRecipientId().equals(rcpt)) {
                result[index] = requests[i];
                index++;
            }
        }
        return result;
    }

    // Count requests by status
    public int countRequestsByStatus(String status) {
        int total = 0;
        for (int i = 0; i < count; i++) {
            if (requests[i].getStatus().equals(status)) {
                total++;
            }
        }
        return total;
    }
    
    // Restore the original donation file if request saving fails
    private void restoreDonationFile()
            throws InvalidRequestException {

        if (!donationManager.saveDonations()) {
            safeToSave = false;

            throw new InvalidRequestException(
                    "Rollback failed. Please stop using the system "
                    + "and check the data files.");
        }
    }
    
    // Save requests to a text file
    public boolean saveRequests() {
        if (!safeToSave) {
            System.out.println("Saving blocked due to unsuccessful loading.");
            return false;
        }
        File tempFile = new File(fileName + ".tmp");
        try {
            FileWriter writer = new FileWriter(tempFile);
            try {
                for (int i = 0; i < count; i++) {
                    writer.write(requests[i].getRequestData() + "\n");
                }
            } finally {
                writer.close();
            }
            Files.move(
                    tempFile.toPath(),
                    new File(fileName).toPath(),
                    StandardCopyOption.REPLACE_EXISTING
            );

            return true;
        } catch (IOException e) {
            System.out.println("Error saving requests.");
            return false;
        }
    }

    // Load requests from a text file
    public void loadRequests() {
        safeToSave = false;
        count = 0;
        File file = new File(fileName);
        if (!file.exists()) {
            System.out.println("No saved requests found.");
            safeToSave = true;
            return;
        }
        try {
            Scanner reader = new Scanner(file);
            int errorCount = 0;
            while (reader.hasNextLine() && count < requests.length) {
                String line = reader.nextLine();
                String[] data = line.split("\\|", -1);
                if (data.length == 6 || data.length == 5) {
                    try {
                        if (isInvalidId(data[0]) || isInvalidId(data[1]) || isInvalidId(data[2])) {
                            System.out.println("Invalid ID: " + line);
                            errorCount++;
                            continue;
                        }
                        if (searchRequest(data[0]) != -1) {
                            System.out.println("Duplicate Request ID: " + data[0]);
                            errorCount++;
                            continue;
                        }
                        int qty = Integer.parseInt(data[3]);
                        if (qty <= 0) {
                            System.out.println("Invalid quantity: " + line);
                            errorCount++;
                            continue;
                        }
                        if (!data[4].equals("Pending")
                                && !data[4].equals("Completed")
                                && !data[4].equals("Cancelled")) {
                            System.out.println("Invalid request status: " + line);
                            errorCount++;
                            continue;
                        }
                        DonationRequest request = new DonationRequest();
                        request.createRequest(
                                data[0], data[2], data[1], qty);

                        request.setStatus(data[4]);
                        if (data.length == 6) {
                            request.setAnnID(data[5]);
                        }
                        requests[count] = request;
                        count++;
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid quantity format: " + line);
                        errorCount++;
                    }
                } else {
                    System.out.println("Invalid record format: " + line);
                    errorCount++;
                }
            }

            if (reader.hasNextLine()) {
                System.out.println("Request storage capacity exceeded.");
                errorCount++;
            }

            if (reader.ioException() != null) {
                System.out.println("Error reading request file.");
                errorCount++;
            }

            reader.close();

            System.out.println("Total requests loaded: " + count);
            System.out.println("Total loading errors: " + errorCount);

            if (errorCount == 0) {
                safeToSave = true;

            } else {
                System.out.println("Warning: Some records could not be loaded.");
            }
        } catch (FileNotFoundException e) {
            System.out.println("Error loading requests.");
        }
    }

    // Generate a unique request ID
    private String generateRequestId() {
        int number = 1;
        String id = String.format("R%03d", number);
        while (searchRequest(id) != -1) {
            number++;
            id = String.format("R%03d", number);
        }
        return id;
    }

    // Check for invalid ID characters
    private boolean isInvalidId(String id) {
        return id == null || id.trim().isEmpty()
                || id.contains("|")
                || id.contains(",")
                || id.contains("\n")
                || id.contains("\r")
                || !id.equals(id.trim());
    }
    
    // Check whether a donation is associated with any request
    public boolean hasRequestsForDonation(String donationId) {
        if (!safeToSave) {
            return true;
        }
        for (int i = 0; i < count; i++) {
            if (requests[i].getDonationId().equals(donationId)) {
                return true;
            }
        }
        return false;
    }
    // Check whether a donation has any pending requests
    private boolean hasPendingRequests(String donationId) {
        for (int i = 0; i < count; i++) {
            if (requests[i].getDonationId().equals(donationId)
                    && requests[i].getStatus().equals("Pending")) {
                return true;
            }
        }
        return false;
    }

    // Automatically update donation status
    private void updateDonationStatus(FoodDonation food) {
        // EXPIRED and COMPLETED are terminal states: expired food never
        // restocks, and a fully allocated donation stays completed
        if ("EXPIRED".equals(food.getStatus())) {
            return;
        }
        if (hasPendingRequests(food.getDonationID())) {
            food.setStatus("RESERVED");
        } else if (food.getRemainingQuantity() == 0) {
            food.setStatus("COMPLETED");
        } else if (food.getRemainingQuantity() == food.getQuantity()) {
            food.setStatus("AVAILABLE");
        } else {
            food.setStatus("RESERVED");
        }
    }
    // Check donation availability, quantity and expiry
    private FoodDonation validateDonation(String donation, int qty)
            throws InvalidRequestException {
        if (donationManager == null) {
            throw new InvalidRequestException("DonationManager is not connected.");
        }
        FoodDonation food = donationManager.findDonationByID(donation);
        if (food == null) {
            throw new InvalidRequestException("Donation not found.");
        }
        if (!"AVAILABLE".equals(food.getStatus()) && !"RESERVED".equals(food.getStatus())) {
            throw new InvalidRequestException("Donation is no longer available.");
        }
        if (qty > food.getRemainingQuantity()) {
            throw new InvalidRequestException("Requested quantity exceeds available quantity.");
        }
        if (food.getExpiryDate() == null) {
            throw new InvalidRequestException("Donation expiry date is missing.");
        }
        try {
            LocalDate expiry = LocalDate.parse(food.getExpiryDate(), FoodDonation.DATE_FORMAT);
            LocalDate today = LocalDate.now();
            if (expiry.isBefore(today)) {
                throw new InvalidRequestException("Donation has expired.");
            }
        } catch (DateTimeParseException e) {
            throw new InvalidRequestException("Invalid donation expiry date.");
        }
        return food;
    }
}
