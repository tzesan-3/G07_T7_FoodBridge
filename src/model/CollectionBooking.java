package model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/*
 * A collection booking tracks a pending request through its
 * collection stages (D4):
 *
 *   RESERVED  - request placed, quantity held, collection not scheduled
 *   SCHEDULED - recipient picked a collection date + time ("collection")
 *   RECEIVED  - recipient confirmed the food was received
 *
 * The request's general status stays Pending until RECEIVED, when the
 * request becomes Completed.
 *
 * File format (pipe-separated, 7 fields):
 *   bookingID|requestID|collectionDate|collectionTime|location|stage|mapsUrl
 * Example:
 *   B001|R001|12-12-2026|14:30|Kuala Lumpur|SCHEDULED|https://www.google.com/maps/dir/?api=1&destination=Kuala+Lumpur
 */
public class CollectionBooking {

    public static final String STAGE_RESERVED = "RESERVED";
    public static final String STAGE_SCHEDULED = "SCHEDULED";
    public static final String STAGE_RECEIVED = "RECEIVED";

    private String bookingID;
    private String requestID;
    private String collectionDate;   // "dd-MM-yyyy"
    private String collectionTime;   // "HH:mm" (free choice, calendar style)
    private String location;
    private String stage;
    private String mapsUrl;          // free Google Maps directions URL

    public CollectionBooking(String bookingID, String requestID,
                             String collectionDate, String collectionTime,
                             String location, String stage, String mapsUrl) {
        this.bookingID = bookingID;
        this.requestID = requestID;
        this.collectionDate = collectionDate;
        this.collectionTime = collectionTime;
        this.location = location;
        this.stage = stage;
        this.mapsUrl = mapsUrl;
    }

    // Create a RESERVED booking; the recipient schedules the
    // date + time afterwards
    public CollectionBooking(String bookingID, String requestID,
                             String location) {
        this(bookingID, requestID, "", "", location,
                STAGE_RESERVED, buildMapsUrl(location));
    }

    public String getBookingID() {
        return bookingID;
    }

    public String getRequestID() {
        return requestID;
    }

    public String getCollectionDate() {
        return collectionDate;
    }

    public String getCollectionTime() {
        return collectionTime;
    }

    public String getLocation() {
        return location;
    }

    public String getStage() {
        return stage;
    }

    public String getMapsUrl() {
        return mapsUrl;
    }

    // Recipient schedules the collection: free date + time choice.
    // The date cannot be after the donation's expiry date
    // (validated by CollectionManager).
    public void schedule(String date, String time) {
        this.collectionDate = date;
        this.collectionTime = time;
        this.stage = STAGE_SCHEDULED;
    }

    // Recipient confirms the food was received
    public void markReceived() {
        this.stage = STAGE_RECEIVED;
    }

    // Stage label for display: RESERVED -> "Reserved",
    // SCHEDULED -> "Collection", RECEIVED -> "Received"
    public String getStageLabel() {
        if (STAGE_SCHEDULED.equals(stage)) {
            return "Collection";
        }
        if (STAGE_RECEIVED.equals(stage)) {
            return "Received";
        }
        return "Reserved";
    }

    // Free Google Maps directions URL (no API key needed)
    public static String buildMapsUrl(String destination) {
        if (destination == null || destination.isBlank()) {
            return "";
        }
        String encoded = destination.trim()
                .replace(" ", "+")
                .replace("|", "%7C");
        return "https://www.google.com/maps/dir/?api=1&destination=" + encoded;
    }

    public String toFileString() {
        return bookingID + "|" + requestID + "|" + collectionDate + "|"
                + collectionTime + "|" + location + "|" + stage + "|" + mapsUrl;
    }

    @Override
    public String toString() {
        return requestID + " " + getStageLabel()
                + (collectionDate.isEmpty() ? "" : " on " + collectionDate
                        + " " + collectionTime)
                + " at " + location;
    }
}
