package handler;

import chess.ChessGame;
import chess.ChessMove;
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

import java.util.concurrent.TimeUnit;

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
        ctx.disableAutomaticPings();
    }

    @Override
    public void handleConnect(@NotNull WsConnectContext ctx) throws Exception {
        LOG.info("socket connected");
        ctx.enableAutomaticPings(15, TimeUnit.SECONDS);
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

        ChessGame.TeamColor color = gameData.colorForUsername(username);
        String role;

        if (color == ChessGame.TeamColor.WHITE) {
            role = "white";
        } else if (color == ChessGame.TeamColor.BLACK) {
            role = "black";
        } else {
            role = "an observer";
        }

        connectionManager.broadcast(gameID, new NotificationMessage(
                String.format("%s joined as %s", username, role)
        ), session);
    }

    private void makeMove(Session session, MakeMoveCommand command) throws UnauthorizedException, DataAccessException, BadRequestException {
        int gameID = command.getGameID();
        ChessMove move = command.getMove();
        String username = userService.authenticate(command.getAuthToken());
        GameData gameData = gameService.makeMove(username, gameID, move);
        ChessGame game = gameData.game();

        connectionManager.broadcast(gameID, new LoadGameMessage(game), null);
        connectionManager.broadcast(gameID, new NotificationMessage(
                String.format("%s moved %s", username, move)
        ), session);

        ChessGame.TeamColor opponentColor = game.getTeamTurn();
        String opponentUsername = gameData.usernameForColor(opponentColor);

        if (opponentUsername == null) {
            opponentUsername = opponentColor.toString().toLowerCase();
        }

        if (game.isInCheckmate(opponentColor)) {
            connectionManager.broadcast(gameID, new NotificationMessage(
                    String.format("%s is in checkmate", opponentUsername)
            ), null);
        } else if (game.isInStalemate(opponentColor)) {
            connectionManager.broadcast(gameID, new NotificationMessage("the game has reached a stalemate"), null);
        } else if (game.isInCheck(opponentColor)) {
            connectionManager.broadcast(gameID, new NotificationMessage(
                    String.format("%s is in check", opponentUsername)
            ), null);
        }
    }

    private void leave(Session session, UserGameCommand command) throws UnauthorizedException, DataAccessException, BadRequestException {
        int gameID = command.getGameID();
        String username = userService.authenticate(command.getAuthToken());

        gameService.leaveGame(username, gameID);
        connectionManager.remove(gameID, session);
        connectionManager.broadcast(gameID, new NotificationMessage(
                String.format("%s left the game", username)
        ), session);
    }

    private void resign(Session session, UserGameCommand command) throws UnauthorizedException, DataAccessException, BadRequestException {
        int gameID = command.getGameID();
        String username = userService.authenticate(command.getAuthToken());

        gameService.resign(username, gameID);
        connectionManager.broadcast(gameID, new NotificationMessage(
                String.format("%s resigned the game", username)
        ), null);
    }
}
