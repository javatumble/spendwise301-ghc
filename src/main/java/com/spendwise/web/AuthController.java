package com.spendwise.web;

import com.spendwise.security.AuthenticationFilter;
import com.spendwise.security.SessionUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Map<String, DemoUser> USERS = Map.of(
            "owner", new DemoUser("owner123", "OWNER"),
            "partner", new DemoUser("partner123", "CONTRIBUTOR"),
            "accountant", new DemoUser("accountant123", "VIEWER"));

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String username = request.username() == null ? "" : request.username().trim();
        DemoUser demoUser = USERS.get(username);
        if (demoUser == null || !demoUser.password().equals(request.password())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Username or password is incorrect."));
        }

        HttpSession previous = httpRequest.getSession(false);
        if (previous != null) {
            previous.invalidate();
        }
        HttpSession session = httpRequest.getSession(true);
        SessionUser user = new SessionUser(username, demoUser.role());
        session.setAttribute(AuthenticationFilter.SESSION_USER, user);
        session.setMaxInactiveInterval(30 * 60);
        return ResponseEntity.ok(user);
    }

    @GetMapping("/me")
    public SessionUser me(HttpSession session) {
        return (SessionUser) session.getAttribute(AuthenticationFilter.SESSION_USER);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.noContent().build();
    }

    public record LoginRequest(String username, String password) {
    }

    private record DemoUser(String password, String role) {
    }
}