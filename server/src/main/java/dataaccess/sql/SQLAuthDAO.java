package dataaccess.sql;

import dataaccess.*;
import model.AuthData;

public class SQLAuthDAO implements AuthDAO {
    @Override
    public void clear() throws DataAccessException {
        SQLExecutor.update("TRUNCATE TABLE auth");
    }

    @Override
    public AuthData getAuth(String token) throws DataAccessException {
        return SQLExecutor.queryOne(
                "SELECT authToken, username FROM auth WHERE authToken = ?",
                row -> new AuthData(row.getString("authToken"), row.getString("username")),
                token
        );
    }

    @Override
    public AuthData createAuth(String username) throws DataAccessException {
        String authToken = AuthToken.generateToken();

        SQLExecutor.update("INSERT INTO auth (authToken, username) VALUES (?, ?)", authToken, username);

        return new AuthData(authToken, username);
    }

    @Override
    public void deleteAuth(String token) throws DataAccessException {
        SQLExecutor.update("DELETE FROM auth WHERE authToken = ?", token);
    }
}
