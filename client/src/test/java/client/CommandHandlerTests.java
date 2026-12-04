package client;

import org.junit.jupiter.api.*;
import server.Server;

import java.util.List;

public class CommandHandlerTests {
    private static Server server;
    private static String serverUrl;
    private ServerFacade facade;
    private PreLoginCommands preLogin;
    private PostLoginCommands postLogin;

    @BeforeAll
    public static void init() {
        server = new Server();
        serverUrl = String.format("http://localhost:%d", server.run(0));
    }

    @BeforeEach
    public void setup() throws ServerException {
        facade = new ServerFacade(serverUrl);
        facade.clear();
        preLogin = new PreLoginCommands(facade);
        postLogin = new PostLoginCommands(facade, message -> {});
    }

    @AfterEach
    public void leaveGame() throws ServerException {
        if (facade.isInGame()) {
            facade.leave();
        }
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @Test
    public void unknownCommand() {
        Assertions.assertTrue(preLogin.eval("dance", List.of()).startsWith("Unknown command"));
        Assertions.assertTrue(postLogin.eval("dance", List.of()).startsWith("Unknown command"));
    }

    @Test
    public void registerWrongArgCount() {
        String output = preLogin.eval("register", List.of("username", "password"));

        Assertions.assertTrue(output.startsWith("Invalid number of arguments"));
        Assertions.assertFalse(facade.isLoggedIn());
    }

    @Test
    public void registerSuccess() {
        String output = preLogin.eval("register", List.of("username", "password", "email"));

        Assertions.assertEquals("Account successfully created!", output);
        Assertions.assertTrue(facade.isLoggedIn());
    }

    @Test
    public void registerTakenUsername() throws ServerException {
        new ServerFacade(serverUrl).register("username", "password", "email");

        String output = preLogin.eval("register", List.of("username", "other", "email"));

        Assertions.assertEquals("Error: That username is already taken.", output);
    }

    @Test
    public void loginWrongPassword() throws ServerException {
        new ServerFacade(serverUrl).register("username", "password", "email");

        String output = preLogin.eval("login", List.of("username", "wrong"));

        Assertions.assertEquals("Error: Incorrect username or password.", output);
        Assertions.assertFalse(facade.isLoggedIn());
    }

    @Test
    public void listShowsNumberedGames() throws ServerException {
        facade.register("username", "password", "email");
        postLogin.eval("create", List.of("first"));

        String output = postLogin.eval("list", List.of());

        Assertions.assertEquals("All Games:\n1. first - WHITE: N/A, BLACK: N/A", output);
    }

    @Test
    public void joinUsesListNumber() throws ServerException {
        facade.register("username", "password", "email");
        postLogin.eval("create", List.of("first"));
        postLogin.eval("list", List.of());

        String output = postLogin.eval("join", List.of("1", "white"));

        Assertions.assertTrue(facade.isInGame());
        Assertions.assertEquals("username", facade.listGames().getFirst().whiteUsername());
    }

    @Test
    public void joinBeforeListIsInvalidNumber() throws ServerException {
        facade.register("username", "password", "email");
        postLogin.eval("create", List.of("first"));

        String output = postLogin.eval("join", List.of("1", "white"));

        Assertions.assertTrue(output.startsWith("Error: Invalid game ID"));
    }

    @Test
    public void joinBadColor() throws ServerException {
        facade.register("username", "password", "email");
        postLogin.eval("create", List.of("first"));
        postLogin.eval("list", List.of());

        String output = postLogin.eval("join", List.of("1", "purple"));

        Assertions.assertEquals("Error: Please choose WHITE or BLACK.", output);
    }

    @Test
    public void joinTakenColor() throws ServerException {
        facade.register("username", "password", "email");
        int gameID = facade.createGame("first");

        ServerFacade other = new ServerFacade(serverUrl);
        other.register("other", "password", "email");
        other.joinGame(gameID, chess.ChessGame.TeamColor.WHITE);

        postLogin.eval("list", List.of());
        String output = postLogin.eval("join", List.of("1", "WHITE"));

        Assertions.assertEquals("Error: That color is already taken for this game.", output);
    }

    @Test
    public void expiredSessionMessage() throws ServerException {
        facade.register("username", "password", "email");
        facade.clear();

        String output = postLogin.eval("list", List.of());

        Assertions.assertEquals("Error: Your session has expired. Please log in again.", output);
        Assertions.assertFalse(facade.isLoggedIn());
    }

    @Test
    public void logoutSuccess() throws ServerException {
        facade.register("username", "password", "email");

        Assertions.assertEquals("Successfully logged out.", postLogin.eval("logout", List.of()));
        Assertions.assertFalse(facade.isLoggedIn());
    }
}
