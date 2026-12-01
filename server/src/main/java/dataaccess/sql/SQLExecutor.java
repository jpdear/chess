package dataaccess.sql;

import dataaccess.DataAccessException;
import dataaccess.DatabaseManager;
import dataaccess.DuplicateKeyException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

class SQLExecutor {
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    private SQLExecutor() {
    }

    static int update(String sql, Object... params) throws DataAccessException {
        try (Connection conn = DatabaseManager.getConnection();
            PreparedStatement statement = prepare(conn, sql, false, params)) {

            return statement.executeUpdate();
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    static int insert(String sql, Object... params) throws DataAccessException {
        try (Connection conn = DatabaseManager.getConnection();
            PreparedStatement statement = prepare(conn, sql, true, params)) {
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }

            throw new DataAccessException("Error: insert did not return an id");
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    static <T> T queryOne(String sql, RowMapper<T> mapper, Object... params) throws DataAccessException {
        List<T> rows = queryAll(sql, mapper, params);

        return rows.isEmpty() ? null : rows.getFirst();
    }

    static <T> List<T> queryAll(String sql, RowMapper<T> mapper, Object... params) throws DataAccessException {
        try (Connection conn = DatabaseManager.getConnection();
            PreparedStatement statement = prepare(conn, sql, false, params);
            ResultSet rows = statement.executeQuery()) {
            List<T> results = new ArrayList<>();

            while (rows.next()) {
                results.add(mapper.map(rows));
            }

            return results;
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    private static PreparedStatement prepare(
            Connection conn,
            String sql,
            boolean returnGeneratedKeys,
            Object... params
    ) throws SQLException {
        PreparedStatement statement = returnGeneratedKeys
                ? conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                : conn.prepareStatement(sql);

        for (int i = 0; i < params.length; i++) {
            statement.setObject(i+1, params[i]);
        }

        return statement;
    }

    private static DataAccessException translate(SQLException ex) {
        if (ex.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
            return new DuplicateKeyException("Error: duplicate entry", ex);
        }

        return new DataAccessException("Error: database operation failed", ex);
    }
}
