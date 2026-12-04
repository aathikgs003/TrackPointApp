package com.example.trackpoint.network.dto;

import com.google.gson.annotations.SerializedName;

public class NotificationDto {

    @SerializedName("id")
    private Long id;

    @SerializedName("notification_id")
    private String notificationId;

    @SerializedName("title")
    private String title;

    @SerializedName("message")
    private String message;

    @SerializedName("category")
    private String category;

    @SerializedName("is_read")
    private boolean isRead;

    @SerializedName("timestamp")
    private String timestamp;

    public NotificationDto() {}

    public NotificationDto(Long id, String notificationId, String title, String message, String category, boolean isRead, String timestamp) {
        this.id = id;
        this.notificationId = notificationId;
        this.title = title;
        this.message = message;
        this.category = category;
        this.isRead = isRead;
        this.timestamp = timestamp;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(String notificationId) {
        this.notificationId = notificationId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
