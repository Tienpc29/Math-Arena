package vn.ptit.matharena.security;
public record PlayerPrincipal(long id, String username, String role, int authVersion) {}
