/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author Owner
 */
public class DonationRequest {
    private String requestId;
    private String recipientId;
    private String donationId;
    private int quantity;
    private String status;
    
     public void createRequest(String req, String rcpt, String donation, int qty) {
        requestId = req;
        recipientId = rcpt;
        donationId = donation;
        quantity = qty;
        status = "Pending";
   }
     
     public String getRequestId() {
        return requestId;
    }

    public String getRecipientId() {
        return recipientId;
    }

    public String getDonationId() {
        return donationId;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getStatus() {
        return status;
    }
    
    public void setStatus(String newStatus) {
        status = newStatus;
    }
     
    public String getRequestData() {
        return requestId + "|" + donationId + "|"
                + recipientId + "|" + quantity + "|" + status;
    }
    
}

