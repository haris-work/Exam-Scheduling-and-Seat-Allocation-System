package security;

public record UserSession(UserRole role, String userId, String displayName) {}
