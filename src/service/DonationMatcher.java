
package service;

import model.DonationRequest;
import model.FoodDonation;

public class DonationMatcher {

    // Check whether a donation is suitable for a request
    public boolean isMatch(FoodDonation donation,
                           DonationRequest request) {

        if (donation == null || request == null) {
            return false;
        }

        return donation.getDonationId().equalsIgnoreCase(
                    request.getDonationId())
                && donation.getStatus().equalsIgnoreCase("Available")
                && request.getStatus().equalsIgnoreCase("Pending")
                && donation.getQuantity() >= request.getQuantity();
    }

    // Find matching requests for a donation
    public void findMatchingRequests(
            FoodDonation donation,
            DonationRequest[] requests,
            int requestCount) {

        if (donation == null || requests == null) {
            System.out.println("Invalid information.");
            return;
        }

        boolean found = false;

        System.out.println("===== DONATION MATCHING =====");

        for (int i = 0; i < requestCount && i < requests.length; i++) {

            if (isMatch(donation, requests[i])) {

                System.out.println("Matching Request Found!");
                System.out.println("Food: " + donation.getFoodName());
                System.out.println("Donation ID: "
                        + donation.getDonationId());
                System.out.println("Request ID: "
                        + requests[i].getRequestId());
                System.out.println("Quantity Requested: "
                        + requests[i].getQuantity());
                System.out.println("Available Quantity: "
                        + donation.getQuantity());

                System.out.println("--------------------");

                found = true;
            }
        }

        if (!found) {
            System.out.println("No matching requests found.");
        }
    }

    // Find matching donations for a request
    public void findMatchingDonations(
            DonationRequest request,
            FoodDonation[] donations,
            int donationCount) {

        if (request == null || donations == null) {
            System.out.println("Invalid information.");
            return;
        }

        boolean found = false;

        System.out.println("===== AI DONATION RECOMMENDATIONS =====");

        for (int i = 0; i < donationCount && i < donations.length; i++) {

            if (isMatch(donations[i], request)) {

                System.out.println("Recommended Donation:");
                System.out.println("Food: " + donations[i].getFoodName());
                System.out.println("Donation ID: "
                        + donations[i].getDonationId());
                System.out.println("Available Quantity: "
                        + donations[i].getQuantity());
                System.out.println("Expiry Date: "
                        + donations[i].getExpiryDate());

                System.out.println("--------------------");

                found = true;
            }
        }

        if (!found) {
            System.out.println("No suitable donations available.");
        }
    }
}
