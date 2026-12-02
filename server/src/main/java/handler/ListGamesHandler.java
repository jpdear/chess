package handler;

import com.google.gson.Gson;
import dataaccess.DataAccessException;
import io.javalin.http.Context;
import service.*;
import result.ListGamesResult;

public class ListGamesHandler implements ServerHandler {
    private final UserService userService;
    private final GameService gameService;

    public ListGamesHandler(UserService userService, GameService gameService) {
        this.userService = userService;
        this.gameService = gameService;
    }

    @Override
    public String handle(Context ctx) throws BadRequestException, AlreadyTakenException, DataAccessException, UnauthorizedException {
        Gson gson = new Gson();

        userService.authenticate(ctx.header("authorization"));

        ListGamesResult result = gameService.listGames();

        return gson.toJson(result);
    }
}
