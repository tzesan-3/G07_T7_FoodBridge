/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package service;
import model.DonationRequest;
import model.FoodDonation;
import java.io.FileWriter;
import java.io.IOException;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;
import exception.InvalidRequestException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class RequestManager {
    private DonationRequest[] requests = new DonationRequest[1000];
    private int count = 0;//to track request
    private String fileName = "requests.txt";// text file to store record
    private boolean safeToSave = false;// Prevent saving if loading is unsuccessful
    private DonationManager donationManager;
    
    public void setDonationManager(DonationManager manager) {
        donationManager = manager;
    }
    
    private boolean isInvalidId(String id) {
        return id.contains(",")
            || id.contains("\n")
            || id.contains("\r")
            || !id.equals(id.trim());
    }
    
    private FoodDonation validateDonation(String donation, int qty)
        throws InvalidRequestException {
        if (donationManager == null) {
        throw new InvalidRequestException("DonationManager is not connected.");
        }
        FoodDonation food = donationManager.findDonationByID(donation);
        if (food == null) {
        throw new InvalidRequestException("Donation not found.");
        }
        if (!"AVAILABLE".equals(food.getStatus())&& !"RESERVED".equals(food.getStatus())) {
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
        }catch (DateTimeParseException e) {
        throw new InvalidRequestException("Invalid donation expiry date.");
        }
    return food;
    }
    
    //add food request, validate also
    public void addRequest(String req, String rcpt,String donation, int qty) throws InvalidRequestException {
        if (req == null || rcpt == null || donation == null|| req.trim().isEmpty()|| rcpt.trim().isEmpty()|| donation.trim().isEmpty()) {
            throw new InvalidRequestException("ID cannot be empty.");
        } else if (isInvalidId(req)|| isInvalidId(rcpt)|| isInvalidId(donation)) {
            throw new InvalidRequestException("ID contains invalid characters.");
        }else if (qty <= 0) {
            throw new InvalidRequestException("Quantity must be greater than zero.");
        } else if (searchRequest(req) != -1) {
            throw new InvalidRequestException("Request ID already exists.");
        } else if (count >= requests.length) {
            throw new InvalidRequestException("Request storage is full.");
        } else {
            validateDonation(donation, qty);
            DonationRequest request = new DonationRequest();
            request.createRequest(req, rcpt, donation, qty);
            requests[count] = request;
            count++;
            System.out.println("Request submitted successfully.");
        }
    }

    //Display all food requests
    public void displayRequests() {
        if (count == 0) {
            System.out.println("No requests found.");
        } else {
            for (int i = 0; i < count; i++) {
                System.out.println("Request ID: " + requests[i].getRequestId());
                System.out.println("Recipient ID: " + requests[i].getRecipientId());
                System.out.println("Donation ID: " + requests[i].getDonationId());
                System.out.println("Quantity: " + requests[i].getQuantity());
                System.out.println("Status: " + requests[i].getStatus());
                System.out.println("--------------------");
            }
        }
    }

    // Search specific request
    public int searchRequest(String req) {
        for (int i = 0; i < count; i++) {
            if (requests[i].getRequestId().equals(req)) {
                return i;
            }
        }
        return -1;
    }
    
    //generate a unique address 
    public String generateRequestId() {
        int number = 1;
        String id = String.format("R%03d", number);
        while (searchRequest(id) != -1) {
            number++;
            id = String.format("R%03d", number);
        }
        return id;
    }   
    
    // approve request
    public void approveRequest(String req) throws InvalidRequestException {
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
            System.out.println("Request approved successfully.");
        }
    }
    
    //reject request
    public void rejectRequest(String req) throws InvalidRequestException {
        int index = searchRequest(req);
        if (index == -1) {
            throw new InvalidRequestException("Request not found.");
        } else if (!requests[index].getStatus().equals("Pending")) {
            throw new InvalidRequestException("Request has already been processed.");
        } else {
            requests[index].setStatus("Rejected");
            System.out.println("Request rejected successfully.");
        }
    }
    
    //save request into the txt file
    public boolean saveRequests() {
        if (!safeToSave) {
           System.out.println("Saving blocked due to unsuccessful loading.");
           return false;
        }
        File tempFile = new File(fileName + ".tmp");     
        try {
            FileWriter writer = new FileWriter(tempFile);
            try{
            for (int i = 0; i < count; i++) {
                writer.write(requests[i].getRequestData() + "\n");
            }
            }finally {
            writer.close();
            }
            Files.move(
                    tempFile.toPath(),
                    new File(fileName).toPath(),
                    StandardCopyOption.REPLACE_EXISTING
            );
            System.out.println("Requests saved successfully.");
            return true;
        } catch (IOException e) {
            System.out.println("Error saving requests.");
            return false;
        }
    }
    
    // Load requests from the txt file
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
                String[] data = line.split(",", -1);
                if (data.length == 5) {
                    try {
                        if (data[0].trim().isEmpty()|| data[1].trim().isEmpty()|| data[2].trim().isEmpty()) {
                            System.out.println("ID cannot be empty: " + line);
                            errorCount++;
                            continue;
                        }   
                        if (isInvalidId(data[0])|| isInvalidId(data[1])|| isInvalidId(data[2])) {
                            System.out.println("Invalid ID characters: " + line);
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
                        if (!data[4].equals("Pending")&& !data[4].equals("Approved")&& !data[4].equals("Rejected")) {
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
            System.out.println("Requests loaded successfully.");
        } else {
            System.out.println("Warning: Some records could not be loaded.");
        }
        } catch (FileNotFoundException e) {
        System.out.println("Error loading requests.");
        }
    }   
    
    //add request with an automatically generated request id
    public void addRequest(String rcpt, String donation,int qty) 
        throws InvalidRequestException {
        String req = generateRequestId();
        addRequest(req, rcpt, donation, qty);
        }   
    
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
    
    //display request
    public void displayRecipientRequests(String rcpt) {
        boolean found = false;
        for (int i = 0; i < count; i++) {
            if (requests[i].getRecipientId().equals(rcpt)) {
                System.out.println("Request ID: " + requests[i].getRequestId());
                System.out.println("Recipient ID: " + requests[i].getRecipientId());
                System.out.println("Donation ID: " + requests[i].getDonationId());
                System.out.println("Quantity: " + requests[i].getQuantity());
                System.out.println("Status: " + requests[i].getStatus());
                System.out.println("--------------------");

            found = true;
        }
    }
        
        if (!found) {
        System.out.println("No requests found for this recipient.");
        }
    }
    
    // get total number of requests
    public int getRequestCount() {
        return count;
    }

    // get specific request
    public DonationRequest getRequest(String req) {
        int index = searchRequest(req);
        if (index == -1) {
            return null;
        } else {
        return requests[index];
        }
    }
    
    // count requests that it belongs to a specific recipient
    public int getRecipientRequestCount(String rcpt) {
        int total = 0;
        for (int i = 0; i < count; i++) {
            if (requests[i].getRecipientId().equals(rcpt)) {
                total++;
            }
        }
        return total;
    }
    
    // get request that belongs to a specific recipient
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
}
      ///what we still need?:
      ///1.food avaibility validation= need to wait for food donation
      ///2.donation quantity deduction after approval = wait for the food donation
      ///3.GUI integration with RecipientFrame and authorized approval screen
