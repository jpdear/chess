package dataaccess.sql;

import dataaccess.*;
import model.UserData;

public class SQLUserDAO implements UserDAO {
    @Override
    public void clear() throws DataAccessException {
        SQLExecutor.update("TRUNCATE TABLE user");
    }

    @Override
    public UserData createUser(String username, String password, String email) throws DataAccessException {
        SQLExecutor.update(
                "INSERT INTO user (username, password, email) VALUES (?, ?, ?)",
                username, password, email
        );

        return new UserData(username, password, email);
    }

    @Override
    public UserData getUser(String username) throws DataAccessException {
        return SQLExecutor.queryOne(
                "SELECT username, password, email FROM user WHERE username = ?",
                row -> new UserData(
                        row.getString("username"),
                        row.getString("password"),
                        row.getString("email")
                ),
                username
        );
    }
}
