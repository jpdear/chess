package service;

import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.DuplicateKeyException;
import dataaccess.UserDAO;
import model.AuthData;
import model.UserData;
import org.mindrot.jbcrypt.BCrypt;
import request.LoginRequest;
import result.LoginResult;
import request.RegisterRequest;
import result.RegisterResult;

public class UserService {
    private final UserDAO userDAO;
    private final AuthDAO authDAO;

    public UserService(UserDAO userDAO, AuthDAO authDAO) {
        this.userDAO = userDAO;
        this.authDAO = authDAO;
    }

    public RegisterResult register(RegisterRequest request) throws AlreadyTakenException, DataAccessException, BadRequestException {
        Validation.requirePresent(request.username(), request.password(), request.email());

        String username = request.username();
        String hash = BCrypt.hashpw(request.password(), BCrypt.gensalt());

        try {
            userDAO.createUser(username, hash, request.email());
        } catch (DuplicateKeyException ex) {
            throw new AlreadyTakenException("Error: already taken");
        }

        AuthData newAuth = authDAO.createAuth(username);

        return new RegisterResult(username, newAuth.authToken());
    }

    public LoginResult login(LoginRequest request) throws DataAccessException, UnauthorizedException, BadRequestException {
        Validation.requirePresent(request.username(), request.password());

        String username = request.username();
        UserData user = userDAO.getUser(username);

        if (user == null) {
            throw new UnauthorizedException("Error: unauthorized");
        }

        if (!BCrypt.checkpw(request.password(), user.password())) {
            throw new UnauthorizedException("Error: unauthorized");
        }

        AuthData auth = authDAO.createAuth(username);

        return new LoginResult(username, auth.authToken());
    }

    public void logout(String authToken) throws DataAccessException, UnauthorizedException {
        authenticate(authToken);
        authDAO.deleteAuth(authToken);
    }

    public String authenticate(String authToken) throws DataAccessException, UnauthorizedException {
        if (authToken == null || authToken.isBlank()) {
            throw new UnauthorizedException("Error: unauthorized");
        }

        AuthData auth = authDAO.getAuth(authToken);

        if (auth == null) {
            throw new UnauthorizedException("Error: unauthorized");
        }

        return auth.username();
    }
}
