package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import model.GameData;
import request.CreateGameRequest;
import result.CreateGameResult;
import request.JoinGameRequest;
import result.ListGamesResult;

public class GameService {
    private final GameDAO gameDAO;

    public GameService(GameDAO gameDAO) {
        this.gameDAO = gameDAO;
    }

    public CreateGameResult createGame(CreateGameRequest request) throws DataAccessException, BadRequestException {
        Validation.requirePresent(request.gameName());

        GameData game = gameDAO.createGame(request.gameName());

        return new CreateGameResult(game.gameID());
    }

    public ListGamesResult listGames() throws DataAccessException {
        return new ListGamesResult(gameDAO.listGames());
    }

    public void joinGame(String username, JoinGameRequest request) throws DataAccessException, BadRequestException, AlreadyTakenException {
        Validation.requirePresent(request.gameID(), request.playerColor());

        if (gameDAO.getGame(request.gameID()) == null) {
            throw new BadRequestException("Error: bad request");
        }

        if (!gameDAO.claimSeat(request.gameID(), request.playerColor(), username)) {
            throw new AlreadyTakenException("Error: already taken");
        }
    }

    public GameData getGame(int gameID) throws DataAccessException, BadRequestException {
        GameData gameData = gameDAO.getGame(gameID);

        if (gameData == null) {
            throw new BadRequestException("Error: bad request");
        }

        return gameData;
    }

    public GameData makeMove(String username, int gameID, ChessMove move) throws BadRequestException, DataAccessException {
        GameData gameData = getGame(gameID);
        ChessGame game = gameData.game();

        requireInProgress(game);

        ChessGame.TeamColor color = requirePlayer(gameData, username);

        if (game.getTeamTurn() != color) {
            throw new BadRequestException("Error: it's not your turn");
        }

        try {
            game.makeMove(move);
        } catch (InvalidMoveException ex) {
            throw new BadRequestException("Error: " + ex.getMessage());
        }

        if (game.isInCheckmate(color.opponent()) || game.isInStalemate(color.opponent())) {
            game.setGameOver(true);
        }

        gameDAO.updateGame(gameData);

        return gameData;
    }

    public void leaveGame(String username, int gameID) throws BadRequestException, DataAccessException {
        GameData gameData = getGame(gameID);
        ChessGame.TeamColor color = gameData.colorForUsername(username);

        if (color == null) {
            return;
        }

        GameData updatedGameData = gameData.withoutPlayer(color);

        gameDAO.updateGame(updatedGameData);
    }

    public void resign(String username, int gameID) throws BadRequestException, DataAccessException {
        GameData gameData = getGame(gameID);
        ChessGame game = gameData.game();

        requirePlayer(gameData, username);
        requireInProgress(game);

        game.setGameOver(true);
        gameDAO.updateGame(gameData);
    }

    private ChessGame.TeamColor requirePlayer(GameData gameData, String username) throws BadRequestException {
        ChessGame.TeamColor color = gameData.colorForUsername(username);

        if (color == null) {
            throw new BadRequestException("Error: observers can't participate in the game");
        }

        return color;
    }

    private void requireInProgress(ChessGame game) throws BadRequestException {
        if (game.isGameOver()) {
            throw new BadRequestException("Error: the game is already over");
        }
    }
}
