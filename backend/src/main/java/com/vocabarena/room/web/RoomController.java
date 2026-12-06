package com.vocabarena.room.web;

import com.vocabarena.identity.Account;
import com.vocabarena.question.TranslationDirection;
import com.vocabarena.room.Room;
import com.vocabarena.room.RoomConfig;
import com.vocabarena.room.RoomException;
import com.vocabarena.vocabulary.CefrLevel;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Private rooms (ADR-004), contract: docs/api/ROOM_API.md. Account ids are never sent to the other player. */
@RestController
@RequestMapping("/api/v1/rooms")
public class RoomController {

    private final RoomService rooms;

    public RoomController(RoomService rooms) {
        this.rooms = rooms;
    }

    record ConfigRequest(String topic, CefrLevel level, TranslationDirection direction) {
        RoomConfig toConfig() {
            return new RoomConfig(topic, level, direction);
        }
    }

    record JoinRequest(String code) {
    }

    record ReadyRequest(boolean ready) {
    }

    record PlayerView(String nickname, String avatarKey, boolean ready) {
    }

    record RoomView(String code, Room.State state, String you, PlayerView host, PlayerView guest, String topic,
                    CefrLevel level, TranslationDirection direction, boolean bothReady) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RoomView create(Authentication auth, @RequestBody ConfigRequest body) {
        return view(rooms.create(me(auth), body.toConfig()), me(auth));
    }

    @PostMapping("/join")
    RoomView join(Authentication auth, @RequestBody JoinRequest body) {
        return view(rooms.join(me(auth), body.code()), me(auth));
    }

    @GetMapping("/current")
    RoomView current(Authentication auth) {
        return view(rooms.current(me(auth)), me(auth));
    }

    @PutMapping("/current/config")
    RoomView configure(Authentication auth, @RequestBody ConfigRequest body) {
        return view(rooms.configure(me(auth), body.toConfig()), me(auth));
    }

    @PostMapping("/current/ready")
    RoomView ready(Authentication auth, @RequestBody ReadyRequest body) {
        return view(rooms.ready(me(auth), body.ready()), me(auth));
    }

    @PostMapping("/current/remove-guest")
    RoomView removeGuest(Authentication auth) {
        return view(rooms.removeGuest(me(auth)), me(auth));
    }

    @PostMapping("/current/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void leave(Authentication auth) {
        rooms.leave(me(auth));
    }

    private static UUID me(Authentication auth) {
        return UUID.fromString(auth.getName());
    }

    private RoomView view(Room room, UUID me) {
        UUID host = room.host();
        UUID guest = room.guest();
        RoomConfig c = room.config();
        return new RoomView(room.code(), room.state(), me.equals(host) ? "HOST" : "GUEST", player(room, host),
                guest == null ? null : player(room, guest), c.topic(), c.level(), c.direction(), room.bothReady());
    }

    private PlayerView player(Room room, UUID id) {
        Account a = rooms.account(id);
        return new PlayerView(a.nickname(), a.avatarKey(), room.isReady(id));
    }

    @ExceptionHandler(RoomException.class)
    ResponseEntity<Map<String, String>> roomError(RoomException e) {
        HttpStatus status = switch (e.reason()) {
            case NOT_FOUND, NOT_MEMBER -> HttpStatus.NOT_FOUND;
            case FULL, NOT_FULL -> HttpStatus.CONFLICT;
            case REMOVED, NOT_HOST -> HttpStatus.FORBIDDEN;
            case TOO_MANY_ATTEMPTS -> HttpStatus.TOO_MANY_REQUESTS;
        };
        return ResponseEntity.status(status).body(Map.of("error", e.reason().name()));
    }

    @ExceptionHandler(RoomService.ProfileRequiredException.class)
    ResponseEntity<Map<String, String>> profileRequired() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PROFILE_REQUIRED"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "INVALID_CONFIG"));
    }
}
