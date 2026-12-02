package service;

import chess.ChessGame;
import dataaccess.memory.MemoryGameDAO;
import model.GameData;
import request.CreateGameRequest;
import result.CreateGameResult;
import model.GameSummary;
import request.JoinGameRequest;
import result.ListGamesResult;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

public class GameServiceTests {
    private MemoryGameDAO gameDAO;
    private GameService gameService;

    @BeforeEach
    public void setup() {
        gameDAO = new MemoryGameDAO();
        gameService = new GameService(gameDAO);
    }

    @Test
    public void createGameSuccess() throws Exception {
        CreateGameResult result = gameService.createGame(new CreateGameRequest("myGame"));

        GameData stored = gameDAO.getGame(result.gameID());

        assertNotNull(stored);
        assertEquals("myGame", stored.gameName());
        assertNull(stored.whiteUsername());
        assertNull(stored.blackUsername());
        assertNotNull(stored.game());
    }

    @Test
    public void createGameMissingName() throws Exception {
        assertThrows(BadRequestException.class, () ->
                gameService.createGame(new CreateGameRequest(null)));
        assertThrows(BadRequestException.class, () ->
                gameService.createGame(new CreateGameRequest("  ")));

        assertTrue(gameDAO.listGames().isEmpty());
    }

    @Test
    public void listGamesSuccess() throws Exception {
        int firstID = gameService.createGame(new CreateGameRequest("first")).gameID();
        int secondID = gameService.createGame(new CreateGameRequest("second")).gameID();

        gameService.joinGame("alice", new JoinGameRequest(ChessGame.TeamColor.WHITE, firstID));

        ListGamesResult result = gameService.listGames();

        assertEquals(2, result.games().size());

        GameSummary first = findEntry(result, firstID);

        assertEquals("first", first.gameName());
        assertEquals("alice", first.whiteUsername());
        assertNull(first.blackUsername());

        GameSummary second = findEntry(result, secondID);

        assertEquals("second", second.gameName());
        assertNull(second.whiteUsername());
        assertNull(second.blackUsername());
    }

    @Test
    public void joinGameAsWhiteSuccess() throws Exception {
        int gameID = gameService.createGame(new CreateGameRequest("myGame")).gameID();

        gameService.joinGame("alice", new JoinGameRequest(ChessGame.TeamColor.WHITE, gameID));

        GameData stored = gameDAO.getGame(gameID);

        assertEquals("alice", stored.whiteUsername());
        assertNull(stored.blackUsername());
        assertEquals("myGame", stored.gameName());
    }

    @Test
    public void joinGameAsBlackSuccess() throws Exception {
        int gameID = gameService.createGame(new CreateGameRequest("myGame")).gameID();

        gameService.joinGame("alice", new JoinGameRequest(ChessGame.TeamColor.BLACK, gameID));

        GameData stored = gameDAO.getGame(gameID);

        assertEquals("alice", stored.blackUsername());
        assertNull(stored.whiteUsername());
        assertEquals("myGame", stored.gameName());
    }

    @Test
    public void joinGameWhiteTaken() throws Exception {
        int gameID = gameService.createGame(new CreateGameRequest("myGame")).gameID();

        gameService.joinGame("bob", new JoinGameRequest(ChessGame.TeamColor.WHITE, gameID));

        assertThrows(AlreadyTakenException.class, () ->
                gameService.joinGame("alice", new JoinGameRequest(ChessGame.TeamColor.WHITE, gameID)));

        assertEquals("bob", gameDAO.getGame(gameID).whiteUsername());
    }

    @Test
    public void joinGameBlackTaken() throws Exception {
        int gameID = gameService.createGame(new CreateGameRequest("myGame")).gameID();

        gameService.joinGame("bob", new JoinGameRequest(ChessGame.TeamColor.BLACK, gameID));

        assertThrows(AlreadyTakenException.class, () ->
                gameService.joinGame("alice", new JoinGameRequest(ChessGame.TeamColor.BLACK, gameID)));

        assertEquals("bob", gameDAO.getGame(gameID).blackUsername());
    }

    @Test
    public void joinGameMissingField() throws Exception {
        int gameID = gameService.createGame(new CreateGameRequest("myGame")).gameID();

        assertThrows(BadRequestException.class, () ->
                gameService.joinGame("alice", new JoinGameRequest(null, gameID)));
        assertThrows(BadRequestException.class, () ->
                gameService.joinGame("alice", new JoinGameRequest(ChessGame.TeamColor.WHITE, null)));

        assertNull(gameDAO.getGame(gameID).whiteUsername());
    }

    @Test
    public void joinGameNonexistentGame() {
        assertThrows(BadRequestException.class, () ->
                gameService.joinGame("alice", new JoinGameRequest(ChessGame.TeamColor.WHITE, -1)));
    }

    private GameSummary findEntry(ListGamesResult result, int gameID) {
        return result.games().stream()
                .filter(entry -> entry.gameID() == gameID)
                .findFirst()
                .orElseThrow();
    }
}
