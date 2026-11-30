package com.donaton.bff.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class JwtRoleConverter
        implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final String rolesClaim;

    public JwtRoleConverter() {
        this("roles");
    }

    public JwtRoleConverter(String rolesClaim) {

        if (!List.of("roles", "cognito:groups").contains(rolesClaim)) {
            throw new IllegalArgumentException(
                    "Atributo de roles no soportado");
        }

        this.rolesClaim = rolesClaim;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {

        List<String> roles =
                jwt.getClaimAsStringList(rolesClaim);

        if (roles == null || roles.isEmpty()) {
            return Collections.emptyList();
        }

        return roles.stream()
                .filter(role -> role != null && !role.isBlank())
                .distinct()
                .map(role -> new SimpleGrantedAuthority(
                        "ROLE_" + role))
                .collect(Collectors.toList());
    }
}
