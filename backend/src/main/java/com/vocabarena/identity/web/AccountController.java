package com.vocabarena.identity.web;

import com.vocabarena.identity.Account;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Accounts API, contract: docs/api/AUTH_API.md. Passwords and hashes are never returned. */
@RestController
public class AccountController {

    private final AccountService accounts;
    private final SessionLogin sessions;

    public AccountController(AccountService accounts, SessionLogin sessions) {
        this.accounts = accounts;
        this.sessions = sessions;
    }

    record RegisterRequest(String loginName, String password, String nickname, String avatarKey) {
    }

    record LoginRequest(String loginName, String password) {
    }

    record ProfileRequest(String nickname, String avatarKey) {
    }

    record MeView(String id, String nickname, String avatarKey, String provider, boolean needsProfile) {
        static MeView of(Account a) {
            return new MeView(a.id().toString(), a.nickname(), a.avatarKey(), a.provider(), a.needsProfile());
        }
    }

    /** The SPA reads this token and sends it back in the given header on every POST/PUT. */
    @GetMapping("/api/v1/auth/csrf")
    Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @PostMapping("/api/v1/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    MeView register(@RequestBody RegisterRequest body, HttpServletRequest request, HttpServletResponse response) {
        Account account = accounts.register(body.loginName(), body.password(), body.nickname(), body.avatarKey());
        sessions.signIn(account.id(), request, response);
        return MeView.of(account);
    }

    @PostMapping("/api/v1/auth/login")
    MeView login(@RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        Account account = accounts.login(body.loginName(), body.password());
        sessions.signIn(account.id(), request, response);
        return MeView.of(account);
    }

    @PostMapping("/api/v1/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    @GetMapping("/api/v1/me")
    MeView me(Authentication auth) {
        return MeView.of(accounts.get(UUID.fromString(auth.getName())));
    }

    @PutMapping("/api/v1/me/profile")
    MeView updateProfile(Authentication auth, @RequestBody ProfileRequest body) {
        return MeView.of(accounts.updateProfile(UUID.fromString(auth.getName()), body.nickname(), body.avatarKey()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<Map<String, String>> taken() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "login name is already taken"));
    }

    @ExceptionHandler(AccountService.LoginFailedException.class)
    ResponseEntity<Map<String, String>> loginFailed(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(AccountService.TooManyAttemptsException.class)
    ResponseEntity<Map<String, String>> tooMany(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<Map<String, String>> gone() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "please sign in again"));
    }
}
