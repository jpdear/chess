package server;

import com.google.gson.Gson;
import dataaccess.*;
import dataaccess.sql.*;
import handler.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.AlreadyTakenException;
import service.BadRequestException;
import service.UnauthorizedException;
import io.javalin.*;
import io.javalin.http.Context;
import service.AppService;
import service.GameService;
import service.UserService;

import java.util.Map;

public class Server {
    private static final Logger LOG = LoggerFactory.getLogger(Server.class);

    private final Javalin javalin;

    private final UserDAO userDAO = new SQLUserDAO();
    private final AuthDAO authDAO = new SQLAuthDAO();
    private final GameDAO gameDAO = new SQLGameDAO();

    private final UserService userService = new UserService(userDAO, authDAO);
    private final AppService appService = new AppService(userDAO, authDAO, gameDAO);
    private final GameService gameService = new GameService(gameDAO);

    private final ClearHandler clearHandler = new ClearHandler(appService);
    private final RegisterHandler registerHandler = new RegisterHandler(userService);
    private final LoginHandler loginHandler = new LoginHandler(userService);
    private final LogoutHandler logoutHandler = new LogoutHandler(userService);
    private final ListGamesHandler listGamesHandler = new ListGamesHandler(userService, gameService);
    private final CreateGameHandler createGameHandler = new CreateGameHandler(userService, gameService);
    private final JoinGameHandler joinGameHandler = new JoinGameHandler(userService, gameService);

    public Server() {
        try {
            DatabaseManager.createDatabase();
        } catch (DataAccessException ex) {
            throw new RuntimeException(ex);
        }

        javalin = Javalin.create(config -> config.staticFiles.add("web"))
                .delete("/db", this::clear)
                .post("/user", this::register)
                .post("/session", this::login)
                .delete("/session", this::logout)
                .post("/game", this::createGame)
                .get("/game", this::listGames)
                .put("/game", this::joinGame)
                .exception(BadRequestException.class, (e, ctx) -> addMessageToContext(ctx, 400, e.getMessage()))
                .exception(AlreadyTakenException.class, (e, ctx) -> addMessageToContext(ctx, 403, e.getMessage()))
                .exception(UnauthorizedException.class, (e, ctx) -> addMessageToContext(ctx, 401, e.getMessage()))
                .exception(Exception.class, (e, ctx) -> handleServerError(ctx, e));
    }

    private void addMessageToContext(Context ctx, int status, String message) {
        Map<String, String> body = Map.of("message", message);
        String json = new Gson().toJson(body);

        ctx.contentType("application/json");
        ctx.result(json);
        ctx.status(status);
    }

    private void handleServerError(Context ctx, Exception e) {
        LOG.error("Unhandled error on {} {}", ctx.method(), ctx.path(), e);
        addMessageToContext(ctx, 500, "Error: internal server error");
    }

    private void addSuccessToContext(Context ctx, String result) {
        ctx.contentType("application/json");
        ctx.result(result);
        ctx.status(200);
    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);

        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }

    private void clear(Context ctx) throws DataAccessException {
        clearHandler.handle(ctx);
        addSuccessToContext(ctx, new Gson().toJson(Map.of()));
    }

    private void register(Context ctx) throws BadRequestException, AlreadyTakenException, DataAccessException {
        String result = registerHandler.handle(ctx);

        addSuccessToContext(ctx, result);
    }

    private void login(Context ctx) throws UnauthorizedException, BadRequestException, DataAccessException {
        String result = loginHandler.handle(ctx);

        addSuccessToContext(ctx, result);
    }

    private void logout(Context ctx) throws UnauthorizedException, BadRequestException, DataAccessException {
        logoutHandler.handle(ctx);
        addSuccessToContext(ctx, new Gson().toJson(Map.of()));
    }

    private void listGames(Context ctx) throws UnauthorizedException, BadRequestException, AlreadyTakenException, DataAccessException {
        String result = listGamesHandler.handle(ctx);
        addSuccessToContext(ctx, result);
    }

    private void createGame(Context ctx) throws UnauthorizedException, BadRequestException, AlreadyTakenException, DataAccessException {
        String result = createGameHandler.handle(ctx);
        addSuccessToContext(ctx, result);
    }

    private void joinGame(Context ctx) throws UnauthorizedException, BadRequestException, AlreadyTakenException, DataAccessException {
        joinGameHandler.handle(ctx);
        addSuccessToContext(ctx, new Gson().toJson(Map.of()));
    }
}
