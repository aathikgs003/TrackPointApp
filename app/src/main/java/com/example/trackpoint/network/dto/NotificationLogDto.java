package com.example.trackpoint.network.dto;

import com.google.gson.annotations.SerializedName;

public class NotificationLogDto {

    @SerializedName("id")
    private Long id;

    @SerializedName("notification_id")
    private String notificationId;

    @SerializedName("title")
    private String title;

    @SerializedName("message")
    private String message;

    @SerializedName("body")
    private String body;

    @SerializedName("category")
    private String category;

    @SerializedName("notification_type")
    private String notificationType;

    @SerializedName("is_read")
    private Boolean isRead;

    @SerializedName("timestamp")
    private String timestamp;

    @SerializedName("sent_at")
    private String sentAt;

    public NotificationLogDto() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNotificationId() {
        return notificationId != null ? notificationId : "";
    }

    public void setNotificationId(String notificationId) {
        this.notificationId = notificationId;
    }

    public String getTitle() {
        return title != null ? title : "TrackPoint Notification";
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        if (message != null && !message.isEmpty()) return message;
        if (body != null && !body.isEmpty()) return body;
        return "";
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getCategory() {
        if (category != null && !category.isEmpty()) return category;
        if (notificationType != null && !notificationType.isEmpty()) return notificationType;
        return "";
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isRead() {
        return isRead != null && isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    public String getTimestamp() {
        if (timestamp != null && !timestamp.isEmpty()) return timestamp;
        if (sentAt != null && !sentAt.isEmpty()) return sentAt;
        return "";
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
