package com.vocabarena.identity.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

/** Puts an account into the HTTP session. The principal name is always the account id. */
@Component
public class SessionLogin {

    private final SecurityContextRepository repository;

    public SessionLogin(SecurityContextRepository repository) {
        this.repository = repository;
    }

    public void signIn(UUID accountId, HttpServletRequest request, HttpServletResponse response) {
        request.getSession(true);
        request.changeSessionId(); // session-fixation protection
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(accountId.toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
        SecurityContextHolder.setContext(context);
        repository.saveContext(context, request, response);
    }
}
