package main;

/**
 * FoodBridge entry point.
 *
 * The user interface is the HTML frontend served by the embedded web server
 * (web/index.html + src/webserver). All business logic lives in the
 * model/service layers, which the web API shares with any future client.
 */
public class Main {

    public static void main(String[] args) throws Exception {
        webserver.WebServer.main(args);
    }
}
