package com.itm.space.backendresources.security;


import com.itm.space.backendresources.annotation.WithMockJwt;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.util.Arrays;
import java.util.stream.Collectors;

public class WithMockJwtSecurityContextFactory implements WithSecurityContextFactory<WithMockJwt> {
    @Override
    public SecurityContext createSecurityContext(WithMockJwt annotation) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();

        Jwt jwt = Jwt.withTokenValue("mock-token")
                .header("alg", "none")
                .claim("sub", annotation.username())
                .claim("preferred_username", annotation.username())
                .claim("scope", String.join(" ", annotation.authorities()))
                .build();

        JwtAuthenticationToken authentication = new JwtAuthenticationToken(
                jwt,
                Arrays.stream(annotation.authorities())
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toList())
        );

        context.setAuthentication(authentication);
        return context;
    }
}
