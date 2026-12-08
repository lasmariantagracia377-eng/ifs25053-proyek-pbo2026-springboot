package org.delcom.ifs25053proyekpbo2026springboot.framework.auth;

import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import jakarta.servlet.http.Cookie;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.security.TokenSigner;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.UserUseCase;

import java.time.Duration;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Pengelola sesi login dan cookie bertanda tangan jajanku_auth di Vaadin.
 */
public class AuthSession {

    public static final String SESSION_USER_ID = "jajanku.userId";
    public static final String LOGGED_OUT_KEY = "jajanku.loggedOut";
    public static final String REMEMBER_COOKIE_NAME = "jajanku_auth";
    private static final Duration REMEMBER_TTL = Duration.ofDays(7);

    private final TokenSigner tokenSigner;
    private final UserUseCase userUseCase;
    private final boolean cookieSecure;

    public AuthSession(TokenSigner tokenSigner, UserUseCase userUseCase, boolean cookieSecure) {
        this.tokenSigner = tokenSigner;
        this.userUseCase = userUseCase;
        this.cookieSecure = cookieSecure;
    }

    public Optional<User> getCurrentUser() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return Optional.empty();
        }
        Object uidObj = session.getAttribute(SESSION_USER_ID);
        if (uidObj instanceof Integer uid) {
            return findUserSafe(uid);
        }
        if (Boolean.TRUE.equals(session.getAttribute(LOGGED_OUT_KEY))) {
            return Optional.empty();
        }
        Optional<User> restored = restoreFromCookie();
        restored.ifPresent(user -> session.setAttribute(SESSION_USER_ID, user.id()));
        return restored;
    }

    public boolean isLoggedIn() {
        return getCurrentUser().isPresent();
    }

    public boolean isAdmin() {
        return getCurrentUser().map(u -> u.role() == Role.ADMIN).orElse(false);
    }

    public void login(User user, boolean rememberMe) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_USER_ID, user.id());
            session.setAttribute(LOGGED_OUT_KEY, null);
        }
        if (rememberMe) {
            writeRememberCookie(tokenSigner.sign(user.id(), REMEMBER_TTL), (int) REMEMBER_TTL.toSeconds());
        } else {
            writeRememberCookie("", 0);
        }
    }

    public void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_USER_ID, null);
            session.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        }
        writeRememberCookie("", 0);
    }

    private Optional<User> restoreFromCookie() {
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request == null || request.getCookies() == null) {
            return Optional.empty();
        }
        for (Cookie cookie : request.getCookies()) {
            if (REMEMBER_COOKIE_NAME.equals(cookie.getName())) {
                OptionalInt uid = tokenSigner.verify(cookie.getValue());
                if (uid.isPresent()) {
                    return findUserSafe(uid.getAsInt());
                }
            }
        }
        return Optional.empty();
    }

    private Optional<User> findUserSafe(int userId) {
        try {
            return Optional.of(userUseCase.getById(userId));
        } catch (DomainException e) {
            return Optional.empty();
        }
    }

    private void writeRememberCookie(String value, int maxAgeSeconds) {
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response == null) {
            return;
        }
        Cookie cookie = new Cookie(REMEMBER_COOKIE_NAME, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setMaxAge(maxAgeSeconds);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }
}
