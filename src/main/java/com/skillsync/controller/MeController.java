package com.skillsync.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class MeController {

    @GetMapping("/me")
    public Map<String, Object> me(Authentication auth) {
        if (auth == null) {
            return Map.of(
                    "principal", null,
                    "name", null,
                    "authorities", java.util.List.of(),
                    "isAuthenticated", false
            );
        }

        return Map.of(
                "principal", auth.getPrincipal(),
                "name", auth.getName(),
                "authorities", auth.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toList()),
                "isAuthenticated", auth.isAuthenticated()
        );
    }
}
