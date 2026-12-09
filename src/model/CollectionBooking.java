package model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class CollectionBooking {

    public static final String STAGE_RESERVED = "RESERVED";
    public static final String STAGE_SCHEDULED = "SCHEDULED";
    public static final String STAGE_RECEIVED = "RECEIVED";

    private String bookingID;
    private String requestID;
    private String collectionDate;   
    private String collectionTime;   
    private String location;
    private String stage;
    private String mapsUrl;          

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

    public void schedule(String date, String time) {
        this.collectionDate = date;
        this.collectionTime = time;
        this.stage = STAGE_SCHEDULED;
    }

   
    public void markReceived() {
        this.stage = STAGE_RECEIVED;
    }

    public String getStageLabel() {
        if (STAGE_SCHEDULED.equals(stage)) {
            return "Collection";
        }
        if (STAGE_RECEIVED.equals(stage)) {
            return "Received";
        }
        return "Reserved";
    }

    public boolean isMissed(int graceHours) {
        if (!STAGE_SCHEDULED.equals(stage)
                || collectionDate == null || collectionDate.isBlank()
                || collectionTime == null || collectionTime.isBlank()) {
            return false;
        }
        try {
            java.time.LocalDateTime slot = java.time.LocalDateTime.of(
                    LocalDate.parse(collectionDate,
                            DateTimeFormatter.ofPattern("dd-MM-uuuu")
                                    .withResolverStyle(java.time.format.ResolverStyle.STRICT)),
                    java.time.LocalTime.parse(collectionTime));
            return java.time.LocalDateTime.now()
                    .isAfter(slot.plusHours(graceHours));
        } catch (Exception e) {
            return false;
        }
    }

    // Free Google Maps directions URL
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
