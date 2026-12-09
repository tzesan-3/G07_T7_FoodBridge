package webserver;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Base64;

import model.User;
import model.Donor;
import model.FoodDonation;
import model.DonationRequest;
import model.CollectionBooking;
import model.FoodAnnouncement;
import model.Feedback;
import model.Notification;

import service.UserManager;
import exception.InvalidDonationException;
import exception.InvalidRequestException;
import service.AdminManager;
import service.DonationManager;
import service.RequestManager;
import service.NotificationManager;
import service.FeedbackManager;
import service.AnnouncementManager;
import service.AdminStatsManager;
import service.DonorStatsManager;
import service.RecipientStatsManager;
import service.GeminiService;
import service.CollectionManager;
import service.DonationMatcher;
import service.FoodImageService;

/**
 * All /api/ endpoints. This layer ONLY translates JSON to manager calls
 * and manager results back to JSON â€” every business rule stays in the
 * existing backend services (course requirement).
 *
 * Error convention: any IllegalArgumentException /
 * InvalidDonationException / InvalidRequestException is returned to the
 * frontend as {"error": "message"} with HTTP 400.
 */
public class ApiHandler implements HttpHandler {

    private final UserManager userManager;
    private final AdminManager adminManager;
    private final DonationManager donationManager;
    private final RequestManager requestManager;
    private final NotificationManager notificationManager;
    private final FeedbackManager feedbackManager;
    private final AnnouncementManager announcementManager;
    private final AdminStatsManager adminStats;
    private final DonorStatsManager donorStats;
    private final RecipientStatsManager recipientStats;
    private final GeminiService geminiService;
    private final CollectionManager collectionManager;
    private final FoodImageService imageService;
    private final File dataRoot;

    public ApiHandler(service.UserManager userManager,
                      service.AdminManager adminManager,
                      service.DonationManager donationManager,
                      service.RequestManager requestManager,
                      service.NotificationManager notificationManager,
                      service.FeedbackManager feedbackManager,
                      service.AnnouncementManager announcementManager,
                      service.AdminStatsManager adminStats,
                      service.DonorStatsManager donorStats,
                      service.RecipientStatsManager recipientStats,
                      service.GeminiService geminiService,
                      service.CollectionManager collectionManager,
                      service.FoodImageService imageService,
                      File dataRoot) {
        this.userManager = userManager;
        this.adminManager = adminManager;
        this.donationManager = donationManager;
        this.requestManager = requestManager;
        this.notificationManager = notificationManager;
        this.feedbackManager = feedbackManager;
        this.announcementManager = announcementManager;
        this.adminStats = adminStats;
        this.donorStats = donorStats;
        this.recipientStats = recipientStats;
        this.geminiService = geminiService;
        this.collectionManager = collectionManager;
        this.imageService = imageService;
        this.dataRoot = dataRoot;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        try {
            // OPTIONS preflight from the browser (CORS) â€” answer and stop.
            if (method.equals("OPTIONS")) {
                addCors(ex);
                ex.sendResponseHeaders(204, -1);
                return;
            }
            addCors(ex);

            String route = method + " " + path;
            if (route.equals("GET /api/health")) {
                Http.ok(ex, Json.object(new String[][]{{"status", Json.str("ok")}}));
            } else if (route.equals("GET /api/ai/status")) {
                Http.ok(ex, Json.object(new String[][]{
                        {"configured", geminiService.isConfigured() ? "true" : "false"},
                        {"lastError", Json.str(geminiService.getLastError())},
                        {"serpConfigured", imageService.isSerpConfigured() ? "true" : "false"}}));
            } else if (route.equals("POST /api/login")) {
                login(ex);
            } else if (route.equals("POST /api/register")) {
                register(ex);
            } else if (route.equals("POST /api/password-reset-request")) {
                passwordResetRequest(ex);
            } else if (route.equals("GET /api/profile")) {
                getProfile(ex);
            } else if (route.equals("POST /api/profile")) {
                saveProfile(ex);
            } else if (route.equals("POST /api/profile-photo")) {
                uploadProfilePhoto(ex);
            } else if (route.equals("GET /api/donations")) {
                listDonations(ex);
            } else if (route.equals("POST /api/donations")) {
                addDonation(ex);
            } else if (route.equals("POST /api/donations/update")) {
                updateDonation(ex);
            } else if (route.equals("POST /api/donations/remove")) {
                removeDonation(ex);
            } else if (route.equals("GET /api/requests")) {
                listRequests(ex);
            } else if (route.equals("POST /api/requests")) {
                submitRequest(ex);
            } else if (route.equals("POST /api/requests/cancel")) {
                cancelRequest(ex);
            } else if (route.equals("POST /api/requests/complete")) {
                completeRequest(ex);
            } else if (route.equals("GET /api/collections")) {
                listCollections(ex);
            } else if (route.equals("POST /api/collections/schedule")) {
                scheduleCollection(ex);
            } else if (route.equals("POST /api/collections/confirm")) {
                confirmCollection(ex);
            } else if (route.equals("GET /api/community")) {
                listCommunity(ex);
            } else if (route.equals("POST /api/community")) {
                postAnnouncement(ex);
            } else if (route.equals("POST /api/community/close")) {
                closeCommunity(ex);
            } else if (route.equals("POST /api/community/respond")) {
                respondCommunity(ex);
            } else if (route.equals("GET /api/feedback")) {
                listFeedback(ex);
            } else if (route.equals("POST /api/feedback")) {
                submitFeedback(ex);
            } else if (route.equals("POST /api/feedback/review")) {
                reviewFeedback(ex);
            } else if (route.equals("GET /api/notifications")) {
                listNotifications(ex);
            } else if (route.equals("POST /api/notifications/read")) {
                markNotificationsRead(ex);
            } else if (route.equals("GET /api/admin/stats")) {
                adminStats(ex);
            } else if (route.equals("GET /api/admin/users")) {
                adminUsers(ex);
            } else if (route.equals("POST /api/admin/reset-password")) {
                adminResetPassword(ex);
            } else if (route.equals("GET /api/admin/activity")) {
                adminActivity(ex);
            } else if (route.equals("POST /api/ai/chat")) {
                aiChat(ex);
            } else if (route.equals("POST /api/match")) {
                matchDonations(ex);
            } else if (route.equals("GET /api/ai/impact")) {
                Http.ok(ex, Json.object(new String[][]{
                        {"summary", Json.str(geminiService.getImpactSummary(statsTextFor(null)))},
                        {"live", geminiService.isConfigured() ? "true" : "false"}}));
            } else if (route.equals("GET /api/ai/impact-summary")) {
                Http.ok(ex, Json.object(new String[][]{
                        {"summary", Json.str(geminiService.getImpactSummary(adminStats.getSummaryText()))},
                        {"live", Json.str(String.valueOf(geminiService.isConfigured()))}}));
            } else if (route.equals("GET /api/ai/expiry")) {
                Http.ok(ex, Json.object(new String[][]{
                        {"analysis", Json.str(geminiService.getExpiryAnalysis(expirySummaryText()))},
                        {"live", geminiService.isConfigured() ? "true" : "false"}}));
            } else if (route.equals("GET /api/ai/expiry-analysis")) {
                Http.ok(ex, Json.object(new String[][]{
                        {"analysis", Json.str(geminiService.getExpiryAnalysis(expirySummaryText()))},
                        {"live", Json.str(String.valueOf(geminiService.isConfigured()))}}));
            } else if (route.equals("GET /api/photo")) {
                findPhoto(ex);
            } else if (route.equals("GET /api/donor/stats")) {
                donorStats(ex);
            } else if (route.equals("GET /api/recipient/stats")) {
                recipientStats(ex);
            } else {
                Http.sendError(ex, 404, "Unknown endpoint: " + route);
            }
        } catch (IllegalArgumentException e) {
            Http.sendError(ex, 400, e.getMessage());
        } catch (InvalidDonationException e) {
            Http.sendError(ex, 400, e.getMessage());
        } catch (InvalidRequestException e) {
            Http.sendError(ex, 400, e.getMessage());
        } catch (Exception e) {
            Http.sendError(ex, 500, "Server error: " + e.getMessage());
        }
    }

    private static void addCors(HttpExchange ex) {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    // ============================ Auth ============================

    private void login(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String email = body.getString("email", "");
        String password = body.getString("password", "");
        String role = body.getString("role");

        // Admin login first, exactly like LoginFrame does.
        User admin = adminManager.loginAdmin(email, password);
        if (admin != null) {
            Http.ok(ex, userJson(admin));
            return;
        }
        if (role != null && !role.isBlank() && !role.equalsIgnoreCase("Admin")) {
            User user = userManager.loginUserAs(email, password, role);
            if (user == null) {
                Http.sendError(ex, 401, "Invalid email, password or role.");
                return;
            }
            Http.ok(ex, userJson(user));
            return;
        }
        User[] accounts = userManager.loginUser(email, password);
        if (accounts.length == 0) {
            Http.sendError(ex, 401, "Invalid email or password.");
            return;
        }
        if (accounts.length == 1) {
            Http.ok(ex, userJson(accounts[0]));
            return;
        }
        // Dual-role account: offer both roles back to the screen.
        String[] arr = new String[accounts.length];
        for (int i = 0; i < accounts.length; i++) {
            arr[i] = userJson(accounts[i]);
        }
        Http.ok(ex, Json.object(new String[][]{
                {"chooseRole", "true"},
                {"accounts", Json.array(arr)}}));
    }

    private void register(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        boolean ok = userManager.registerUser(
                body.getString("name", ""),
                body.getString("email", ""),
                body.getString("password", ""),
                body.getString("role", ""),
                body.getString("donorType"));
        if (!ok) {
            Http.sendError(ex, 400,
                    "Registration failed. Check the details (email may already "
                            + "be registered with that role).");
            return;
        }
        User user = userManager.loginUserAs(body.getString("email", ""),
                body.getString("password", ""), body.getString("role", ""));
        if (user == null) {
            Http.sendError(ex, 500, "Registered but could not sign you in.");
            return;
        }
        // Optional profile details collected at registration
        String phone = body.getString("phone");
        String area = body.getString("area");
        String about = body.getString("about");
        if ((phone != null && !phone.isBlank())
                || (area != null && !area.isBlank())
                || (about != null && !about.isBlank())) {
            userManager.updateProfile(user.getUserID(),
                    phone == null ? "" : phone,
                    area == null ? "" : area,
                    about == null ? "" : about,
                    null);
        }
        Http.ok(ex, userJson(user));
    }

    private void passwordResetRequest(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String email = body.getString("email", "");
        String role = body.getString("role", "");
        if (email.isBlank()) {
            Http.sendError(ex, 400, "Email is required.");
            return;
        }
        Http.ok(ex, Json.object(new String[][]{
                {"message", Json.str("Reset request recorded. Contact the "
                        + "administrator at admin@foodbridge.com to finish "
                        + "the reset (email: " + email + ", role: " + role + ").")}}));
    }

    private void getProfile(HttpExchange ex) throws Exception {
        String userId = Http.query(ex, "userID");
        if (userId == null || userId.isBlank()) {
            Http.sendError(ex, 400, "userID is required.");
            return;
        }
        User user = findUser(userId);
        if (user == null) {
            Http.sendError(ex, 404, "User not found.");
            return;
        }
        Http.ok(ex, userJson(user));
    }

    private void saveProfile(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String userId = body.getString("userID", "");
        User user = findUser(userId);
        if (user == null) {
            Http.sendError(ex, 404, "User not found.");
            return;
        }
        boolean ok = userManager.updateProfile(userId,
                body.getString("phone", ""),
                body.getString("area", ""),
                body.getString("about", ""),
                user.getProfilePic() == null ? "" : user.getProfilePic());
        if (!ok) {
            Http.sendError(ex, 400, "Could not save the profile.");
            return;
        }
        // name/email changes are not supported by the backend file format
        // for existing accounts; only phone/area/about/pic are editable.
        Http.ok(ex, userJson(findUser(userId)));
    }

    private void uploadProfilePhoto(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String userId = body.getString("userID", "");
        String photo = body.getString("photo");
        if (photo == null || !photo.startsWith("data:image/")) {
            Http.sendError(ex, 400, "A base64 data URL photo is required.");
            return;
        }
        File temp = base64ToTempFile(photo, userId + "_profile");
        try {
            // The built-in admin (A001) is not stored in users.txt, so
            // handle the profile picture through AdminManager instead.
            if (adminManager.getAdmin() != null
                    && userId.equals(adminManager.getAdmin().getUserID())) {
                String path = adminManager.uploadProfilePicture(temp);
                Http.ok(ex, Json.object(new String[][]{
                        {"photoPath", Json.str("/" + path)}}));
                return;
            }
            String path = userManager.uploadProfilePicture(userId, temp);
            Http.ok(ex, Json.object(new String[][]{
                    {"photoPath", Json.str("/" + path)}}));
        } finally {
            temp.delete();
        }
    }

    // ============================ Donations ============================

    private void listDonations(HttpExchange ex) throws Exception {
        String scope = Http.query(ex, "scope");
        String donorId = Http.query(ex, "donorID");
        String q = Http.query(ex, "q");
        String category = Http.query(ex, "category");
        String expiryBy = Http.query(ex, "expiryBy");

        FoodDonation[] list;
        if ("mine".equals(scope) && donorId != null) {
            list = donationManager.getDonationsByDonor(donorId);
        } else if (q != null && !q.isBlank()) {
            list = donationManager.searchDonations(q, true);
        } else if (category != null && !category.isBlank()
                && !category.equalsIgnoreCase("All")) {
            list = donationManager.getDonationsByCategory(category);
        } else if ("available".equals(scope)) {
            list = donationManager.getAvailableDonations();
        } else {
            list = donationManager.getAllDonations();
        }
        if (expiryBy != null && !expiryBy.isBlank()) {
            list = donationManager.getDonationsExpiringBy(
                    Http.toBackendDate(expiryBy));
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(donationJson(list[i]));
        }
        Http.ok(ex, Json.array(sb.toString()));
    }

    private void addDonation(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String donorId = body.getString("donorID", "");
        String photo = body.getString("photo");
        String photoUrl = body.getString("photoUrl");
        File photoFile = null;
        try {
            if (photo != null && !photo.isBlank() && photo.startsWith("data:image/")) {
                photoFile = base64ToTempFile(photo,
                        donorId + "_donation");
            }
            FoodDonation donation = donationManager.addDonation(
                    donorId,
                    body.getString("foodName", ""),
                    body.getString("category", ""),
                    body.getInt("quantity", 0),
                    Http.toBackendDate(body.getString("expiry", "")),
                    body.getString("location", ""),
                    body.getString("description", ""),
                    photoFile);
            // Keep the reference photo found by the image search (URL or
            // bundled category image) so it still shows after publishing.
            if (photoFile == null && photoUrl != null && !photoUrl.isBlank()) {
                donation.setPhotoPath(photoUrl);
                donationManager.saveDonations();
            }
            Http.ok(ex, donationJson(donation));
        } finally {
            if (photoFile != null) {
                photoFile.delete();
            }
        }
    }

    // ============================ Requests ============================

    // POST /api/donations/update â€” edit a donor's own listing
    private void updateDonation(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String donationId = body.getString("donationID", "");
        String donorId = body.getString("donorID", "");
        FoodDonation d = donationManager.findDonationByID(donationId);
        if (d == null || !d.getDonorID().equals(donorId)) {
            Http.sendError(ex, 403, "This donation is not yours.");
            return;
        }
        if (requestManager.hasActiveRequestsFor(donationId)) {
            Http.sendError(ex, 400,
                    "This donation has pending requests. Wait for them to be completed or cancelled before editing.");
            return;
        }
        String name = body.getString("foodName", "").trim();
        String expiry = Http.toBackendDate(body.getString("expiry", ""));
        String location = body.getString("location", "").trim();
        if (name.isBlank() || location.isBlank()) {
            Http.sendError(ex, 400,
                    "Food name and location cannot be empty.");
            return;
        }
        d.setFoodName(name);
        d.setExpiryDate(expiry);
        d.setLocation(location);
        if ("EXPIRED".equals(d.getStatus())) {
            d.setStatus("AVAILABLE");
        }
        donationManager.saveDonations();
        if (notificationManager != null) {
            notificationManager.notify("admin", Notification.NEW_REQUEST,
                    "Donor " + donorId + " updated donation " + name
                            + " (" + donationId + ").");
        }
        Http.ok(ex, donationJson(d));
    }

    // POST /api/donations/remove â€” delete a donor's own listing
    private void removeDonation(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String donationId = body.getString("donationID", "");
        String donorId = body.getString("donorID", "");
        FoodDonation d = donationManager.findDonationByID(donationId);
        if (d == null || !d.getDonorID().equals(donorId)) {
            Http.sendError(ex, 403, "This donation is not yours.");
            return;
        }
        if (requestManager.hasActiveRequestsFor(donationId)) {
            Http.sendError(ex, 400,
                    "Cannot remove a donation with active requests.");
            return;
        }
        if (!donationManager.removeDonation(donationId)) {
            Http.sendError(ex, 400,
                    "This donation could not be removed.");
            return;
        }
        Http.ok(ex, Json.object(new String[][]{
                {"removed", Json.str(donationId)}}));
    }

    // ============================ Requests ============================

    private void listRequests(HttpExchange ex) throws Exception {
        String recipientId = Http.query(ex, "recipientID");
        String status = Http.query(ex, "status");
        DonationRequest[] list;
        if (recipientId != null && !recipientId.isBlank()) {
            list = requestManager.getRecipientRequests(recipientId);
        } else {
            list = requestManager.getAllRequests();
        }
        StringBuilder sb = new StringBuilder();
        int written = 0;
        for (int i = 0; i < list.length; i++) {
            if (status != null && !status.isBlank()
                    && !list[i].getStatus().equalsIgnoreCase(status)) {
                continue;
            }
            if (written > 0) {
                sb.append(',');
            }
            sb.append(requestJson(list[i]));
            written++;
        }
        Http.ok(ex, Json.array(sb.toString()));
    }

    private void submitRequest(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        requestManager.submitRequest(
                body.getString("recipientID", ""),
                body.getString("donationID", ""),
                body.getInt("qty", 0),
                body.getString("annID", ""));
        DonationRequest created = requestManager.getAllRequests()[
                requestManager.getRequestCount() - 1];
        Http.ok(ex, requestJson(created));
    }

    private void cancelRequest(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String reqId = body.getString("requestID", "");
        // If the request came from a community announcement, give the
        // offered units back before cancelling.
        DonationRequest linked = requestManager.getRequest(reqId);
        String annId = linked != null ? linked.getAnnID() : "";
        if (annId != null && !annId.isBlank()) {
            announcementManager.reverseDonation(annId, linked.getQuantity());
        }
        requestManager.cancelRequest(reqId,
                body.getString("recipientID", ""));
        Http.ok(ex, requestJson(requestManager.getRequest(reqId)));
    }

    private void completeRequest(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        requestManager.completeRequest(body.getString("requestID", ""),
                body.getString("recipientID", ""));
        Http.ok(ex, requestJson(requestManager.getRequest(
                body.getString("requestID", ""))));
    }

    // ============================ Collections ============================

    private void listCollections(HttpExchange ex) throws Exception {
        String recipientId = Http.query(ex, "recipientID");
        String donorId = Http.query(ex, "donorID");
        String[][] rows = collectionManager.getCollectionRows(donorId, recipientId);
        StringBuilder sb = new StringBuilder();
        int written = 0;
        for (int i = 0; i < rows.length; i++) {
            String[] r = rows[i];
            if (r == null || r[0] == null) {
                continue;
            }
            if (written > 0) {
                sb.append(',');
            }
            sb.append(Json.object(new String[][]{
                    {"bookingID", Json.str(r[0])},
                    {"requestID", Json.str(r[1])},
                    {"foodName", Json.str(r[2])},
                    {"qty", Json.num(parseCount(r[3]))},
                    {"donorID", Json.str(r[4])},
                    {"donorName", Json.str(r[5])},
                    {"recipientID", Json.str(r[6])},
                    {"recipientName", Json.str(r[7])},
                    {"date", Json.str(r[8])},
                    {"time", Json.str(r[9])},
                    {"location", Json.str(r[10])},
                    {"stage", Json.str(r[11])},
                    {"mapsUrl", Json.str(r[12])}}));
            written++;
        }
        Http.ok(ex, Json.array(sb.toString()));
    }

    private void scheduleCollection(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        collectionManager.scheduleCollection(
                body.getString("requestID", ""),
                body.getString("recipientID", ""),
                Http.toBackendDate(body.getString("date", "")),
                body.getString("time", ""));
        Http.ok(ex, bookingJson(collectionManager.getBookingByRequest(
                body.getString("requestID", ""))));
    }

    private void confirmCollection(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        collectionManager.confirmReceived(body.getString("requestID", ""),
                body.getString("recipientID", ""));
        Http.ok(ex, requestJson(requestManager.getRequest(
                body.getString("requestID", ""))));
    }

    // ============================ Community ============================

    private void listCommunity(HttpExchange ex) throws Exception {
        String recipientId = Http.query(ex, "recipientID");
        FoodAnnouncement[] list;
        if (recipientId != null && !recipientId.isBlank()) {
            list = announcementManager.getAnnouncementsByRecipient(recipientId);
        } else {
            list = announcementManager.getOpenAnnouncements();
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(announcementJson(list[i]));
        }
        Http.ok(ex, Json.array(sb.toString()));
    }

    private void postAnnouncement(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        FoodAnnouncement ann = announcementManager.postAnnouncement(
                body.getString("recipientID", ""),
                body.getString("foodName", ""),
                body.getString("category", ""),
                body.getInt("qtyNeeded", 0),
                body.getString("area", ""),
                body.getString("notes", ""));
        // Attach an AI-searched reference photo for the requested food.
        String photo = imageService.getEnhancedImageFor(
                ann.getFoodName(), ann.getCategory());
        if (photo != null && !photo.isBlank()) {
            ann.setPhotoPath(photo);
            announcementManager.saveAnnouncements();
        }
        Http.ok(ex, announcementJson(ann));
    }

    private void respondCommunity(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String annId = body.getString("annID", "");
        String donorId = body.getString("donorID", "");
        String donationId = body.getString("donationID", "");
        int qty = body.getInt("qty", 0);
        announcementManager.validateDonationIntent(annId, donorId);
        FoodAnnouncement ann = announcementManager.findAnnouncementByID(annId);
        boolean ok = announcementManager.respondWithDonation(
                annId, donorId, donationId, qty);
        if (!ok) {
            Http.sendError(ex, 400, "Could not apply the donation to the request.");
            return;
        }
        // Create a Pending request on behalf of the requester so the
        // donation appears in their My Requests with collection status
        // (bug fix: community fulfilment used to skip My Requests).
        if (ann != null && !ann.getRecipientID().isBlank()) {
            try {
                requestManager.submitRequest(ann.getRecipientID(),
                        donationId, qty, annId);
            } catch (Exception e) {
                System.out.println("Community request creation failed: "
                        + e.getMessage());
            }
        }
        Http.ok(ex, announcementJson(announcementManager.findAnnouncementByID(annId)));
    }

    private void closeCommunity(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String annId = body.getString("annID", "");
        String recipientId = body.getString("recipientID", "");
        boolean ok = announcementManager.closeAnnouncement(annId, recipientId);
        if (!ok) {
            Http.sendError(ex, 400, "Could not close this request.");
            return;
        }
        Http.ok(ex, announcementJson(announcementManager.findAnnouncementByID(annId)));
    }

    // ============================ Feedback ============================

    private void listFeedback(HttpExchange ex) throws Exception {
        String userId = Http.query(ex, "userID");
        boolean unreviewedOnly = "true".equals(Http.query(ex, "unreviewed"));
        Feedback[] list = unreviewedOnly
                ? feedbackManager.getUnreviewedFeedback()
                : (userId != null && !userId.isBlank()
                        ? feedbackManager.getFeedbackByUser(userId)
                        : feedbackManager.getAllFeedback());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(feedbackJson(list[i]));
        }
        Http.ok(ex, Json.array(sb.toString()));
    }

    private void submitFeedback(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        Feedback fb = feedbackManager.submitFeedback(
                body.getString("userID", ""),
                body.getInt("rating", 0),
                body.getString("comment", ""),
                body.getString("category"));
        Http.ok(ex, feedbackJson(fb));
    }

    private void reviewFeedback(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        boolean ok = feedbackManager.markReviewed(body.getString("fbID", ""));
        if (!ok) {
            Http.sendError(ex, 400, "Feedback not found.");
            return;
        }
        Http.ok(ex, Json.object(new String[][]{{"reviewed", "true"}}));
    }

    // ============================ Notifications ============================

    private void listNotifications(HttpExchange ex) throws Exception {
        String userId = Http.query(ex, "userID");
        if (userId == null || userId.isBlank()) {
            Http.sendError(ex, 400, "userID is required.");
            return;
        }
        // Admin accounts see every notification (activity for the whole
        // platform), everyone else sees only their own.
        User adminUser = findUser(userId);
        boolean isAdmin = (adminUser != null
                && "Admin".equalsIgnoreCase(adminUser.getRole()))
                || (adminManager.getAdmin() != null
                && userId.equals(adminManager.getAdmin().getUserID()));
        String filter = Http.query(ex, "filter");
        Notification[] list;
        if (isAdmin) {
            Notification[] recent = notificationManager.getRecentActivity(Integer.MAX_VALUE);
            list = recent;
            if (filter != null && "Unread".equalsIgnoreCase(filter)) {
                Notification[] unreadOnly = new Notification[recent.length];
                int n = 0;
                for (int i = 0; i < recent.length; i++) {
                    if (recent[i] != null && !recent[i].isRead()) {
                        unreadOnly[n++] = recent[i];
                    }
                }
                list = java.util.Arrays.copyOf(unreadOnly, n);
            }
        } else {
            list = (filter != null && !filter.isBlank())
                    ? notificationManager.getNotifications(userId, filter)
                    : notificationManager.getNotifications(userId);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(notificationJson(list[i]));
        }
        Http.ok(ex, Json.object(new String[][]{
                {"unread", Json.num(notificationManager.getUnreadCount(userId))},
                {"items", Json.array(sb.toString())}}));
    }

    private void markNotificationsRead(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        if (body.has("all") && "true".equals(String.valueOf(body.get("all")))) {
            notificationManager.markAllRead(body.getString("userID", ""));
        } else {
            notificationManager.markOneRead(body.getString("notifID", ""));
        }
        Http.ok(ex, Json.object(new String[][]{{"read", "true"}}));
    }

    // ============================ Admin ============================

    private void adminStats(HttpExchange ex) throws Exception {
        int[] inv = adminStats.getInventoryQuantities();
        int[] urgency = adminStats.getExpiryUrgencyCounts();
        int[] users = adminStats.getUserCounts();
        Http.ok(ex, Json.object(new String[][]{
                {"donations", Json.object(new String[][]{
                        {"AVAILABLE", Json.num(adminStats.countDonationsByStatus("AVAILABLE"))},
                        {"RESERVED", Json.num(adminStats.countDonationsByStatus("RESERVED"))},
                        {"COMPLETED", Json.num(adminStats.countDonationsByStatus("COMPLETED"))},
                        {"EXPIRED", Json.num(adminStats.countDonationsByStatus("EXPIRED"))}})},
                {"totalUnits", Json.num(inv != null && inv.length > 0 ? inv[0] : 0)},
                {"requests", Json.object(new String[][]{
                        {"Pending", Json.num(adminStats.countRequestsByStatus("Pending"))},
                        {"Completed", Json.num(adminStats.countRequestsByStatus("Completed"))},
                        {"Cancelled", Json.num(adminStats.countRequestsByStatus("Cancelled"))},
                        {"total", Json.num(adminStats.getTotalRequests())}})},
                {"users", Json.object(new String[][]{
                        {"Donor", Json.num(users != null && users.length > 0 ? users[0] : 0)},
                        {"Recipient", Json.num(users != null && users.length > 1 ? users[1] : 0)}})},
                {"collectedUnits", Json.num(adminStats.getTotalCollectedUnits())},
                {"expiryUrgency", Json.object(new String[][]{
                        {"expired", Json.num(urgency != null && urgency.length > 0 ? urgency[0] : 0)},
                        {"today", Json.num(urgency != null && urgency.length > 1 ? urgency[1] : 0)},
                        {"threeDays", Json.num(urgency != null && urgency.length > 2 ? urgency[2] : 0)}})},
                {"summary", Json.str(adminStats.getSummaryText())}}));
    }

    private void adminUsers(HttpExchange ex) throws Exception {
        String q = Http.query(ex, "q");
        String[][] rows = (q != null && !q.isBlank())
                ? userManager.searchUserRows(q)
                : userManager.getPublicUserRows();
        StringBuilder sb = new StringBuilder();
        int written = 0;
        for (int i = 0; i < rows.length; i++) {
            String[] r = rows[i];
            if (r == null || r[0] == null) {
                continue;
            }
            if (written > 0) {
                sb.append(',');
            }
            // searchUserRows adds activity counts, getPublicUserRows does not
            boolean hasCounts = r.length >= 10;
            sb.append(Json.object(new String[][]{
                    {"userID", Json.str(r[0])},
                    {"name", Json.str(r[1])},
                    {"email", Json.str(r[2])},
                    {"role", Json.str(r[3])},
                    {"phone", r.length > 4 ? Json.str(r[4]) : "\"\""},
                    {"area", r.length > 5 ? Json.str(r[5]) : "\"\""},
                    {"photoPath", Json.str(prefixPhoto(r.length > 6 ? r[6] : null))},
                    {"donations", hasCounts ? Json.num(parseCount(r[7])) : "0"},
                    {"requests", hasCounts ? Json.num(parseCount(r[8])) : "0"},
                    {"completed", hasCounts ? Json.num(parseCount(r[9])) : "0"}}));
            written++;
        }
        Http.ok(ex, Json.array(sb.toString()));
    }

    private void adminResetPassword(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        boolean ok = userManager.resetPassword(body.getString("userID", ""),
                body.getString("password", ""));
        if (!ok) {
            Http.sendError(ex, 400,
                    "Could not reset the password (check the new password).");
            return;
        }
        Http.ok(ex, Json.object(new String[][]{{"reset", "true"}}));
    }

    private void adminActivity(HttpExchange ex) throws Exception {
        Notification[] recent = notificationManager.getRecentActivity(30);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < recent.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(notificationJson(recent[i]));
        }
        Http.ok(ex, Json.array(sb.toString()));
    }

    // ============================ AI ============================

    private void aiChat(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String question = body.getString("question", "");
        if (question.isBlank()) {
            Http.sendError(ex, 400, "A question is required.");
            return;
        }
        String userId = body.getString("userID");
        String statsText = statsTextFor(userId);
        String answer = geminiService.chat(question, statsText);
        Http.ok(ex, Json.object(new String[][]{
                {"answer", Json.str(answer)},
                {"live", geminiService.isConfigured() ? "true" : "false"}}));
    }

    // ============================ AI matcher ============================

    /**
     * POST /api/match â€” rule-based donation matching (the AI feature,
     * 100-point scoring: category 30 + quantity 25 + location 20 + expiry 25).
     */
    private void matchDonations(HttpExchange ex) throws Exception {
        Json.JsonObj body = Http.readJson(ex);
        String category = body.getString("category", "");
        int quantity = body.getInt("quantity", 0);
        String location = body.getString("location", "");
        if (category.isBlank() || location.isBlank() || quantity <= 0) {
            Http.sendError(ex, 400,
                    "Category, a positive quantity and a location are required.");
            return;
        }
        DonationMatcher matcher = new DonationMatcher();
        DonationMatcher.MatchResult[] matches = matcher.findMatches(
                donationManager, category, quantity, location);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < matches.length; i++) {
            DonationMatcher.MatchResult m = matches[i];
            if (i > 0) {
                sb.append(',');
            }
            sb.append(Json.object(new String[][]{
                    {"donationID", Json.str(m.getDonationID())},
                    {"foodName", Json.str(m.getFoodName())},
                    {"category", Json.str(m.getCategory())},
                    {"quantityAvailable", Json.num(m.getQuantityAvailable())},
                    {"quantityRequested", Json.num(m.getQuantityRequested())},
                    {"location", Json.str(m.getLocation())},
                    {"expiryDate", Json.str(m.getExpiryDate())},
                    {"score", Json.num(m.getScore())},
                    {"explanation", Json.str(m.getExplanation())}}));
        }
        Http.ok(ex, Json.array(sb.toString()));
    }

    /**
     * Builds the platform stats text handed to GeminiService.
     * With a userID, the text describes that user's own activity
     * (donations for donors, requests for recipients); otherwise
     * the admin-wide summary.
     */
    private String statsTextFor(String userId) {
        if (userId == null || userId.isBlank() || "admin".equals(userId)) {
            return adminStats.getSummaryText();
        }
        User user = findUser(userId);
        if (user == null) {
            return adminStats.getSummaryText();
        }
        String role = user.getRole();
        if ("Donor".equalsIgnoreCase(role)) {
            int[] qty = donorStats.getMyQuantities(userId);
            return "YOUR DONOR SUMMARY\nDonations listed: "
                    + donorStats.countMyDonations(userId)
                    + " (available " + donorStats.countMyDonationsByStatus(userId, "AVAILABLE")
                    + ", reserved " + donorStats.countMyDonationsByStatus(userId, "RESERVED")
                    + ", completed " + donorStats.countMyDonationsByStatus(userId, "COMPLETED")
                    + ", expired " + donorStats.countMyDonationsByStatus(userId, "EXPIRED") + ")"
                    + "\nUnits listed: " + (qty != null && qty.length > 0 ? qty[0] : 0)
                    + ", still available: " + (qty != null && qty.length > 1 ? qty[1] : 0)
                    + "\nRequests received: " + donationStatsRequestsReceived(userId)
                    + "\nCommunity requests open: "
                    + donorStats.getOpenCommunityRequests().length
                    + "\nMy donation items (name | category | status | expiry date | units left): "
                    + myDonationItems(userId);
        }
        if ("Recipient".equalsIgnoreCase(role)) {
            int[] counts = recipientStats.getMyRequestCounts(userId);
            return "YOUR RECIPIENT SUMMARY\nRequests made: "
                    + recipientStats.countMyRequests(userId)
                    + " (pending " + (counts != null && counts.length > 0 ? counts[0] : 0)
                    + ", completed " + (counts != null && counts.length > 1 ? counts[1] : 0)
                    + ", cancelled " + (counts != null && counts.length > 2 ? counts[2] : 0) + ")"
                    + "\nUnits received: " + recipientStats.getUnitsReceived(userId)
                    + "\nAvailable food right now: "
                    + donationManager.getAvailableDonations().length + " donations"
                    + "\nMy requests (food | status | qty | collection date/time): "
                    + myRequestItems(userId);
        }
        return adminStats.getSummaryText();
    }

    /** One line per donation of this donor, for the AI chat context. */
    private String myDonationItems(String donorId) {
        FoodDonation[] list = donationManager.getDonationsByDonor(donorId);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.length; i++) {
            if (list[i] == null) {
                continue;
            }
            sb.append("\n- ").append(list[i].getFoodName())
                    .append(" | ").append(list[i].getCategory())
                    .append(" | ").append(list[i].getStatus())
                    .append(" | expires ").append(list[i].getExpiryDate())
                    .append(" | ").append(list[i].getRemainingQuantity())
                    .append(" left");
        }
        return sb.length() == 0 ? "none" : sb.toString();
    }

    /** One line per request of this recipient, for the AI chat context. */
    private String myRequestItems(String recipientId) {
        DonationRequest[] list = requestManager.getRecipientRequests(recipientId);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.length; i++) {
            if (list[i] == null) {
                continue;
            }
            FoodDonation food = donationManager.findDonationByID(
                    list[i].getDonationId());
            sb.append("\n- ")
                    .append(food != null ? food.getFoodName() : list[i].getDonationId())
                    .append(" | ").append(list[i].getStatus())
                    .append(" | ").append(list[i].getQuantity())
                    .append(" units");
        }
        return sb.length() == 0 ? "none" : sb.toString();
    }

    private int donationStatsRequestsReceived(String donorId) {
        int[] reqs = donorStats.getMyRequestCounts(donorId);
        return reqs != null && reqs.length > 0 ? reqs[0] : 0;
    }

    private void findPhoto(HttpExchange ex) throws Exception {
        String q = Http.query(ex, "q");
        if (q == null || q.isBlank()) {
            Http.sendError(ex, 400, "A food name (q) is required.");
            return;
        }
        String category = Http.query(ex, "category");
        // SerpAPI live photo first (when key configured). If nothing is
        // found, src is null and the frontend shows the broken-image
        // placeholder instead of any bundled illustration.
        String src = imageService.getEnhancedImageFor(q,
                category == null ? "Other" : category);
        if (src == null || src.isBlank()) {
            String reason = imageService.getLastError() != null
                    ? imageService.getLastError()
                    : "No photo found for '" + q + "'.";
            Http.sendError(ex, 404, reason);
            return;
        }
        Http.ok(ex, Json.object(new String[][]{
                {"src", Json.str(src)},
                {"source", Json.str(src)}}));
    }

    // ============================ Role stats ============================

    private void donorStats(HttpExchange ex) throws Exception {
        String donorId = Http.query(ex, "donorID");
        if (donorId == null || donorId.isBlank()) {
            Http.sendError(ex, 400, "donorID is required.");
            return;
        }
        int[] qty = donorStats.getMyQuantities(donorId);
        int[] reqs = donorStats.getMyRequestCounts(donorId);
        Http.ok(ex, Json.object(new String[][]{
                {"donations", Json.num(donorStats.countMyDonations(donorId))},
                {"available", Json.num(donorStats.countMyDonationsByStatus(donorId, "AVAILABLE"))},
                {"reserved", Json.num(donorStats.countMyDonationsByStatus(donorId, "RESERVED"))},
                {"completed", Json.num(donorStats.countMyDonationsByStatus(donorId, "COMPLETED"))},
                {"expired", Json.num(donorStats.countMyDonationsByStatus(donorId, "EXPIRED"))},
                {"unitsDonated", Json.num(qty != null && qty.length > 0 ? qty[0] : 0)},
                {"requestsReceived", Json.num(reqs != null && reqs.length > 0 ? reqs[0] : 0)},
                {"requestsCompleted", Json.num(reqs != null && reqs.length > 1 ? reqs[1] : 0)}}));
    }

    private void recipientStats(HttpExchange ex) throws Exception {
        String recipientId = Http.query(ex, "recipientID");
        if (recipientId == null || recipientId.isBlank()) {
            Http.sendError(ex, 400, "recipientID is required.");
            return;
        }
        int[] counts = recipientStats.getMyRequestCounts(recipientId);
        Http.ok(ex, Json.object(new String[][]{
                {"requests", Json.num(recipientStats.countMyRequests(recipientId))},
                {"pending", Json.num(counts != null && counts.length > 0 ? counts[0] : 0)},
                {"completed", Json.num(counts != null && counts.length > 1 ? counts[1] : 0)},
                {"cancelled", Json.num(counts != null && counts.length > 2 ? counts[2] : 0)},
                {"unitsReceived", Json.num(recipientStats.getUnitsReceived(recipientId))}}));
    }

    // ============================ JSON builders ============================

    private String userJson(User u) {
        String[][] pairs = new String[][]{
                {"userID", Json.str(u.getUserID())},
                {"name", Json.str(u.getname())},
                {"email", Json.str(u.getemail())},
                {"role", Json.str(u.getRole())},
                {"phone", Json.str(u.getPhone())},
                {"area", Json.str(u.getPreferredArea())},
                {"about", Json.str(u.getAboutMe())},
                {"photoPath", Json.str(prefixPhoto(u.getProfilePic()))}};
        if (u instanceof Donor) {
            String[][] withType = new String[pairs.length + 1][2];
            for (int i = 0; i < pairs.length; i++) {
                withType[i] = pairs[i];
            }
            withType[pairs.length] = new String[]{
                    "donorType", Json.str(((Donor) u).getDonorType())};
            pairs = withType;
        }
        return Json.object(pairs);
    }

    private String donationJson(FoodDonation d) {
        String donorName = "";
        User donor = findUser(d.getDonorID());
        if (donor != null) {
            donorName = donor.getname();
        }
        return Json.object(new String[][]{
                {"donationID", Json.str(d.getDonationID())},
                {"donorID", Json.str(d.getDonorID())},
                {"donorName", Json.str(donorName)},
                {"foodName", Json.str(d.getFoodName())},
                {"category", Json.str(d.getCategory())},
                {"quantity", Json.num(d.getQuantity())},
                {"remaining", Json.num(d.getRemainingQuantity())},
                {"expiry", Json.str(d.getExpiryDate())},
                {"location", Json.str(d.getLocation())},
                {"status", Json.str(d.getStatus())},
                {"description", Json.str(d.getDescription())},
                {"photoPath", Json.str(prefixPhoto(d.getPhotoPath()))}});
    }

    private String requestJson(DonationRequest r) {
        FoodDonation food = donationManager.findDonationByID(r.getDonationId());
        String donorId = food != null ? food.getDonorID() : "";
        User recipient = findUser(r.getRecipientId());
        return Json.object(new String[][]{
                {"requestID", Json.str(r.getRequestId())},
                {"donationID", Json.str(r.getDonationId())},
                {"foodName", Json.str(food != null ? food.getFoodName() : "")},
                {"category", Json.str(food != null ? food.getCategory() : "")},
                {"location", Json.str(food != null ? food.getLocation() : "")},
                {"photoPath", Json.str(food != null ? prefixPhoto(food.getPhotoPath()) : "")},
                {"donorID", Json.str(donorId)},
                {"donorName", Json.str(findUser(donorId) != null ? findUser(donorId).getname() : "")},
                {"recipientID", Json.str(r.getRecipientId())},
                {"recipientName", Json.str(recipient != null ? recipient.getname() : "")},
                {"qty", Json.num(r.getQuantity())},
                {"status", Json.str(r.getStatus())},
                {"expiry", Json.str(food != null ? food.getExpiryDate() : "")},
                {"annID", Json.str(r.getAnnID())}});
    }

    private String bookingJson(CollectionBooking b) {
        return Json.object(new String[][]{
                {"bookingID", Json.str(b.getBookingID())},
                {"requestID", Json.str(b.getRequestID())},
                {"date", Json.str(b.getCollectionDate())},
                {"time", Json.str(b.getCollectionTime())},
                {"location", Json.str(b.getLocation())},
                {"stage", Json.str(b.getStage())},
                {"stageLabel", Json.str(b.getStageLabel())},
                {"mapsUrl", Json.str(b.getMapsUrl())}});
    }

    private String announcementJson(FoodAnnouncement a) {
        User recipient = findUser(a.getRecipientID());
        return Json.object(new String[][]{
                {"annID", Json.str(a.getAnnID())},
                {"recipientID", Json.str(a.getRecipientID())},
                {"recipientName", Json.str(recipient != null ? recipient.getname() : "")},
                {"foodName", Json.str(a.getFoodName())},
                {"category", Json.str(a.getCategory())},
                {"qtyNeeded", Json.num(a.getQuantityNeeded())},
                {"qtyReceived", Json.num(a.getQuantityReceived())},
                {"qtyRemaining", Json.num(a.getQuantityRemaining())},
                {"area", Json.str(a.getArea())},
                {"notes", Json.str(a.getNotes())},
                {"status", Json.str(a.getStatus())},
                {"date", Json.str(a.getDateCreated())},
                {"photoPath", Json.str(prefixPhoto(a.getPhotoPath()))}});
    }

    private String feedbackJson(Feedback f) {
        User author = findUser(f.getUserID());
        return Json.object(new String[][]{
                {"fbID", Json.str(f.getFbID())},
                {"userID", Json.str(f.getUserID())},
                {"userName", Json.str(author != null ? author.getname() : "")},
                {"rating", Json.num(f.getRating())},
                {"comment", Json.str(f.getComment())},
                {"time", Json.str(f.getTime())},
                {"category", Json.str(f.getCategory())},
                {"reviewed", f.isReviewed() ? "true" : "false"}});
    }

    private String notificationJson(Notification n) {
        return Json.object(new String[][]{
                {"notifID", Json.str(n.getNotifID())},
                {"userID", Json.str(n.getUserID())},
                {"type", Json.str(n.getType())},
                {"message", Json.str(n.getMessage())},
                {"time", Json.str(n.getTime())},
                {"read", n.isRead() ? "true" : "false"}});
    }

    // ============================ helpers ============================

    private static long parseCount(String s) {
        if (s == null || s.isBlank()) {
            return 0;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private User findUser(String userId) {
        if (userId == null) {
            return null;
        }
        User[] all = userManager.getAllUsers();
        for (int i = 0; i < all.length; i++) {
            if (all[i] != null && all[i].getUserID().equals(userId)) {
                return all[i];
            }
        }
        return null;
    }

    private User userById(String userId) {
        User[] all = userManager.getAllUsers();
        for (int i = 0; i < all.length; i++) {
            if (all[i].getUserID().equals(userId)) {
                return all[i];
            }
        }
        return null;
    }

    /** data/photos/x.png -> /data/photos/x.png so the browser can load it. */
    private static String prefixPhoto(String path) {
        if (path == null || path.isBlank() || path.startsWith("http")
                || path.startsWith("data:")) {
            return path == null ? "" : path;
        }
        return path.startsWith("/") ? path : "/" + path;
    }

    /**
     * Decodes a data URL (data:image/png;base64,...) into a temporary file
     * with the right extension, so PhotoUploadService can validate and
     * store it. Caller deletes the temp file.
     */
    private File base64ToTempFile(String dataUrl, String nameHint)
            throws IOException {
        int comma = dataUrl.indexOf(',');
        if (comma < 0) {
            throw new IllegalArgumentException("Malformed photo data URL.");
        }
        String meta = dataUrl.substring(0, comma);
        String base64 = dataUrl.substring(comma + 1);
        String ext = "png";
        if (meta.contains("jpeg") || meta.contains("jpg")) {
            ext = "jpg";
        } else if (meta.contains("webp")) {
            ext = "webp";
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Photo data is not valid base64.");
        }
        File temp = File.createTempFile(nameHint.replaceAll("[^A-Za-z0-9_-]", "_"),
                "." + ext, dataRoot);
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(bytes);
        }
        return temp;
    }

    /**
     * Expiry summary built from the live donation list: counts per urgency
     * level plus the names of the most urgent items, so Gemini has concrete
     * food to analyse.
     */
    private String expirySummaryText() {
        FoodDonation[] all = donationManager.getAllDonations();
        int expired = 0, red = 0, orange = 0, green = 0;
        StringBuilder urgentNames = new StringBuilder();
        for (int i = 0; i < all.length; i++) {
            FoodDonation d = all[i];
            if (d == null) {
                continue;
            }
            String urgency = d.getExpiryUrgency();
            if ("EXPIRED".equals(urgency)) {
                expired++;
            } else if ("RED".equals(urgency)) {
                red++;
                if (urgentNames.length() > 0) {
                    urgentNames.append("; ");
                }
                urgentNames.append(d.getFoodName()).append(" (")
                        .append(d.getExpiryDate()).append(", ")
                        .append(d.getRemainingQuantity()).append(" units, ")
                        .append(d.getLocation()).append(")");
            } else if ("ORANGE".equals(urgency)) {
                orange++;
            } else {
                green++;
            }
        }
        return "EXPIRY SUMMARY\nExpired: " + expired
                + ", expiring today or tomorrow: " + red
                + ", expiring in 2-3 days: " + orange
                + ", more than 3 days: " + green
                + (red > 0 ? "\nMost urgent: " + urgentNames : "");
    }
}
