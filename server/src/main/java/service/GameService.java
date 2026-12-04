package service;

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
}
