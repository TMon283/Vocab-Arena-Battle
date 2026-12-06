package com.vocabarena.identity.web;

import com.vocabarena.identity.Account;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/** After Google sign-in: keep only the subject id (ADR-002), switch to our own session principal, back to the app. */
@Component
public class GoogleLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final AccountService accounts;
    private final SessionLogin sessions;

    public GoogleLoginSuccessHandler(AccountService accounts, SessionLogin sessions) {
        this.accounts = accounts;
        this.sessions = sessions;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OidcUser google = (OidcUser) authentication.getPrincipal();
        Account account = accounts.signInWithGoogle(google.getSubject());
        sessions.signIn(account.id(), request, response);
        response.sendRedirect(account.needsProfile() ? "/profile" : "/");
    }
}
