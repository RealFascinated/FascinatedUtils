package cc.fascinated.fascinatedutils.api.auth.json;

public record RefreshRequestDTO(String refreshToken, String retryId) {}
