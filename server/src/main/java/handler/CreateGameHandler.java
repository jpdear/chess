package handler;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dataaccess.DataAccessException;
import io.javalin.http.Context;
import service.*;
import request.CreateGameRequest;
import result.CreateGameResult;

public class CreateGameHandler implements ServerHandler {
    private final UserService userService;
    private final GameService gameService;

    public CreateGameHandler(UserService userService, GameService gameService) {
        this.userService = userService;
        this.gameService = gameService;
    }

    @Override
    public String handle(Context ctx) throws BadRequestException, AlreadyTakenException, DataAccessException, UnauthorizedException {
        Gson gson = new Gson();
        CreateGameRequest request;

        userService.authenticate(ctx.header("authorization"));

        try {
            request = gson.fromJson(ctx.body(), CreateGameRequest.class);
        } catch (JsonSyntaxException ex) {
            throw new BadRequestException("Error: bad request", ex);
        }

        if (request == null || request.gameName() == null || request.gameName().isBlank()) {
            throw new BadRequestException("Error: bad request");
        }

        CreateGameResult result = gameService.createGame(request);

        return gson.toJson(result);
    }
}
