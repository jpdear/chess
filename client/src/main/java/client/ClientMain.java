package client;

public class ClientMain {
    private static final String DEFAULT_SERVER_URL = "http://localhost:8080";

    public static void main(String[] args) {
        String serverUrl = args.length > 0 ? args[0] : DEFAULT_SERVER_URL;

        new Repl(new ServerFacade(serverUrl)).run();
    }
}
