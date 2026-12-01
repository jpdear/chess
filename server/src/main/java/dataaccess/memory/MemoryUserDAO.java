package dataaccess.memory;

import dataaccess.*;
import model.UserData;

import java.util.HashMap;

public class MemoryUserDAO implements UserDAO {
    private final HashMap<String, UserData> users = new HashMap<>();

    @Override
    public void clear() {
        users.clear();
    }

    @Override
    public UserData createUser(String username, String password, String email) throws DuplicateKeyException {
        UserData user = new UserData(username, password, email);

        if (users.putIfAbsent(username, user) != null) {
            throw new DuplicateKeyException("Error: username already exists");
        }

        return user;
    }

    @Override
    public UserData getUser(String username) {
        return users.get(username);
    }
}
