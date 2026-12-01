package handler;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dataaccess.DataAccessException;
import io.javalin.http.Context;
import io.javalin.http.Context;
import service.UserNotFoundException;
import service.BadRequestException;
import service.AlreadyTakenException;
import service.GameService;
import service.request.JoinGameRequest;

public class JoinGameHandler implements ServerHandler {
    private final GameService gameService;

    public JoinGameHandler(GameService gameService) {
        this.gameService = gameService;
    }

    @Override
    public String handle(Context ctx) throws BadRequestException, AlreadyTakenException, DataAccessException, UserNotFoundException {
        Gson gson = new Gson();
        String authToken = ctx.header("authorization");

        if (authToken == null || authToken.isBlank()) {
            throw new UserNotFoundException("Error: unauthorized");
        }

        JoinGameRequest request;

        try {
            request = gson.fromJson(ctx.body(), JoinGameRequest.class);
        } catch (JsonSyntaxException ex) {
            throw new BadRequestException("Error: bad request", ex);
        }

        if (request == null || request.gameID() == null || request.playerColor() == null) {
            throw new BadRequestException("Error: bad request");
        }

        gameService.joinGame(authToken, request);

        return "";
    }
}
