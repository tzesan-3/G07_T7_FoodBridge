package webserver;

import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.net.InetSocketAddress;

import service.UserManager;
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
import service.FoodImageService;
import service.FileManager;

/**
 * Entry point for the web version of FoodBridge.
 *
 * Run: java -cp build/classes webserver.WebServer
 * Then open http://localhost:8080 in a browser.
 *
 * Manager creation and wiring mirrors main.Main, minus the Swing GUI:
 * all processing happens in the same backend services as always.
 */
public class WebServer {

    public static void main(String[] args) throws Exception {

        UserManager userManager = new UserManager();
        AdminManager adminManager = new AdminManager();
        DonationManager donationManager = new DonationManager();
        RequestManager requestManager = new RequestManager();
        NotificationManager notificationManager = new NotificationManager();
        FeedbackManager feedbackManager = new FeedbackManager();
        AnnouncementManager announcementManager = new AnnouncementManager();
        AdminStatsManager adminStats = new AdminStatsManager(
                donationManager, requestManager, userManager);
        GeminiService geminiService = new GeminiService();
        CollectionManager collectionManager = new CollectionManager();
        RecipientStatsManager recipientStats = new RecipientStatsManager(
                donationManager, requestManager,
                collectionManager, announcementManager);
        DonorStatsManager donorStats = new DonorStatsManager(
                donationManager, requestManager, announcementManager);
        FoodImageService imageService = new FoodImageService();

        // Load existing data (same order as Main.java)
        FileManager.loadUsers(userManager);
        donationManager.loadDonations();
        requestManager.setDonationManager(donationManager);
        donationManager.setRequestManager(requestManager);
        requestManager.loadRequests();
        requestManager.setNotificationManager(notificationManager);
        donationManager.setNotificationManager(notificationManager);
        announcementManager.setNotificationManager(notificationManager);

        collectionManager.setRequestManager(requestManager);
        collectionManager.setDonationManager(donationManager);
        collectionManager.setUserManager(userManager);
        collectionManager.setNotificationManager(notificationManager);
        requestManager.setCollectionManager(collectionManager);
        feedbackManager.setRequestManager(requestManager);
        userManager.setDonationManager(donationManager);
        userManager.setRequestManager(requestManager);

        // Expiry sweep on startup, same as Main.java
        notificationManager.notifyExpiredDonations(
                donationManager.markExpiredDonations());
        notificationManager.notifyRecipientExpiryReminders(
                donationManager.getUrgentReservedDonations(), requestManager);

        if (geminiService.isConfigured()) {
            notificationManager.notify("admin", "INFO",
                    "AI features are LIVE: Gemini API key detected.");
        } else {
            notificationManager.notify("admin", "ALERT",
                    "AI features are OFFLINE: running in rule-based fallback mode. "
                            + "Add a Gemini API key to data/config.txt to enable live AI.");
        }

        File projectRoot = new File(".").getCanonicalFile();
        File webRoot = new File(projectRoot, "web");
        File dataRoot = new File(projectRoot, "data");

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/api/", new ApiHandler(
                userManager, adminManager, donationManager, requestManager,
                notificationManager, feedbackManager, announcementManager,
                adminStats, donorStats, recipientStats, geminiService,
                collectionManager, imageService, dataRoot));
        server.createContext("/", new StaticFiles(webRoot, dataRoot));
        server.setExecutor(null); // safe single-threaded mode for the course
        server.start();

        System.out.println("FoodBridge web server running.");
        System.out.println("Open http://localhost:8080 in your browser.");
        System.out.println("Frontend files are served from: " + webRoot);
        System.out.println("Press Ctrl+C to stop.");

        openBrowser("http://localhost:8080");
    }

    // Open the site in the default browser so pressing Run in NetBeans
    // shows the frontend immediately.
    private static void openBrowser(String url) {
        try {
            if (java.awt.Desktop.isDesktopSupported()
                    && java.awt.Desktop.getDesktop()
                            .isSupported(java.awt.Desktop.Action.BROWSE)) {
                java.awt.Desktop.getDesktop().browse(
                        new java.net.URI(url));
                System.out.println("Browser opened automatically at " + url);
            } else {
                System.out.println(
                        "Auto-open not supported on this system. "
                        + "Please open " + url + " manually.");
            }
        } catch (Exception e) {
            System.out.println("Could not auto-open the browser ("
                    + e.getMessage() + "). Please open " + url
                    + " manually.");
        }
    }
}
