package client;

import chess.ChessGame;
import chess.ChessMove;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import model.GameSummary;
import request.CreateGameRequest;
import request.JoinGameRequest;
import request.LoginRequest;
import request.RegisterRequest;
import result.CreateGameResult;
import result.ListGamesResult;
import result.LoginResult;
import result.RegisterResult;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.List;

public class ServerFacade {
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final Gson gson = new Gson();
    private WebSocketCommunicator communicator;

    private final String serverUrl;
    private String authToken;
    private Integer gameID;
    private ChessGame.TeamColor playerColor;

    private record ErrorBody(String message) {}

    public ServerFacade(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    public boolean isLoggedIn() {
        return authToken != null;
    }

    public void register(String username, String password, String email) throws ServerException {
        RegisterRequest request = new RegisterRequest(username, password, email);

        authToken = send("POST", "/user", request, RegisterResult.class).authToken();
    }

    public void login(String username, String password) throws ServerException {
        LoginRequest request = new LoginRequest(username, password);

        authToken = send("POST", "/session", request, LoginResult.class).authToken();
    }

    public void logout() throws ServerException {
        send("DELETE", "/session", null);

        authToken = null;
    }

    public int createGame(String gameName) throws ServerException {
        return send("POST", "/game", new CreateGameRequest(gameName), CreateGameResult.class).gameID();
    }

    public List<GameSummary> listGames() throws ServerException {
        return List.copyOf(send("GET", "/game", null, ListGamesResult.class).games());
    }

    public void joinGame(int gameID, ChessGame.TeamColor color) throws ServerException {
        send("PUT", "/game", new JoinGameRequest(color, gameID));
    }

    public void clear() throws ServerException {
        send("DELETE", "/db", null);
    }

    public void connect(int gameID, ChessGame.TeamColor color, ServerMessageObserver observer) throws ServerException {
        communicator = new WebSocketCommunicator(serverUrl, observer);
        this.gameID = gameID;
        this.playerColor = color;

        sendCommand(UserGameCommand.CommandType.CONNECT);
    }

    public void makeMove(ChessMove move) throws ServerException {
        communicator.send(new MakeMoveCommand(authToken, gameID, move));
    }

    public void leave() throws ServerException {
        try {
            sendCommand(UserGameCommand.CommandType.LEAVE);
            communicator.close();
        } finally {
            communicator = null;
            gameID = null;
            playerColor = null;
        }
    }

    public void resign() throws ServerException {
        sendCommand(UserGameCommand.CommandType.RESIGN);
    }

    public boolean isInGame() {
        return communicator != null;
    }

    public ChessGame.TeamColor getPerspective() {
        return playerColor == null
                ? ChessGame.TeamColor.WHITE
                : playerColor;
    }

    private <T> T send(String method, String path, Object body, Class<T> responseType) throws ServerException {
        T result = gson.fromJson(send(method, path, body), responseType);

        if (result == null) {
            throw new ServerException(ServerException.Kind.SERVER_ERROR, "Error: the server sent an empty response");
        }

        return result;
    }

    private String send(String method, String path, Object body) throws ServerException {
        HttpResponse<String> response;

        try {
            response = HTTP_CLIENT.send(buildRequest(method, path, body), BodyHandlers.ofString());
        } catch (IOException ex) {
            throw new ServerException(ServerException.Kind.UNREACHABLE, "Could not reach the server", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();

            throw new ServerException(ServerException.Kind.UNREACHABLE, "The request was interrupted", ex);
        }

        int status = response.statusCode();

        if (status / 100 != 2) {
            if (status == 401) {
                authToken = null;
            }

            throw new ServerException(kindFor(status), errorMessage(response));
        }

        return response.body();
    }

    private void sendCommand(UserGameCommand.CommandType type) throws ServerException {
        communicator.send(new UserGameCommand(type, authToken, gameID));
    }

    private HttpRequest buildRequest(String method, String path, Object body) {
        BodyPublisher publisher = body == null
                ? BodyPublishers.noBody()
                : BodyPublishers.ofString(gson.toJson(body));
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .timeout(TIMEOUT)
                .method(method, publisher)
                .header("Content-Type", "application/json");

        if (authToken != null) {
            builder.header("authorization", authToken);
        }

        return builder.build();
    }

    private static ServerException.Kind kindFor(int status) {
        return switch (status) {
            case 400 -> ServerException.Kind.BAD_REQUEST;
            case 401 -> ServerException.Kind.UNAUTHORIZED;
            case 403 -> ServerException.Kind.ALREADY_TAKEN;
            default -> ServerException.Kind.SERVER_ERROR;
        };
    }

    private String errorMessage(HttpResponse<String> response) {
        try {
            ErrorBody error = gson.fromJson(response.body(), ErrorBody.class);

            if (error != null && error.message() != null) {
                return error.message();
            }
        } catch (JsonSyntaxException ignored) {
            // Fall through to the generic message.
        }

        return "Error: server returned " + response.statusCode();
    }
}
