

package service;

import model.DonationRequest;

public class DonationMatcher {

    public boolean isMatch(String donationId,
                           String donationStatus,
                           DonationRequest request) {

        if (request == null || donationId == null
                || donationStatus == null) {
            return false;
        }

        return donationId.equalsIgnoreCase(request.getDonationId())
                && donationStatus.equalsIgnoreCase("Available")
                && request.getStatus().equalsIgnoreCase("Pending");
    }

    public void findMatchingRequests(
            String donationId,
            String donationStatus,
            DonationRequest[] requests,
            int requestCount) {

        boolean found = false;

        System.out.println("===== MATCHING REQUESTS =====");

        if (requests == null) {
            System.out.println("No requests available.");
            return;
        }

        for (int i = 0; i < requestCount && i < requests.length; i++) {

            if (isMatch(donationId, donationStatus, requests[i])) {

                System.out.println("Request ID: "
                        + requests[i].getRequestId());

                System.out.println("Donation ID: "
                        + requests[i].getDonationId());

                System.out.println("Quantity Requested: "
                        + requests[i].getQuantity());

                System.out.println("Status: "
                        + requests[i].getStatus());

                System.out.println("--------------------");

                found = true;
            }
        }

        if (!found) {
            System.out.println("No matching requests found.");
        }
    }
}
