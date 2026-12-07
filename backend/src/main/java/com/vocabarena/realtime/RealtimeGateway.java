package com.vocabarena.realtime;

import com.vocabarena.battle.web.BattleService;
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
 * The {@code /ws} WebSocket (ADR-011). One account may have several tabs open.
 * Contracts: docs/api/ROOM_API.md#realtime and docs/api/BATTLE_API.md.
 */
@Component
public class RealtimeGateway extends TextWebSocketHandler {

    /** ADR-011 envelope. {@code matchId} is null for lobby events. */
    public record Envelope(int version, UUID eventId, String eventType, String matchId, long sequence,
                           String serverTimestamp, Object payload) {
    }

    private final Map<UUID, Map<String, WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    /** Client → server commands (ADR-011, docs/api/BATTLE_API.md). Unknown fields are ignored. */
    record Command(String type, String requestId, Integer questionNumber, String optionId, String characterId) {
        boolean validAnswer() {
            return "BATTLE_ANSWER_SUBMIT".equals(type) && requestId != null && !requestId.isBlank()
                    && requestId.length() <= 64 && questionNumber != null && optionId != null
                    && optionId.length() <= 64;
        }

        boolean validCharacter() {
            return ("CHARACTER_PICK".equals(type) || "CHARACTER_LOCK".equals(type)) && characterId != null
                    && characterId.length() <= 50;
        }
    }

    private final RoomService rooms;
    private final BattleService battles;
    private final JsonMapper json;

    public RealtimeGateway(RoomService rooms, BattleService battles, JsonMapper json) {
        this.rooms = rooms;
        this.battles = battles;
        this.json = json;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        UUID account = account(session);
        WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(session, 5_000, 64 * 1024);
        sessions.computeIfAbsent(account, k -> new ConcurrentHashMap<>()).put(session.getId(), safe);
        pushRoom(account, safe); // a (re)connecting client always starts from the current state
        battles.onConnect(account).forEach(m -> deliver(safe, m)); // ADR-003: reconnect resumes the match
    }

    // shortcut: no per-socket rate limit; the match rejects extra answers cheaply, add one if abuse shows up.
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        UUID account = account(session);
        Command command;
        try {
            command = json.readValue(message.getPayload(), Command.class);
        } catch (RuntimeException e) {
            command = null;
        }
        if (command != null && command.validCharacter()) {
            battles.selectCharacter(account, command.characterId(), "CHARACTER_LOCK".equals(command.type()));
            return;
        }
        if (command == null || !command.validAnswer()) {
            WebSocketSession safe = sessions.getOrDefault(account, Map.of()).get(session.getId());
            if (safe != null) {
                send(safe, "COMMAND_REJECTED", null, Map.of("reason", "INVALID_COMMAND"));
            }
            return;
        }
        battles.submit(account, command.requestId(), command.questionNumber(), command.optionId());
    }

    @EventListener
    public void onBattleMessages(BattleService.BattleMessages event) {
        for (BattleService.Outgoing message : event.messages()) {
            for (WebSocketSession session : sessions.getOrDefault(message.to(), Map.of()).values()) {
                deliver(session, message);
            }
        }
    }

    private synchronized void deliver(WebSocketSession session, BattleService.Outgoing message) {
        send(session, message.eventType(), message.matchId(), message.payload());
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
        send(session, view.isPresent() ? "ROOM_UPDATED" : "ROOM_LEFT", null, view.orElse(null));
    }

    private void send(WebSocketSession session, String type, UUID matchId, Object payload) {
        try {
            session.sendMessage(new TextMessage(json.writeValueAsString(new Envelope(1, UUID.randomUUID(), type,
                    matchId == null ? null : matchId.toString(), sequence.incrementAndGet(), Instant.now().toString(),
                    payload))));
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
