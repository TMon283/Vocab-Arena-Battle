package com.vocabarena.realtime;

import com.vocabarena.room.web.RoomService;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.json.JsonMapper;

/**
 * Server → client pushes over {@code /ws} (ADR-011). One account may have several tabs open.
 * Contract: docs/api/ROOM_API.md#realtime. Client → server commands arrive with the battle (M5).
 */
@Component
public class RealtimeGateway extends TextWebSocketHandler {

    /** ADR-011 envelope. {@code matchId} is null for lobby events. */
    public record Envelope(int version, UUID eventId, String eventType, String matchId, long sequence,
                           String serverTimestamp, Object payload) {
    }

    private final Map<UUID, Map<String, WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    private final RoomService rooms;
    private final JsonMapper json;

    public RealtimeGateway(RoomService rooms, JsonMapper json) {
        this.rooms = rooms;
        this.json = json;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        UUID account = account(session);
        WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(session, 5_000, 64 * 1024);
        sessions.computeIfAbsent(account, k -> new ConcurrentHashMap<>()).put(session.getId(), safe);
        pushRoom(account, safe); // a (re)connecting client always starts from the current state
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.computeIfPresent(account(session), (k, open) -> {
            open.remove(session.getId());
            return open.isEmpty() ? null : open;
        });
    }

    @EventListener
    public void onRoomsChanged(RoomService.RoomsChanged event) {
        for (UUID account : event.accounts()) {
            for (WebSocketSession session : sessions.getOrDefault(account, Map.of()).values()) {
                pushRoom(account, session);
            }
        }
    }

    // synchronized: the state is read and sent in one step, so the last message always carries the newest state.
    private synchronized void pushRoom(UUID account, WebSocketSession session) {
        var view = rooms.viewFor(account);
        send(session, view.isPresent() ? "ROOM_UPDATED" : "ROOM_LEFT", view.orElse(null));
    }

    private void send(WebSocketSession session, String type, Object payload) {
        try {
            session.sendMessage(new TextMessage(json.writeValueAsString(new Envelope(1, UUID.randomUUID(), type,
                    null, sequence.incrementAndGet(), Instant.now().toString(), payload))));
        } catch (IOException | RuntimeException e) {
            try {
                session.close(CloseStatus.SERVER_ERROR);
            } catch (IOException ignored) {
                // already gone; afterConnectionClosed cleans up
            }
        }
    }

    // The handshake is behind Spring Security, so the principal is always the signed-in account id.
    private static UUID account(WebSocketSession session) {
        return UUID.fromString(session.getPrincipal().getName());
    }
}
