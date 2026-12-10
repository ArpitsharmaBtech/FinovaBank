package com.finova.security;

import com.finova.enums.Role;

import java.util.Date;

/** Authenticated principal built from a verified JWT. */
public record AuthUser(Long id, Role role, String jti, Date expiry) {
}
