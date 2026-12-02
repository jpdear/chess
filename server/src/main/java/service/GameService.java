package service;

import dataaccess.*;
import model.AuthData;
import model.GameData;
import request.CreateGameRequest;
import result.CreateGameResult;
import request.JoinGameRequest;
import result.ListGamesResult;

public class GameService {
    private final AuthDAO authDAO;
    private final GameDAO gameDAO;

    public GameService(AuthDAO authDAO, GameDAO gameDAO) {
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    public CreateGameResult createGame(String authToken, CreateGameRequest request) throws DataAccessException, UnauthorizedException {
        AuthData auth = authDAO.getAuth(authToken);

        if (auth == null) {
            throw new UnauthorizedException("Error: unauthorized");
        }

        GameData game = gameDAO.createGame(request.gameName());

        return new CreateGameResult(game.gameID());
    }

    public ListGamesResult listGames(String authToken) throws DataAccessException, UnauthorizedException {
        AuthData auth = authDAO.getAuth(authToken);

        if (auth == null) {
            throw new UnauthorizedException("Error: unauthorized");
        }

        return new ListGamesResult(gameDAO.listGames());
    }

    public void joinGame(String authToken, JoinGameRequest request) throws DataAccessException, UnauthorizedException, BadRequestException, AlreadyTakenException {
        AuthData auth = authDAO.getAuth(authToken);

        if (auth == null) {
            throw new UnauthorizedException("Error: unauthorized");
        }

        if (gameDAO.getGame(request.gameID()) == null) {
            throw new BadRequestException("Error: bad request");
        }

        if (!gameDAO.claimSeat(request.gameID(), request.playerColor(), auth.username())) {
            throw new AlreadyTakenException("Error: already taken");
        }
    }
}
