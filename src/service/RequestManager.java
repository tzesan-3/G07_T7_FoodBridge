/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package service;
import model.DonationRequest;
import java.io.FileWriter;
import java.io.IOException;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;
import exception.InvalidRequestException;
// import fooddonation class
// import custom exception class when exception handling is completed

/**
 *
 * @author Owner
 */
public class RequestManager {
    private DonationRequest[] requests = new DonationRequest[1000];
    private int count = 0;//to track request
    private String fileName = "requests.txt";// text file to store record

    //add food request, validate also
    public void addRequest(String req, String rcpt,String donation, int qty) throws InvalidRequestException {

        if (req.isEmpty() || rcpt.isEmpty() || donation.isEmpty()) {

            throw new InvalidRequestException("ID cannot be empty.");

        } else if (qty <= 0) {
            throw new InvalidRequestException("Quantity must be greater than zero.");
        } else if (searchRequest(req) != -1) {

            throw new InvalidRequestException("Request ID already exists.");

        } else if (count >= requests.length) {

            throw new InvalidRequestException("Request storage is full.");

        } else {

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
    //generate a unique address ( put after the load request??)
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
     public void saveRequests() {

        try {

            FileWriter writer = new FileWriter(fileName);

            for (int i = 0; i < count; i++) {

                writer.write(requests[i].getRequestData() + "\n");

            }

            writer.close();

            System.out.println("Requests saved successfully.");

        } catch (IOException e) {

            System.out.println("Error saving requests.");

        }
    }
     //load request into the txt file
     public void loadRequests() {

    File file = new File(fileName);

    if (!file.exists()) {
        System.out.println("No saved requests found.");
        return;
    }

    try {

        Scanner reader = new Scanner(file);

        count = 0;

        while (reader.hasNextLine() && count < requests.length) {

            String line = reader.nextLine();

            String[] data = line.split(",");

            if (data.length == 5) {

                try {

                    int qty = Integer.parseInt(data[3]);

                    DonationRequest request = new DonationRequest();

                    request.createRequest(data[0], data[2], data[1], qty);

                    request.setStatus(data[4]);

                    requests[count] = request;

                    count++;

                } catch (NumberFormatException e) {

                    System.out.println("Invalid quantity in saved request.");

                }
            }
        }

        reader.close();

        System.out.println("Requests loaded successfully.");

    } catch (FileNotFoundException e) {

        System.out.println("Error loading requests.");

    }
}
     //add request with an automatically generated request id
      public void addRequest(String rcpt, String donation,int qty) throws InvalidRequestException {

    String req = generateRequestId();

    addRequest(req, rcpt, donation, qty);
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
// display if not matching request is found
    if (!found) {

        System.out.println("No requests found for this recipient.");

    }
}
}
      ///what we still need?:
      ///1.food avaibility validation= need to wait for food donation
      ///2.donation quantity deduction after approval = wait for the food donation
      ///3.implement custom exception handling
      ///4.automatic saving and file manager integration
      ///5.GUI integration with RecipientFrame and authorized approval screen
