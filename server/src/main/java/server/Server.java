package server;

import com.google.gson.Gson;
import dataaccess.*;
import dataaccess.sql.*;
import handler.Handlers;
import handler.WebSocketHandler;
import io.javalin.*;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.*;

import java.util.Map;

public class Server {
    private static final Logger LOG = LoggerFactory.getLogger(Server.class);

    private final Javalin javalin;

    private final UserDAO userDAO = new SQLUserDAO();
    private final AuthDAO authDAO = new SQLAuthDAO();
    private final GameDAO gameDAO = new SQLGameDAO();

    private final UserService userService = new UserService(userDAO, authDAO);
    private final GameService gameService = new GameService(gameDAO);
    private final AppService appService = new AppService(userDAO, authDAO, gameDAO);

    private final Handlers handlers = new Handlers(
            userService,
            gameService,
            appService
    );
    private final WebSocketHandler webSocketHandler = new WebSocketHandler(
            userService,
            gameService
    );

    public Server() {
        try {
            DatabaseManager.createDatabase();
        } catch (DataAccessException ex) {
            throw new RuntimeException(ex);
        }

        javalin = Javalin.create(config -> config.staticFiles.add("web"))
                .delete("/db", handlers::clear)
                .post("/user", handlers::register)
                .post("/session", handlers::login)
                .delete("/session", handlers::logout)
                .get("/game", handlers::listGames)
                .post("/game", handlers::createGame)
                .put("/game", handlers::joinGame)
                .ws("/ws", ws -> {
                    ws.onConnect(webSocketHandler);
                    ws.onMessage(webSocketHandler);
                    ws.onClose(webSocketHandler);
                })
                .exception(BadRequestException.class, (e, ctx) -> addMessageToContext(ctx, 400, e.getMessage()))
                .exception(AlreadyTakenException.class, (e, ctx) -> addMessageToContext(ctx, 403, e.getMessage()))
                .exception(UnauthorizedException.class, (e, ctx) -> addMessageToContext(ctx, 401, e.getMessage()))
                .exception(Exception.class, (e, ctx) -> handleServerError(ctx, e));
    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);

        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }

    private static void addMessageToContext(Context ctx, int status, String message) {
        ctx.contentType("application/json");
        ctx.result(new Gson().toJson(Map.of("message", message)));
        ctx.status(status);
    }

    private static void handleServerError(Context ctx, Exception e) {
        LOG.error("Unhandled error on {} {}", ctx.method(), ctx.path(), e);
        addMessageToContext(ctx, 500, "Error: internal server error");
    }
}
