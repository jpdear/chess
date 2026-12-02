package handler;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dataaccess.DataAccessException;
import io.javalin.http.Context;
import service.*;
import request.JoinGameRequest;

public class JoinGameHandler implements ServerHandler {
    private final UserService userService;
    private final GameService gameService;

    public JoinGameHandler(UserService userService, GameService gameService) {
        this.userService = userService;
        this.gameService = gameService;
    }

    @Override
    public String handle(Context ctx) throws BadRequestException, AlreadyTakenException, DataAccessException, UnauthorizedException {
        Gson gson = new Gson();
        JoinGameRequest request;

        String username = userService.authenticate(ctx.header("authorization"));

        try {
            request = gson.fromJson(ctx.body(), JoinGameRequest.class);
        } catch (JsonSyntaxException ex) {
            throw new BadRequestException("Error: bad request", ex);
        }

        if (request == null || request.gameID() == null || request.playerColor() == null) {
            throw new BadRequestException("Error: bad request");
        }

        gameService.joinGame(username, request);

        return "";
    }
}
