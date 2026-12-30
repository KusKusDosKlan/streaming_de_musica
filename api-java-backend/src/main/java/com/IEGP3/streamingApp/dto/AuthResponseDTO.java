package com.IEGP3.streamingApp.dto;

public record AuthResponseDTO(
    String accessToken, String refreshToken, long expiresIn, String tokenType, Account.View user) {}
