package dataaccess;

import chess.ChessGame;
import model.GameData;

import java.util.Collection;

public interface GameDAO {
    public void clear() throws DataAccessException;
    public GameData createGame(String name) throws DataAccessException;
    public GameData getGame(int gameID) throws DataAccessException;
    public Collection<GameData> listGames() throws DataAccessException;
    public void updateGame(GameData game) throws DataAccessException;
    public boolean claimSeat(int gameID, ChessGame.TeamColor color, String username) throws DataAccessException;
}
