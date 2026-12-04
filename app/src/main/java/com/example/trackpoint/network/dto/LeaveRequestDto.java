package com.example.trackpoint.network.dto;

import com.google.gson.annotations.SerializedName;

public class LeaveRequestDto {

    @SerializedName("id")
    private Long id;

    @SerializedName("register_number")
    private String registerNumber;

    @SerializedName("student_name")
    private String studentName;

    @SerializedName("assigned_admin")
    private String assignedAdmin;

    @SerializedName("leave_date")
    private String leaveDate;

    @SerializedName("reason")
    private String reason;

    @SerializedName("status")
    private String status;

    @SerializedName("admin_remark")
    private String adminRemark;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("updated_at")
    private String updatedAt;

    public LeaveRequestDto() {}

    public LeaveRequestDto(String leaveDate, String reason) {
        this.leaveDate = leaveDate;
        this.reason = reason;
        this.status = "PENDING";
    }

    public LeaveRequestDto(Long id, String registerNumber, String studentName, String assignedAdmin, String leaveDate, String reason, String status, String adminRemark, String createdAt, String updatedAt) {
        this.id = id;
        this.registerNumber = registerNumber;
        this.studentName = studentName;
        this.assignedAdmin = assignedAdmin;
        this.leaveDate = leaveDate;
        this.reason = reason;
        this.status = status;
        this.adminRemark = adminRemark;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRegisterNumber() {
        return registerNumber;
    }

    public void setRegisterNumber(String registerNumber) {
        this.registerNumber = registerNumber;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getAssignedAdmin() {
        return assignedAdmin;
    }

    public void setAssignedAdmin(String assignedAdmin) {
        this.assignedAdmin = assignedAdmin;
    }

    public String getLeaveDate() {
        return leaveDate;
    }

    public void setLeaveDate(String leaveDate) {
        this.leaveDate = leaveDate;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status != null ? status : "PENDING";
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAdminRemark() {
        return adminRemark != null ? adminRemark : "";
    }

    public void setAdminRemark(String adminRemark) {
        this.adminRemark = adminRemark;
    }

    public String getCreatedAt() {
        return createdAt != null ? createdAt : "";
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt != null ? updatedAt : "";
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
