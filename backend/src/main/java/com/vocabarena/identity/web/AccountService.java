package com.vocabarena.identity.web;

import com.vocabarena.identity.Account;
import com.vocabarena.identity.AccountRules;
import com.vocabarena.identity.AttemptLimiter;
import com.vocabarena.identity.jdbc.AccountRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

    /** Thrown for a wrong login name or password; the message never says which one. */
    public static class LoginFailedException extends RuntimeException {
        LoginFailedException() {
            super("wrong login name or password");
        }
    }

    public static class TooManyAttemptsException extends RuntimeException {
        TooManyAttemptsException() {
            super("too many failed attempts, try again later");
        }
    }

    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final AttemptLimiter failedLogins = new AttemptLimiter(5, Duration.ofMinutes(15));
    private final String dummyHash; // keeps "unknown login name" as slow as "wrong password"

    public AccountService(AccountRepository accounts, PasswordEncoder encoder) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.dummyHash = encoder.encode("not-a-real-password");
    }

    // shortcut: no registration rate limit yet; behind the Next.js proxy all clients share one IP, so per-IP limiting
    // needs trusted forwarded headers (M9 hosting, ADR-006).
    public Account register(String loginName, String password, String nickname, String avatarKey) {
        String login = AccountRules.loginName(loginName);
        if (!AccountRules.passwordOk(password)) {
            throw new IllegalArgumentException("password must be 8-72 bytes");
        }
        UUID id = UUID.randomUUID();
        accounts.insertLocal(id, login, encoder.encode(password), AccountRules.nickname(nickname),
                AccountRules.avatar(avatarKey));
        return get(id);
    }

    public Account login(String loginName, String password) {
        String key = loginName == null ? "" : loginName.strip().toLowerCase(java.util.Locale.ROOT);
        if (failedLogins.isBlocked(key, Instant.now())) {
            throw new TooManyAttemptsException();
        }
        Optional<Account> account = accounts.findByLoginName(key);
        boolean ok = encoder.matches(password == null ? "" : password,
                account.map(Account::passwordHash).orElse(dummyHash)) && account.isPresent();
        if (!ok) {
            failedLogins.recordFailure(key, Instant.now());
            throw new LoginFailedException();
        }
        failedLogins.recordSuccess(key);
        return account.get();
    }

    public Account signInWithGoogle(String googleSub) {
        if (googleSub == null || googleSub.isBlank()) {
            throw new IllegalArgumentException("missing Google subject");
        }
        return accounts.findOrCreateGoogle(googleSub);
    }

    public Account updateProfile(UUID id, String nickname, String avatarKey) {
        accounts.updateProfile(id, AccountRules.nickname(nickname), AccountRules.avatar(avatarKey));
        return get(id);
    }

    public Account get(UUID id) {
        return accounts.findById(id).orElseThrow(() -> new NoSuchElementException("account not found"));
    }
}
