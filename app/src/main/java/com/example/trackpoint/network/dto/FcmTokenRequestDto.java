package com.example.trackpoint.network.dto;

import com.google.gson.annotations.SerializedName;

public class FcmTokenRequestDto {

    @SerializedName("fcm_token")
    private String fcmToken;

    @SerializedName("device_info")
    private String deviceInfo;

    public FcmTokenRequestDto() {}

    public FcmTokenRequestDto(String fcmToken, String deviceInfo) {
        this.fcmToken = fcmToken;
        this.deviceInfo = deviceInfo;
    }

    public String getFcmToken() {
        return fcmToken;
    }

    public void setFcmToken(String fcmToken) {
        this.fcmToken = fcmToken;
    }

    public String getDeviceInfo() {
        return deviceInfo;
    }

    public void setDeviceInfo(String deviceInfo) {
        this.deviceInfo = deviceInfo;
    }
}
