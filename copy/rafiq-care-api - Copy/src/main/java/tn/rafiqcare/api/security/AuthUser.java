package tn.rafiqcare.api.security;

import java.util.UUID;

/**
 * Identité extraite du jeton JWT : le user_pid (pseudonyme) et le rôle.
 * Aucune donnée personnelle (téléphone, nom) ne circule dans le jeton.
 */
public record AuthUser(UUID userPid, String role) {}
