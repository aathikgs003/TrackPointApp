package com.example.trackpoint.network.dto;

import com.google.gson.annotations.SerializedName;

public class AttendanceSummaryDto {

    @SerializedName("success")
    private boolean success;

    @SerializedName("role")
    private String role;

    @SerializedName("dateKey")
    private String dateKey;

    @SerializedName(value = "presentCount", alternate = {"present_count"})
    private int presentCount;

    @SerializedName(value = "absentCount", alternate = {"absent_count"})
    private int absentCount;

    @SerializedName(value = "totalMarkedCount", alternate = {"total_records", "total_marked_count"})
    private int totalMarkedCount;

    @SerializedName(value = "attendancePercentage", alternate = {"percentage"})
    private double attendancePercentage;

    @SerializedName(value = "percentageText", alternate = {"percentage_text"})
    private String percentageText;

    public AttendanceSummaryDto() {}

    public AttendanceSummaryDto(boolean success, String role, String dateKey, int presentCount, int absentCount, int totalMarkedCount, double attendancePercentage, String percentageText) {
        this.success = success;
        this.role = role;
        this.dateKey = dateKey;
        this.presentCount = presentCount;
        this.absentCount = absentCount;
        this.totalMarkedCount = totalMarkedCount;
        this.attendancePercentage = attendancePercentage;
        this.percentageText = percentageText;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getDateKey() {
        return dateKey;
    }

    public void setDateKey(String dateKey) {
        this.dateKey = dateKey;
    }

    public int getPresentCount() {
        return presentCount;
    }

    public void setPresentCount(int presentCount) {
        this.presentCount = presentCount;
    }

    public int getAbsentCount() {
        return absentCount;
    }

    public void setAbsentCount(int absentCount) {
        this.absentCount = absentCount;
    }

    public int getTotalMarkedCount() {
        return totalMarkedCount;
    }

    public void setTotalMarkedCount(int totalMarkedCount) {
        this.totalMarkedCount = totalMarkedCount;
    }

    public double getAttendancePercentage() {
        return attendancePercentage;
    }

    public void setAttendancePercentage(double attendancePercentage) {
        this.attendancePercentage = attendancePercentage;
    }

    public String getPercentageText() {
        return percentageText != null ? percentageText : (attendancePercentage + "%");
    }

    public void setPercentageText(String percentageText) {
        this.percentageText = percentageText;
    }
}
