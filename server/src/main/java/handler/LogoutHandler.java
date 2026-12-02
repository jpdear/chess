package handler;

import dataaccess.DataAccessException;
import io.javalin.http.Context;
import service.*;

public class LogoutHandler implements ServerHandler {
    private final UserService userService;

    public LogoutHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public String handle(Context ctx) throws BadRequestException, DataAccessException, UnauthorizedException {
        String authToken = ctx.header("authorization");

        if (authToken == null || authToken.isBlank()) {
            throw new UnauthorizedException("Error: unauthorized");
        }

        userService.logout(authToken);

        return "";
    }
}
