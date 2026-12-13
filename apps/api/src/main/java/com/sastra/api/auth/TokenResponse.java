package com.sastra.api.auth;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, UsuarioResponse usuario) {

    public static TokenResponse de(String accessToken, long expiresIn, Desarrollador desarrollador) {
        return new TokenResponse(accessToken, "Bearer", expiresIn, UsuarioResponse.desde(desarrollador));
    }
}
