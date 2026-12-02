package handler;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dataaccess.DataAccessException;
import io.javalin.http.Context;
import request.CreateGameRequest;
import request.JoinGameRequest;
import request.LoginRequest;
import request.RegisterRequest;
import service.*;

public class Handlers {
    private static final Gson GSON = new Gson();

    private final UserService userService;
    private final GameService gameService;
    private final AppService appService;

    public Handlers(UserService userService, GameService gameService, AppService appService) {
        this.userService = userService;
        this.gameService = gameService;
        this.appService = appService;
    }

    public void clear(Context ctx) throws DataAccessException {
        appService.clear();
        ok(ctx, null);
    }

    public void register(Context ctx) throws BadRequestException, AlreadyTakenException, DataAccessException {
        ok(ctx, userService.register(body(ctx, RegisterRequest.class)));
    }

    public void login(Context ctx) throws BadRequestException, UnauthorizedException, DataAccessException {
        ok(ctx, userService.login(body(ctx, LoginRequest.class)));
    }

    public void logout(Context ctx) throws UnauthorizedException, DataAccessException {
        userService.logout(ctx.header("authorization"));
        ok(ctx, null);
    }

    public void listGames(Context ctx) throws UnauthorizedException, DataAccessException {
        authenticate(ctx);
        ok(ctx, gameService.listGames());
    }

    public void createGame(Context ctx) throws BadRequestException, UnauthorizedException, DataAccessException {
        authenticate(ctx);
        ok(ctx, gameService.createGame(body(ctx, CreateGameRequest.class)));
    }

    public void joinGame(Context ctx) throws BadRequestException, AlreadyTakenException, UnauthorizedException, DataAccessException {
        String username = authenticate(ctx);

        gameService.joinGame(username, body(ctx, JoinGameRequest.class));
        ok(ctx, null);
    }

    private String authenticate(Context ctx) throws DataAccessException, UnauthorizedException {
        return userService.authenticate(ctx.header("authorization"));
    }

    private static <T> T body(Context ctx, Class<T> type) throws BadRequestException {
        T request;

        try {
            request = GSON.fromJson(ctx.body(), type);
        } catch (JsonSyntaxException ex) {
            throw new BadRequestException("Error: bad request", ex);
        }

        if (request == null) {
            throw new BadRequestException("Error: bad request");
        }

        return request;
    }

    private static void ok(Context ctx, Object result) {
        ctx.contentType("application/json");
        ctx.result(result == null ? "{}" : GSON.toJson(result));
        ctx.status(200);
    }
}
