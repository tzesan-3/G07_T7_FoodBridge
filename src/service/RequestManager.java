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

public class RequestManager {

    private DonationRequest[] requests = new DonationRequest[1000];
    private int count = 0;
    private String fileName = "data/requests.txt";
    private boolean safeToSave = false;
    private DonationManager donationManager;

    public void setDonationManager(DonationManager manager) {
        donationManager = manager;
    }

    public boolean hasActiveRequestsFor(String donationID) {
        for (int i = 0; i < count; i++) {
            DonationRequest r = requests[i];
            if (r != null && r.getDonationId().equals(donationID)
                    && (r.getStatus().equals("Pending") || r.getStatus().equals("Approved"))) {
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

    // Submit and save a request
    public void submitRequest(String rcpt, String donation, int qty)
            throws InvalidRequestException {
        if (!safeToSave) {
            throw new InvalidRequestException("Request storage is not ready.");
        }
        addRequest(rcpt, donation, qty);
        if (!saveRequests()) {
            count--;
            requests[count] = null;
            throw new InvalidRequestException("Unable to save request.");
        }

    }

    // Approve a pending request
    public void approveRequest(String req) throws InvalidRequestException {
        if (!safeToSave) {
            throw new InvalidRequestException("Request storage is not ready.");
        }
        int index = searchRequest(req);
        if (index == -1) {
            throw new InvalidRequestException("Request not found.");
        } else if (!requests[index].getStatus().equals("Pending")) {
            throw new InvalidRequestException("Request has already been processed.");
        } else {
            String donation = requests[index].getDonationId();
            int qty = requests[index].getQuantity();
            FoodDonation food = validateDonation(donation, qty);
            if (!food.reduceQuantity(qty)) {
                throw new InvalidRequestException("Unable to reduce donation quantity.");
            }
            requests[index].setStatus("Approved");

        }
    }

    // Reject a pending request
    public void rejectRequest(String req) 
            throws InvalidRequestException {
        if (!safeToSave) {
            throw new InvalidRequestException("Request storage is not ready.");
        }
        int index = searchRequest(req);
        if (index == -1) {
            throw new InvalidRequestException("Request not found.");
        } else if (!requests[index].getStatus().equals("Pending")) {
            throw new InvalidRequestException("Request has already been processed.");
        } else {
            requests[index].setStatus("Rejected");

        }
    }
    // Cancel a pending request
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

        
        DonationRequest cancelled = requests[index];

        
        for (int i = index; i < count - 1; i++) {
            requests[i] = requests[i + 1];
        }

        count--;
        
        requests[count] = null;

        // Save the updated requests
        if (!saveRequests()) {
            for (int i = count; i > index; i--) {
                requests[i] = requests[i - 1];
            }
            
            requests[index] = cancelled;
            count++;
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
                if (data.length == 5) {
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
                        if (!data[4].equals("Pending") && !data[4].equals("Approved") && !data[4].equals("Rejected")) {
                            System.out.println("Invalid request status: " + line);
                            errorCount++;
                            continue;
                        }
                        DonationRequest request = new DonationRequest();
                        request.createRequest(
                                data[0], data[2], data[1], qty);

                        request.setStatus(data[4]);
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
            LocalDate expiry = LocalDate.parse(food.getExpiryDate());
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
