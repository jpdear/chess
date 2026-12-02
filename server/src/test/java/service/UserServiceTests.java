package service;

import dataaccess.memory.MemoryAuthDAO;
import dataaccess.memory.MemoryUserDAO;
import model.AuthData;
import model.UserData;
import org.mindrot.jbcrypt.BCrypt;
import request.LoginRequest;
import request.RegisterRequest;
import result.RegisterResult;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

public class UserServiceTests {
    private MemoryUserDAO userDAO;
    private MemoryAuthDAO authDAO;
    private UserService userService;

    @BeforeEach
    public void setup() {
        userDAO = new MemoryUserDAO();
        authDAO = new MemoryAuthDAO();
        userService = new UserService(userDAO, authDAO);
    }

    @Test
    public void registerSuccess() throws Exception {
        RegisterResult result = userService.register(new RegisterRequest("alice", "pass123", "alice@mail.com"));

        assertEquals("alice", result.username());
        assertNotNull(result.authToken());

        UserData stored = userDAO.getUser("alice");

        assertNotNull(stored);
        assertTrue(BCrypt.checkpw("pass123", stored.password()));
        assertEquals("alice@mail.com", stored.email());

        AuthData auth = authDAO.getAuth(result.authToken());

        assertNotNull(auth);
        assertEquals("alice", auth.username());
    }

    @Test
    public void registerDuplicateUsername() throws Exception {
        userService.register(new RegisterRequest("alice", "pass123", "alice@mail.com"));

        assertThrows(AlreadyTakenException.class, () ->
                userService.register(new RegisterRequest("alice", "other", "other@mail.com")));
    }

    @Test
    public void registerMissingField() {
        assertThrows(BadRequestException.class, () ->
                userService.register(new RegisterRequest("alice", null, "alice@mail.com")));

        assertNull(userDAO.getUser("alice"));
    }

    @Test
    public void registerBlankField() {
        assertThrows(BadRequestException.class, () ->
                userService.register(new RegisterRequest("alice", "pass123", " ")));

        assertNull(userDAO.getUser("alice"));
    }

    @Test
    public void loginMissingField() throws Exception {
        userService.register(new RegisterRequest("alice", "pass123", "alice@mail.com"));

        assertThrows(BadRequestException.class, () ->
                userService.login(new LoginRequest("alice", null)));
        assertThrows(BadRequestException.class, () ->
                userService.login(new LoginRequest("", "pass123")));
    }

    @Test
    public void loginUnknownUser() {
        assertThrows(UnauthorizedException.class, () ->
                userService.login(new LoginRequest("nobody", "pass123")));
    }

    @Test
    public void loginWrongPassword() throws Exception {
        userService.register(new RegisterRequest("alice", "pass123", "alice@mail.com"));

        assertThrows(UnauthorizedException.class, () ->
                userService.login(new LoginRequest("alice", "wrongpass")));
    }

    @Test
    public void logoutSuccess() throws Exception {
        RegisterResult registered = userService.register(new RegisterRequest("alice", "pass123", "alice@mail.com"));

        userService.logout(registered.authToken());

        assertNull(authDAO.getAuth(registered.authToken()));
    }

    @Test
    public void logoutBadToken() {
        assertThrows(UnauthorizedException.class, () ->
                userService.logout("not-a-real-token"));
    }

    @Test
    public void authenticateSuccess() throws Exception {
        RegisterResult registered = userService.register(new RegisterRequest("alice", "pass123", "alice@mail.com"));

        assertEquals("alice", userService.authenticate(registered.authToken()));
    }

    @Test
    public void authenticateBadToken() {
        assertThrows(UnauthorizedException.class, () ->
                userService.authenticate("not-a-real-token"));
    }

    @Test
    public void authenticateMissingToken() {
        assertThrows(UnauthorizedException.class, () -> userService.authenticate(null));
        assertThrows(UnauthorizedException.class, () -> userService.authenticate(" "));
    }

    @Test
    public void authenticateAfterLogout() throws Exception {
        RegisterResult registered = userService.register(new RegisterRequest("alice", "pass123", "alice@mail.com"));

        userService.logout(registered.authToken());

        assertThrows(UnauthorizedException.class, () ->
                userService.authenticate(registered.authToken()));
    }
}
