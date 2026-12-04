package client;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketCommunicator extends Endpoint {
    private final Gson gson = new Gson();

    private final ServerMessageObserver observer;
    private final Session session;
    private volatile boolean closing;

    public WebSocketCommunicator(String serverUrl, ServerMessageObserver observer) throws ServerException {
        String url = serverUrl.replace("http", "ws") + "/ws";
        this.observer = observer;

        try {
            this.session = ContainerProvider.getWebSocketContainer().connectToServer(this, new URI(url));

            this.session.addMessageHandler(String.class, message -> {
                ServerMessage serverMessage = gson.fromJson(message, ServerMessage.class);
                ServerMessage.ServerMessageType serverMessageType = serverMessage.getServerMessageType();

                switch (serverMessageType) {
                    case LOAD_GAME -> this.observer.notify(gson.fromJson(message, LoadGameMessage.class));
                    case ERROR -> this.observer.notify(gson.fromJson(message, ErrorMessage.class));
                    case NOTIFICATION -> this.observer.notify(gson.fromJson(message, NotificationMessage.class));
                }
            });
        } catch (DeploymentException | IOException | URISyntaxException ex) {
            throw new ServerException(ServerException.Kind.UNREACHABLE, ex.getMessage(), ex);
        }
    }

    public void send(UserGameCommand command) throws ServerException {
        try {
            session.getBasicRemote().sendText(gson.toJson(command));
        } catch (IOException | IllegalStateException ex) {
            throw new ServerException(ServerException.Kind.UNREACHABLE, ex.getMessage(), ex);
        }
    }

    public void close() throws ServerException {
        try {
            closing = true;
            session.close();
        } catch (IOException ex) {
            throw new ServerException(ServerException.Kind.UNREACHABLE, ex.getMessage(), ex);
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
        // Required by Endpoint; setup happens in the constructor
    }

    @Override
    public void onClose(Session session, CloseReason closeReason) {
        if (!closing) {
            observer.notify(new ErrorMessage("Error: connection to the game was lost"));
        }
    }
}
