package model;

public class DonationRequest {
    
    private String requestId;
    private String recipientId;
    private String donationId;
    private int quantity;
    private String status;
    private String annID;          // community announcement this request came from (empty if none)
    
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

    public String getAnnID() {
        return annID == null ? "" : annID;
    }

    public void setAnnID(String annID) {
        this.annID = annID == null ? "" : annID;
    }

    public String getStatus() {
        return status;
    }
    
    public void setStatus(String newStatus) {
        status = newStatus;
    }
     
    public String getRequestData() {
        return requestId + "|" + donationId + "|"
                + recipientId + "|" + quantity + "|" + status
                + "|" + (annID == null ? "" : annID);
    }  
}

