package client;

import chess.ChessGame;
import model.GameSummary;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.function.Executable;
import server.Server;

import java.util.List;

public class ServerFacadeTests {
    private static Server server;
    private static String serverUrl;
    private ServerFacade facade;

    @BeforeAll
    public static void init() {
        server = new Server();
        int port = server.run(0);
        serverUrl = String.format("http://localhost:%d", port);

        System.out.println("Started test HTTP server on " + port);
    }

    @BeforeEach
    public void resetDB() throws ServerException {
        facade = new ServerFacade(serverUrl);
        facade.clear();
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @Test
    public void registerSuccess() throws ServerException {
        facade.register("username", "password", "email");

        Assertions.assertTrue(facade.isLoggedIn());
    }

    @Test
    public void registerMissingFieldReturnsError() {
        assertFails(ServerException.Kind.BAD_REQUEST, () -> facade.register("username", "password", ""));
        Assertions.assertFalse(facade.isLoggedIn());
    }

    @Test
    public void registerTakenUsernameReturnsError() throws ServerException {
        facade.register("username", "password", "email");

        ServerFacade other = new ServerFacade(serverUrl);

        assertFails(ServerException.Kind.ALREADY_TAKEN, () -> other.register("username", "password2", "email2"));
        Assertions.assertFalse(other.isLoggedIn());
    }

    @Test
    public void loginSuccess() throws ServerException {
        registerThenLogout();

        facade.login("username", "password");

        Assertions.assertTrue(facade.isLoggedIn());
    }

    @Test
    public void loginWrongPasswordReturnsError() throws ServerException {
        registerThenLogout();

        assertFails(ServerException.Kind.UNAUTHORIZED, () -> facade.login("username", "wrong"));
        Assertions.assertFalse(facade.isLoggedIn());
    }

    @Test
    public void loginWrongUsernameReturnsError() throws ServerException {
        registerThenLogout();

        assertFails(ServerException.Kind.UNAUTHORIZED, () -> facade.login("wrong", "password"));
    }

    @Test
    public void loginMissingArgsReturnsError() throws ServerException {
        registerThenLogout();

        assertFails(ServerException.Kind.BAD_REQUEST, () -> facade.login("", "password"));
    }

    @Test
    public void logoutSuccess() throws ServerException {
        facade.register("username", "password", "email");

        facade.logout();

        Assertions.assertFalse(facade.isLoggedIn());
    }

    @Test
    public void logoutWithoutLoginReturnsError() {
        assertFails(ServerException.Kind.UNAUTHORIZED, () -> facade.logout());
    }

    @Test
    public void createGameSuccess() throws ServerException {
        facade.register("username", "password", "email");

        int gameID = facade.createGame("gameName");

        Assertions.assertTrue(gameID > 0);
    }

    @Test
    public void createGameMissingArgsReturnsError() throws ServerException {
        facade.register("username", "password", "email");

        assertFails(ServerException.Kind.BAD_REQUEST, () -> facade.createGame(""));
    }

    @Test
    public void createGameUnauthorizedReturnsError() {
        assertFails(ServerException.Kind.UNAUTHORIZED, () -> facade.createGame("gameName"));
    }

    @Test
    public void listGamesSuccess() throws ServerException {
        facade.register("username", "password", "email");
        facade.createGame("gameName");

        List<GameSummary> games = facade.listGames();

        Assertions.assertEquals(1, games.size());
        Assertions.assertEquals("gameName", games.getFirst().gameName());
        Assertions.assertNull(games.getFirst().whiteUsername());
    }

    @Test
    public void listGamesUnauthorizedReturnsError() {
        assertFails(ServerException.Kind.UNAUTHORIZED, () -> facade.listGames());
    }

    @Test
    public void joinEmptyGameWhiteSuccess() throws ServerException {
        facade.register("username", "password", "email");
        int gameID = facade.createGame("gameName");

        facade.joinGame(gameID, ChessGame.TeamColor.WHITE);

        Assertions.assertEquals("username", facade.listGames().getFirst().whiteUsername());
    }

    @Test
    public void joinEmptyGameBlackSuccess() throws ServerException {
        facade.register("username", "password", "email");
        int gameID = facade.createGame("gameName");

        facade.joinGame(gameID, ChessGame.TeamColor.BLACK);

        Assertions.assertEquals("username", facade.listGames().getFirst().blackUsername());
    }

    @Test
    public void joinFullGameWhiteReturnsError() throws ServerException {
        int gameID = fillGame();
        ServerFacade third = registeredUser("userThree");

        assertFails(ServerException.Kind.ALREADY_TAKEN, () -> third.joinGame(gameID, ChessGame.TeamColor.WHITE));
    }

    @Test
    public void joinFullGameBlackReturnsError() throws ServerException {
        int gameID = fillGame();
        ServerFacade third = registeredUser("userThree");

        assertFails(ServerException.Kind.ALREADY_TAKEN, () -> third.joinGame(gameID, ChessGame.TeamColor.BLACK));
    }

    @Test
    public void joinGameUnauthorizedReturnsError() throws ServerException {
        ServerFacade owner = registeredUser("owner");
        int gameID = owner.createGame("gameName");

        assertFails(ServerException.Kind.UNAUTHORIZED, () -> facade.joinGame(gameID, ChessGame.TeamColor.WHITE));
    }

    @Test
    public void joinGameMissingColorReturnsError() throws ServerException {
        facade.register("username", "password", "email");
        int gameID = facade.createGame("gameName");

        assertFails(ServerException.Kind.BAD_REQUEST, () -> facade.joinGame(gameID, null));
    }

    @Test
    public void joinInvalidGameReturnsError() throws ServerException {
        facade.register("username", "password", "email");

        assertFails(ServerException.Kind.BAD_REQUEST, () -> facade.joinGame(9999, ChessGame.TeamColor.WHITE));
    }

    @Test
    public void expiredSessionLogsOut() throws ServerException {
        facade.register("username", "password", "email");
        facade.clear();

        assertFails(ServerException.Kind.UNAUTHORIZED, () -> facade.listGames());
        Assertions.assertFalse(facade.isLoggedIn());
    }

    @Test
    public void unreachableServerReturnsError() {
        ServerFacade offline = new ServerFacade("http://localhost:1");

        assertFails(ServerException.Kind.UNREACHABLE, () -> offline.clear());
    }

    private void assertFails(ServerException.Kind expected, Executable action) {
        ServerException ex = Assertions.assertThrows(ServerException.class, action);

        Assertions.assertEquals(expected, ex.kind());
    }

    private void registerThenLogout() throws ServerException {
        facade.register("username", "password", "email");
        facade.logout();
    }

    private ServerFacade registeredUser(String username) throws ServerException {
        ServerFacade user = new ServerFacade(serverUrl);
        user.register(username, "password", "email");

        return user;
    }

    /**
     * Creates a game where facade's user is WHITE and another user is BLACK.
     *
     * @return the game's id
     */
    private int fillGame() throws ServerException {
        facade.register("userOne", "password", "email");
        int gameID = facade.createGame("gameName");
        facade.joinGame(gameID, ChessGame.TeamColor.WHITE);

        registeredUser("userTwo").joinGame(gameID, ChessGame.TeamColor.BLACK);

        return gameID;
    }
}
