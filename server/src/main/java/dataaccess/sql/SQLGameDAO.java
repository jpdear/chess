package dataaccess.sql;

import dataaccess.*;
import chess.ChessGame;
import com.google.gson.Gson;
import model.GameData;
import model.GameSummary;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;

public class SQLGameDAO implements GameDAO {
    private static final String SELECT_GAME =
            "SELECT id, whiteUsername, blackUsername, gameName, game FROM game";

    private final Gson serializer = new Gson();

    @Override
    public void clear() throws DataAccessException {
        SQLExecutor.update("TRUNCATE TABLE game");
    }

    @Override
    public GameData createGame(String name) throws DataAccessException {
        ChessGame game = new ChessGame();
        int gameID = SQLExecutor.insert(
                "INSERT INTO game (gameName, game) VALUES (?, ?)",
                name, serializer.toJson(game)
        );

        return new GameData(gameID, name, game);
    }

    @Override
    public GameData getGame(int gameID) throws DataAccessException {
        return SQLExecutor.queryOne(SELECT_GAME + " WHERE id = ?", this::readGame, gameID);
    }

    @Override
    public Collection<GameSummary> listGames() throws DataAccessException {
        return SQLExecutor.queryAll(
                "SELECT id, whiteUsername, blackUsername, gameName FROM game",
                row -> new GameSummary(
                        row.getInt("id"),
                        row.getString("whiteUsername"),
                        row.getString("blackUsername"),
                        row.getString("gameName")
                )
        );
    }

    @Override
    public void updateGame(GameData game) throws DataAccessException {
        SQLExecutor.update("""
                UPDATE game
                SET whiteUsername = ?, blackUsername = ?, gameName = ?, game = ?
                WHERE id = ?
                """,
                game.whiteUsername(),
                game.blackUsername(),
                game.gameName(),
                serializer.toJson(game.game()),
                game.gameID()
        );
    }

    @Override
    public boolean claimSeat(int gameID, ChessGame.TeamColor color, String username) throws DataAccessException {
        String sql = switch (color) {
            case WHITE -> "UPDATE game SET whiteUsername = ? WHERE id = ? AND whiteUsername IS NULL";
            case BLACK -> "UPDATE game SET blackUsername = ? WHERE id = ? AND blackUsername IS NULL";
        };

        return SQLExecutor.update(sql, username, gameID) == 1;
    }

    private GameData readGame(ResultSet row) throws SQLException {
        return new GameData(
                row.getInt("id"),
                row.getString("whiteUsername"),
                row.getString("blackUsername"),
                row.getString("gameName"),
                serializer.fromJson(row.getString("game"), ChessGame.class)
        );
    }
}
