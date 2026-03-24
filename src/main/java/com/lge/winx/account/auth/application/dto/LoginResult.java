package com.lge.winx.account.auth.application.dto;

public record LoginResult(String accessToken, String refreshToken, String redirectUrl) {}
