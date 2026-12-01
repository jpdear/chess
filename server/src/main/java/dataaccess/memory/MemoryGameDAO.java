package dataaccess.memory;

import dataaccess.*;
import chess.ChessGame;
import model.GameData;
import model.GameSummary;

import java.util.*;

public class MemoryGameDAO implements GameDAO {
    private final HashMap<Integer, GameData> games = new HashMap<>();

    @Override
    public void clear() throws DataAccessException {
        games.clear();
    }

    private int getRandomID() {
        Random rand = new Random();
        int min = 1;
        int max = 9999;

        return rand.nextInt(max - min + 1) + min;
    }

    @Override
    public GameData createGame(String name) throws DataAccessException {
        int checkID = getRandomID();

        while (games.containsKey(checkID)) {
            checkID = getRandomID();
        }

        GameData game = new GameData(checkID, name, new ChessGame());

        games.put(checkID, game);

        return game;
    }

    @Override
    public GameData getGame(int gameID) throws DataAccessException {
        return games.get(gameID);
    }

    @Override
    public Collection<GameSummary> listGames() {
        return games.values().stream()
                .map(game -> new GameSummary(
                        game.gameID(),
                        game.whiteUsername(),
                        game.blackUsername(),
                        game.gameName()
                ))
                .toList();
    }

    @Override
    public void updateGame(GameData game) throws DataAccessException {
        games.put(game.gameID(), game);
    }

    @Override
    public boolean claimSeat(int gameID, ChessGame.TeamColor color, String username) throws DataAccessException {
        GameData game = games.get(gameID);

        if (game == null) {
            return false;
        }

        String current = color == ChessGame.TeamColor.WHITE ? game.whiteUsername() : game.blackUsername();

        if (current != null) {
            return false;
        }

        GameData updated = color == ChessGame.TeamColor.WHITE
                ? new GameData(gameID, username, game.blackUsername(), game.gameName(), game.game())
                : new GameData(gameID, game.whiteUsername(), username, game.gameName(), game.game());

        games.put(gameID, updated);

        return true;
    }
}
