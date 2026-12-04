package handler;

import com.google.gson.Gson;
import dataaccess.DataAccessException;
import io.javalin.websocket.*;
import model.GameData;
import org.eclipse.jetty.websocket.api.Session;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.BadRequestException;
import service.GameService;
import service.UnauthorizedException;
import service.UserService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private static final Logger LOG = LoggerFactory.getLogger(WebSocketHandler.class);

    private final Gson gson = new Gson();

    private final UserService userService;
    private final GameService gameService;
    private final ConnectionManager connectionManager = new ConnectionManager();

    public WebSocketHandler(UserService userService, GameService gameService) {
        this.userService = userService;
        this.gameService = gameService;
    }

    @Override
    public void handleClose(@NotNull WsCloseContext ctx) throws Exception {
        LOG.info("socket closed");
        connectionManager.remove(ctx.session);
    }

    @Override
    public void handleConnect(@NotNull WsConnectContext ctx) throws Exception {
        LOG.info("socket connected");
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext ctx) throws Exception {
        LOG.debug(ctx.message());

        Session session = ctx.session;

        try {
            UserGameCommand userCommand = gson.fromJson(ctx.message(), UserGameCommand.class);

            switch (userCommand.getCommandType()) {
                case CONNECT -> connect(session, userCommand);
                case MAKE_MOVE -> makeMove(session, gson.fromJson(ctx.message(), MakeMoveCommand.class));
                case LEAVE -> leave(session, userCommand);
                case RESIGN -> resign(session, userCommand);
            }
        } catch (UnauthorizedException | BadRequestException | DataAccessException ex) {
            connectionManager.send(session, new ErrorMessage(ex.getMessage()));
        } catch (Exception ex) {
            LOG.error("Error: internal server error", ex);
            connectionManager.send(session, new ErrorMessage("Error: internal server error"));
        }
    }

    private void connect(Session session, UserGameCommand command) throws UnauthorizedException, DataAccessException, BadRequestException {
        int gameID = command.getGameID();
        String username = userService.authenticate(command.getAuthToken());
        GameData gameData = gameService.getGame(gameID);

        connectionManager.add(gameID, session);
        connectionManager.send(session, new LoadGameMessage(gameData.game()));

        String role;

        if (username.equals(gameData.whiteUsername())) {
            role = "white";
        } else if (username.equals(gameData.blackUsername())) {
            role = "black";
        } else {
            role = "an observer";
        }

        connectionManager.broadcast(gameID, new NotificationMessage(
                String.format("%s joined as %s", username, role)
        ), session);
    }

    private void makeMove(Session session, MakeMoveCommand command) {}

    private void leave(Session session, UserGameCommand command) {}

    private void resign(Session session, UserGameCommand command) {}
}
