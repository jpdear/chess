package handler;

import io.javalin.websocket.*;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.GameService;
import service.UserService;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private static final Logger LOG = LoggerFactory.getLogger(WebSocketHandler.class);

    private final UserService userService;
    private final GameService gameService;
    private final ConnectionManager connectionManager = new ConnectionManager();

    public WebSocketHandler(UserService userService, GameService gameService) {
        this.userService = userService;
        this.gameService = gameService;
    }

    @Override
    public void handleClose(@NotNull WsCloseContext wsCloseContext) throws Exception {
        LOG.info("socket closed");
        connectionManager.remove(wsCloseContext.session);
    }

    @Override
    public void handleConnect(@NotNull WsConnectContext wsConnectContext) throws Exception {
        LOG.info("socket connected");
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext wsMessageContext) throws Exception {
        LOG.debug(wsMessageContext.message());

        wsMessageContext.send(wsMessageContext.message());
    }
}
