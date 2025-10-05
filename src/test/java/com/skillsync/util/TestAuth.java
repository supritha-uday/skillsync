package com.skillsync.util;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

/**
 * Small helper to inject Authentication into MockMvc requests.
 */
public class TestAuth {

    public static RequestPostProcessor admin() {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "admin", "password",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
        return authentication(auth);
    }

    public static RequestPostProcessor user() {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "user", "password",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        return authentication(auth);
    }
}
