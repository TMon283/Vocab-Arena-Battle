package com.vocabarena.room.web;

import com.vocabarena.question.TranslationDirection;
import com.vocabarena.room.RoomConfig;
import com.vocabarena.room.RoomException;
import com.vocabarena.room.web.RoomService.RoomView;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RoomView create(Authentication auth, @RequestBody ConfigRequest body) {
        return rooms.create(me(auth), body.toConfig());
    }

    @PostMapping("/join")
    RoomView join(Authentication auth, @RequestBody JoinRequest body) {
        return rooms.join(me(auth), body.code());
    }

    @GetMapping("/current")
    RoomView current(Authentication auth) {
        return rooms.current(me(auth));
    }

    @PutMapping("/current/config")
    RoomView configure(Authentication auth, @RequestBody ConfigRequest body) {
        return rooms.configure(me(auth), body.toConfig());
    }

    @PostMapping("/current/ready")
    RoomView ready(Authentication auth, @RequestBody ReadyRequest body) {
        return rooms.ready(me(auth), body.ready());
    }

    @PostMapping("/current/remove-guest")
    RoomView removeGuest(Authentication auth) {
        return rooms.removeGuest(me(auth));
    }

    @PostMapping("/current/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void leave(Authentication auth) {
        rooms.leave(me(auth));
    }

    private static UUID me(Authentication auth) {
        return UUID.fromString(auth.getName());
    }

    @ExceptionHandler(RoomException.class)
    ResponseEntity<Map<String, String>> roomError(RoomException e) {
        HttpStatus status = switch (e.reason()) {
            case NOT_FOUND, NOT_MEMBER -> HttpStatus.NOT_FOUND;
            case FULL, NOT_FULL, IN_MATCH -> HttpStatus.CONFLICT;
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
