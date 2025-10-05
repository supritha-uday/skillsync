package com.skillsync.dto;
public class AccessTokenResponse {
    private String accessToken;
    private String refreshToken; // optional: when rotation returns new refresh token
    public AccessTokenResponse(String accessToken, String refreshToken){
        this.accessToken = accessToken; this.refreshToken = refreshToken;
    }
    public String getAccessToken(){ return accessToken; }
    public String getRefreshToken(){ return refreshToken; }
}
