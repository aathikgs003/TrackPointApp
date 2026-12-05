package com.example.trackpoint.network.dto;

import com.google.gson.annotations.SerializedName;

public class UnreadCountDto {

    @SerializedName("unread_count")
    private Integer unreadCount;

    @SerializedName("unreadCount")
    private Integer unreadCountAlt;

    public UnreadCountDto() {}

    public int getUnreadCount() {
        if (unreadCount != null) return unreadCount;
        if (unreadCountAlt != null) return unreadCountAlt;
        return 0;
    }

    public void setUnreadCount(int unreadCount) {
        this.unreadCount = unreadCount;
    }
}
