package handler;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private static final Logger LOG = LoggerFactory.getLogger(ConnectionManager.class);

    private final Gson gson = new Gson();
    private final ConcurrentHashMap<Integer, Set<Session>> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Session, Integer> gameBySession = new ConcurrentHashMap<>();

    public void add(Integer gameID, Session session) {
        Set<Session> existingSessions = sessions.computeIfAbsent(gameID, id -> ConcurrentHashMap.newKeySet());

        existingSessions.add(session);
        gameBySession.put(session, gameID);
    }

    public void remove(Integer gameID, Session session) {
        Set<Session> existingSessions = sessions.get(gameID);

        if (existingSessions != null) {
            existingSessions.remove(session);
            gameBySession.remove(session);
        }
    }

    public void remove(Session session) {
        Integer gameID = gameBySession.get(session);

        if (gameID != null) {
            remove(gameID, session);
        }
    }

    public void send(Session session, ServerMessage serverMessage) {
        if (session.isOpen()) {
            try {
                session.getRemote().sendString(gson.toJson(serverMessage));
            } catch (IOException ex) {
                LOG.warn("Failed to send message", ex);
                remove(session);
            }
        }
    }

    public void broadcast(Integer gameID, ServerMessage serverMessage, Session exclude) {
        for (Session session : sessions.getOrDefault(gameID, Set.of())) {
            if (session != exclude) {
                send(session, serverMessage);
            }
        }
    }
}
