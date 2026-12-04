package com.example.trackpoint.repository;

import android.content.Context;
import android.net.Uri;
import com.example.trackpoint.S3StorageManager;
import com.example.trackpoint.network.ApiClient;
import com.example.trackpoint.network.TrackPointApiService;
import com.example.trackpoint.network.dto.AnnouncementDto;
import com.example.trackpoint.network.dto.AttendanceDto;
import com.example.trackpoint.network.dto.ChangePasswordRequestDto;
import com.example.trackpoint.network.dto.DailyActivityDto;
import com.example.trackpoint.network.dto.DepartmentDto;
import com.example.trackpoint.network.dto.GenericResponseDto;
import com.example.trackpoint.network.dto.LoginRequestDto;
import com.example.trackpoint.network.dto.LoginResponseDto;
import com.example.trackpoint.network.dto.StaffAdminDto;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.network.dto.SuperAdminDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TrackPointRepository {

    private static TrackPointRepository instance;
    private final TrackPointApiService apiService;
    private final S3StorageManager s3Manager;

    public interface RepositoryCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }

    public TrackPointRepository(Context context) {
        this.apiService = ApiClient.getApiService(context);
        this.s3Manager = S3StorageManager.getInstance(context);
    }

    public static synchronized TrackPointRepository getInstance(Context context) {
        if (instance == null) {
            instance = new TrackPointRepository(context.getApplicationContext());
        }
        return instance;
    }

    // --- AUTHENTICATION ---

    public void login(String email, String password, String role, RepositoryCallback<LoginResponseDto> callback) {
        LoginRequestDto request = new LoginRequestDto(email, password, role);
        apiService.login(request).enqueue(new Callback<LoginResponseDto>() {
            @Override
            public void onResponse(Call<LoginResponseDto> call, Response<LoginResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Invalid credentials or server error (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<LoginResponseDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void logout(String refreshToken, RepositoryCallback<Void> callback) {
        java.util.Map<String, String> body = new java.util.HashMap<>();
        if (refreshToken != null) body.put("refreshToken", refreshToken);
        apiService.logout(body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (callback != null) callback.onSuccess(null);
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (callback != null) callback.onSuccess(null);
            }
        });
    }

    public void changePassword(String currentPassword, String newPassword, RepositoryCallback<GenericResponseDto> callback) {
        ChangePasswordRequestDto request = new ChangePasswordRequestDto(currentPassword, newPassword);
        apiService.changePassword(request).enqueue(new Callback<GenericResponseDto>() {
            @Override
            public void onResponse(Call<GenericResponseDto> call, Response<GenericResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    String errorMessage = "Failed to change password (" + response.code() + ")";
                    try {
                        if (response.errorBody() != null) {
                            String errStr = response.errorBody().string();
                            com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(errStr).getAsJsonObject();
                            if (json.has("message")) {
                                errorMessage = json.get("message").getAsString();
                            } else if (json.has("error")) {
                                errorMessage = json.get("error").getAsString();
                            }
                        }
                    } catch (Exception ignored) {}
                    if (callback != null) callback.onError(new Exception(errorMessage));
                }
            }

            @Override
            public void onFailure(Call<GenericResponseDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t != null && t.getMessage() != null ? t.getMessage() : "Network error"));
            }
        });
    }

    // --- ANNOUNCEMENTS ---

    public void getAnnouncements(String targetRole, RepositoryCallback<List<AnnouncementDto>> callback) {
        apiService.getAnnouncements(targetRole).enqueue(new Callback<List<AnnouncementDto>>() {
            @Override
            public void onResponse(Call<List<AnnouncementDto>> call, Response<List<AnnouncementDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Failed to fetch announcements (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<AnnouncementDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void postAnnouncement(AnnouncementDto announcement, RepositoryCallback<AnnouncementDto> callback) {
        apiService.postAnnouncement(announcement).enqueue(new Callback<AnnouncementDto>() {
            @Override
            public void onResponse(Call<AnnouncementDto> call, Response<AnnouncementDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Failed to post announcement (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<AnnouncementDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    // --- STUDENTS ---

    public void getAllStudents(RepositoryCallback<List<StudentDto>> callback) {
        apiService.getAllStudents().enqueue(new Callback<List<StudentDto>>() {
            @Override
            public void onResponse(Call<List<StudentDto>> call, Response<List<StudentDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Failed to fetch students (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<StudentDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getStudentByRegNo(String regNo, RepositoryCallback<StudentDto> callback) {
        apiService.getStudentByRegNo(regNo).enqueue(new Callback<StudentDto>() {
            @Override
            public void onResponse(Call<StudentDto> call, Response<StudentDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Student not found (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StudentDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void createStudent(StudentDto student, RepositoryCallback<StudentDto> callback) {
        apiService.createStudent(student).enqueue(new Callback<StudentDto>() {
            @Override
            public void onResponse(Call<StudentDto> call, Response<StudentDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Create student failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StudentDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void updateStudent(String regNo, StudentDto student, RepositoryCallback<StudentDto> callback) {
        apiService.updateStudent(regNo, student).enqueue(new Callback<StudentDto>() {
            @Override
            public void onResponse(Call<StudentDto> call, Response<StudentDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Update student failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StudentDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void deleteStudent(String regNo, RepositoryCallback<Void> callback) {
        apiService.deleteStudent(regNo).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    if (callback != null) callback.onSuccess(null);
                } else {
                    if (callback != null) callback.onError(new Exception("Delete student failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    // --- STUDENT ADMINS ---

    public void getAllStudentAdmins(RepositoryCallback<List<StudentAdminDto>> callback) {
        apiService.getAllStudentAdmins().enqueue(new Callback<List<StudentAdminDto>>() {
            @Override
            public void onResponse(Call<List<StudentAdminDto>> call, Response<List<StudentAdminDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch student admins failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<StudentAdminDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getStudentAdmin(String adminId, RepositoryCallback<StudentAdminDto> callback) {
        apiService.getStudentAdmin(adminId).enqueue(new Callback<StudentAdminDto>() {
            @Override
            public void onResponse(Call<StudentAdminDto> call, Response<StudentAdminDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch student admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StudentAdminDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void createStudentAdmin(StudentAdminDto studentAdmin, RepositoryCallback<StudentAdminDto> callback) {
        apiService.createStudentAdmin(studentAdmin).enqueue(new Callback<StudentAdminDto>() {
            @Override
            public void onResponse(Call<StudentAdminDto> call, Response<StudentAdminDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Create student admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StudentAdminDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void updateStudentAdmin(String adminId, StudentAdminDto studentAdmin, RepositoryCallback<StudentAdminDto> callback) {
        apiService.updateStudentAdmin(adminId, studentAdmin).enqueue(new Callback<StudentAdminDto>() {
            @Override
            public void onResponse(Call<StudentAdminDto> call, Response<StudentAdminDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Update student admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StudentAdminDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void deleteStudentAdmin(String adminId, RepositoryCallback<Void> callback) {
        apiService.deleteStudentAdmin(adminId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    if (callback != null) callback.onSuccess(null);
                } else {
                    if (callback != null) callback.onError(new Exception("Delete student admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    // --- STAFF ADMINS ---

    public void getAllStaffAdmins(RepositoryCallback<List<StaffAdminDto>> callback) {
        apiService.getAllStaffAdmins().enqueue(new Callback<List<StaffAdminDto>>() {
            @Override
            public void onResponse(Call<List<StaffAdminDto>> call, Response<List<StaffAdminDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch staff admins failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<StaffAdminDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getStaffAdmin(String idOrEmail, RepositoryCallback<StaffAdminDto> callback) {
        apiService.getStaffAdmin(idOrEmail).enqueue(new Callback<StaffAdminDto>() {
            @Override
            public void onResponse(Call<StaffAdminDto> call, Response<StaffAdminDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch staff admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StaffAdminDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void createStaffAdmin(StaffAdminDto staff, RepositoryCallback<StaffAdminDto> callback) {
        apiService.createStaffAdmin(staff).enqueue(new Callback<StaffAdminDto>() {
            @Override
            public void onResponse(Call<StaffAdminDto> call, Response<StaffAdminDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Create staff admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StaffAdminDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void updateStaffAdmin(String staffId, StaffAdminDto staff, RepositoryCallback<StaffAdminDto> callback) {
        apiService.updateStaffAdmin(staffId, staff).enqueue(new Callback<StaffAdminDto>() {
            @Override
            public void onResponse(Call<StaffAdminDto> call, Response<StaffAdminDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Update staff admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<StaffAdminDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void deleteStaffAdmin(String staffId, RepositoryCallback<Void> callback) {
        apiService.deleteStaffAdmin(staffId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    if (callback != null) callback.onSuccess(null);
                } else {
                    if (callback != null) callback.onError(new Exception("Delete staff admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    // --- SUPER ADMINS ---

    public void getAllSuperAdmins(RepositoryCallback<List<SuperAdminDto>> callback) {
        apiService.getAllSuperAdmins().enqueue(new Callback<List<SuperAdminDto>>() {
            @Override
            public void onResponse(Call<List<SuperAdminDto>> call, Response<List<SuperAdminDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch super admins failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<SuperAdminDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getSuperAdmin(String idOrEmail, RepositoryCallback<SuperAdminDto> callback) {
        apiService.getSuperAdmin(idOrEmail).enqueue(new Callback<SuperAdminDto>() {
            @Override
            public void onResponse(Call<SuperAdminDto> call, Response<SuperAdminDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch super admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<SuperAdminDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void updateSuperAdmin(String adminId, SuperAdminDto superAdmin, RepositoryCallback<SuperAdminDto> callback) {
        apiService.updateSuperAdmin(adminId, superAdmin).enqueue(new Callback<SuperAdminDto>() {
            @Override
            public void onResponse(Call<SuperAdminDto> call, Response<SuperAdminDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Update super admin failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<SuperAdminDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    // --- ATTENDANCE ---

    public void getAttendanceForStudent(String regNo, RepositoryCallback<List<AttendanceDto>> callback) {
        apiService.getAttendanceForStudent(regNo).enqueue(new Callback<List<AttendanceDto>>() {
            @Override
            public void onResponse(Call<List<AttendanceDto>> call, Response<List<AttendanceDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onSuccess(new ArrayList<>());
                }
            }

            @Override
            public void onFailure(Call<List<AttendanceDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getAttendanceSummary(String dateKey, RepositoryCallback<com.example.trackpoint.network.dto.AttendanceSummaryDto> callback) {
        apiService.getAttendanceSummary(dateKey).enqueue(new Callback<com.example.trackpoint.network.dto.AttendanceSummaryDto>() {
            @Override
            public void onResponse(Call<com.example.trackpoint.network.dto.AttendanceSummaryDto> call, Response<com.example.trackpoint.network.dto.AttendanceSummaryDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch attendance summary failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<com.example.trackpoint.network.dto.AttendanceSummaryDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getAttendanceSummary(RepositoryCallback<com.example.trackpoint.network.dto.AttendanceSummaryDto> callback) {
        getAttendanceSummary(null, callback);
    }

    public void getAttendanceStatus(String regNo, String dateKey, RepositoryCallback<AttendanceDto> callback) {
        apiService.getAttendanceStatus(regNo, dateKey).enqueue(new Callback<AttendanceDto>() {
            @Override
            public void onResponse(Call<AttendanceDto> call, Response<AttendanceDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch attendance failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<AttendanceDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void recordAttendance(AttendanceDto attendance, RepositoryCallback<AttendanceDto> callback) {
        apiService.recordAttendance(attendance).enqueue(new Callback<AttendanceDto>() {
            @Override
            public void onResponse(Call<AttendanceDto> call, Response<AttendanceDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Record attendance failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<AttendanceDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void recordAttendanceBatch(List<AttendanceDto> records, RepositoryCallback<Void> callback) {
        apiService.recordAttendanceBatch(records).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    if (callback != null) callback.onSuccess(null);
                } else {
                    if (callback != null) callback.onError(new Exception("Batch attendance failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    // --- DAILY ACTIVITIES & BACKBLAZE B2 ---

    public void submitDailyActivity(Context context, Uri fileUri, String studentRegNo, String dateKey, String notes, String submitTime, RepositoryCallback<DailyActivityDto> callback) {
        if (fileUri == null) {
            DailyActivityDto dto = new DailyActivityDto(studentRegNo, dateKey, "", "", "", notes, submitTime);
            saveActivityToNeon(dto, callback);
            return;
        }

        if (com.example.trackpoint.S3Config.ACCESS_KEY_ID != null &&
            !com.example.trackpoint.S3Config.ACCESS_KEY_ID.trim().isEmpty() &&
            !com.example.trackpoint.S3Config.ACCESS_KEY_ID.contains("<YOUR")) {

            s3Manager.uploadFile(context, fileUri, studentRegNo, dateKey, new S3StorageManager.S3UploadCallback() {
                @Override
                public void onSuccess(String objectKey, String presignedUrl) {
                    String fileName = objectKey.contains("_") ? objectKey.substring(objectKey.indexOf("_") + 1) : "upload_file";
                    DailyActivityDto dto = new DailyActivityDto(studentRegNo, dateKey, fileName, objectKey, presignedUrl, notes, submitTime);
                    saveActivityToNeon(dto, callback);
                }

                @Override
                public void onError(Exception e) {
                    uploadViaBackendMultipart(context, fileUri, studentRegNo, dateKey, notes, submitTime, callback);
                }
            });
        } else {
            uploadViaBackendMultipart(context, fileUri, studentRegNo, dateKey, notes, submitTime, callback);
        }
    }

    private void uploadViaBackendMultipart(Context context, Uri fileUri, String studentRegNo, String dateKey, String notes, String submitTime, RepositoryCallback<DailyActivityDto> callback) {
        try {
            String fileName = getFileNameFromUri(context, fileUri);
            java.io.File tempFile = createTempFileFromUri(context, fileUri, fileName);
            if (tempFile == null || !tempFile.exists()) {
                if (callback != null) callback.onError(new Exception("Failed to prepare file for upload"));
                return;
            }

            String mimeType = context.getContentResolver().getType(fileUri);
            if (mimeType == null || mimeType.isEmpty()) {
                mimeType = fileName.endsWith(".pdf") ? "application/pdf" : "image/jpeg";
            }

            okhttp3.RequestBody fileRequestBody = okhttp3.RequestBody.create(
                    tempFile,
                    okhttp3.MediaType.parse(mimeType)
            );

            okhttp3.MultipartBody.Part filePart = okhttp3.MultipartBody.Part.createFormData("file", fileName, fileRequestBody);

            okhttp3.RequestBody regNoPart = okhttp3.RequestBody.create(studentRegNo != null ? studentRegNo : "", okhttp3.MediaType.parse("text/plain"));
            okhttp3.RequestBody dateKeyPart = okhttp3.RequestBody.create(dateKey != null ? dateKey : "", okhttp3.MediaType.parse("text/plain"));
            okhttp3.RequestBody notesPart = okhttp3.RequestBody.create(notes != null ? notes : "", okhttp3.MediaType.parse("text/plain"));
            okhttp3.RequestBody submitTimePart = okhttp3.RequestBody.create(submitTime != null ? submitTime : "", okhttp3.MediaType.parse("text/plain"));

            apiService.uploadDailyActivityMultipart(filePart, regNoPart, dateKeyPart, notesPart, submitTimePart).enqueue(new Callback<DailyActivityDto>() {
                @Override
                public void onResponse(Call<DailyActivityDto> call, Response<DailyActivityDto> response) {
                    if (tempFile.exists()) {
                        tempFile.delete();
                    }
                    if (response.isSuccessful() && response.body() != null) {
                        if (callback != null) callback.onSuccess(response.body());
                    } else {
                        if (callback != null) callback.onError(new Exception("Server Upload Error (" + response.code() + ")"));
                    }
                }

                @Override
                public void onFailure(Call<DailyActivityDto> call, Throwable t) {
                    if (tempFile.exists()) {
                        tempFile.delete();
                    }
                    if (callback != null) callback.onError(new Exception("Network error: " + t.getMessage(), t));
                }
            });
        } catch (Exception e) {
            if (callback != null) callback.onError(e);
        }
    }

    private java.io.File createTempFileFromUri(Context context, Uri uri, String fileName) {
        try {
            java.io.File tempFile = new java.io.File(context.getCacheDir(), "upload_" + System.currentTimeMillis() + "_" + fileName);
            try (java.io.InputStream inputStream = context.getContentResolver().openInputStream(uri);
                 java.io.FileOutputStream outputStream = new java.io.FileOutputStream(tempFile)) {
                if (inputStream != null) {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                }
            }
            return tempFile;
        } catch (Exception e) {
            android.util.Log.e("TrackPointRepository", "Error creating temp file from Uri: " + e.getMessage(), e);
            return null;
        }
    }

    private String getFileNameFromUri(Context context, Uri uri) {
        String result = null;
        if (uri != null && uri.getScheme() != null && uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (result == null && uri != null) {
            result = uri.getPath();
            int cut = result != null ? result.lastIndexOf('/') : -1;
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result != null ? result : "upload_file";
    }

    private void saveActivityToNeon(DailyActivityDto dto, RepositoryCallback<DailyActivityDto> callback) {
        apiService.upsertDailyActivity(dto).enqueue(new Callback<DailyActivityDto>() {
            @Override
            public void onResponse(Call<DailyActivityDto> call, Response<DailyActivityDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Activity submission failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<DailyActivityDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getDailyActivitiesForStudent(String studentRegNo, RepositoryCallback<List<DailyActivityDto>> callback) {
        apiService.getDailyActivitiesForStudent(studentRegNo).enqueue(new Callback<List<DailyActivityDto>>() {
            @Override
            public void onResponse(Call<List<DailyActivityDto>> call, Response<List<DailyActivityDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<DailyActivityDto> list = response.body();
                    for (DailyActivityDto activity : list) {
                        if ((activity.getFileUrl() == null || activity.getFileUrl().trim().isEmpty()) &&
                            activity.getFileKey() != null && !activity.getFileKey().isEmpty() &&
                            com.example.trackpoint.S3Config.ACCESS_KEY_ID != null &&
                            !com.example.trackpoint.S3Config.ACCESS_KEY_ID.trim().isEmpty()) {
                            String freshPresignedUrl = s3Manager.generatePresignedUrl(activity.getFileKey(), 60);
                            if (freshPresignedUrl != null && !freshPresignedUrl.isEmpty()) {
                                activity.setFileUrl(freshPresignedUrl);
                            }
                        }
                    }
                    if (callback != null) callback.onSuccess(list);
                } else {
                    if (callback != null) callback.onSuccess(new ArrayList<>());
                }
            }

            @Override
            public void onFailure(Call<List<DailyActivityDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getDailyActivity(String studentRegNo, String dateKey, RepositoryCallback<DailyActivityDto> callback) {
        apiService.getDailyActivity(studentRegNo, dateKey).enqueue(new Callback<DailyActivityDto>() {
            @Override
            public void onResponse(Call<DailyActivityDto> call, Response<DailyActivityDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    DailyActivityDto activity = response.body();
                    if ((activity.getFileUrl() == null || activity.getFileUrl().trim().isEmpty()) &&
                        activity.getFileKey() != null && !activity.getFileKey().isEmpty() &&
                        com.example.trackpoint.S3Config.ACCESS_KEY_ID != null &&
                        !com.example.trackpoint.S3Config.ACCESS_KEY_ID.trim().isEmpty()) {
                        String freshPresignedUrl = s3Manager.generatePresignedUrl(activity.getFileKey(), 60);
                        if (freshPresignedUrl != null && !freshPresignedUrl.isEmpty()) {
                            activity.setFileUrl(freshPresignedUrl);
                        }
                    }
                    if (callback != null) callback.onSuccess(activity);
                } else {
                    if (callback != null) callback.onError(new Exception("Activity not found (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<DailyActivityDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void deleteDailyActivity(String studentRegNo, String dateKey, String fileKey, RepositoryCallback<Void> callback) {
        if (fileKey != null && !fileKey.isEmpty()) {
            s3Manager.deleteFile(fileKey, new S3StorageManager.S3DeleteCallback() {
                @Override
                public void onSuccess() {
                    deleteActivityFromNeon(studentRegNo, dateKey, callback);
                }

                @Override
                public void onError(Exception e) {
                    deleteActivityFromNeon(studentRegNo, dateKey, callback);
                }
            });
        } else {
            deleteActivityFromNeon(studentRegNo, dateKey, callback);
        }
    }

    private void deleteActivityFromNeon(String studentRegNo, String dateKey, RepositoryCallback<Void> callback) {
        apiService.deleteDailyActivity(studentRegNo, dateKey).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    if (callback != null) callback.onSuccess(null);
                } else {
                    if (callback != null) callback.onError(new Exception("Delete activity failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void updateStaffRemark(String studentRegNo, String dateKey, String remark, RepositoryCallback<DailyActivityDto> callback) {
        apiService.updateRemark(studentRegNo, dateKey, remark, "STAFF_ADMIN").enqueue(new Callback<DailyActivityDto>() {
            @Override
            public void onResponse(Call<DailyActivityDto> call, Response<DailyActivityDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Update remark failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<DailyActivityDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void updateStudentAdminRemark(String studentRegNo, String dateKey, String remark, RepositoryCallback<DailyActivityDto> callback) {
        apiService.updateRemark(studentRegNo, dateKey, remark, "STUDENT_ADMIN").enqueue(new Callback<DailyActivityDto>() {
            @Override
            public void onResponse(Call<DailyActivityDto> call, Response<DailyActivityDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Update remark failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<DailyActivityDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    // --- DEPARTMENTS ---

    public void getAllDepartments(RepositoryCallback<List<DepartmentDto>> callback) {
        apiService.getAllDepartments().enqueue(new Callback<List<DepartmentDto>>() {
            @Override
            public void onResponse(Call<List<DepartmentDto>> call, Response<List<DepartmentDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch departments failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<DepartmentDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    // --- LEAVE REQUESTS ---

    public void submitLeaveRequest(com.example.trackpoint.network.dto.LeaveRequestDto request, RepositoryCallback<com.example.trackpoint.network.dto.LeaveRequestDto> callback) {
        apiService.submitLeaveRequest(request).enqueue(new Callback<com.example.trackpoint.network.dto.LeaveRequestDto>() {
            @Override
            public void onResponse(Call<com.example.trackpoint.network.dto.LeaveRequestDto> call, Response<com.example.trackpoint.network.dto.LeaveRequestDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    String errorMsg = "Failed to submit leave request (" + response.code() + ")";
                    try {
                        if (response.errorBody() != null) {
                            String errStr = response.errorBody().string();
                            com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(errStr).getAsJsonObject();
                            if (json.has("message")) {
                                errorMsg = json.get("message").getAsString();
                            }
                        }
                    } catch (Exception ignored) {}
                    if (callback != null) callback.onError(new Exception(errorMsg));
                }
            }

            @Override
            public void onFailure(Call<com.example.trackpoint.network.dto.LeaveRequestDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t != null && t.getMessage() != null ? t.getMessage() : "Network error"));
            }
        });
    }

    public void getStudentLeaveRequests(RepositoryCallback<List<com.example.trackpoint.network.dto.LeaveRequestDto>> callback) {
        apiService.getStudentLeaveRequests().enqueue(new Callback<List<com.example.trackpoint.network.dto.LeaveRequestDto>>() {
            @Override
            public void onResponse(Call<List<com.example.trackpoint.network.dto.LeaveRequestDto>> call, Response<List<com.example.trackpoint.network.dto.LeaveRequestDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch student leave requests failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<com.example.trackpoint.network.dto.LeaveRequestDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getStudentAdminLeaveRequests(RepositoryCallback<List<com.example.trackpoint.network.dto.LeaveRequestDto>> callback) {
        apiService.getStudentAdminLeaveRequests().enqueue(new Callback<List<com.example.trackpoint.network.dto.LeaveRequestDto>>() {
            @Override
            public void onResponse(Call<List<com.example.trackpoint.network.dto.LeaveRequestDto>> call, Response<List<com.example.trackpoint.network.dto.LeaveRequestDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch leave requests failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<com.example.trackpoint.network.dto.LeaveRequestDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void updateLeaveRequestStatus(Long id, String status, String remark, RepositoryCallback<com.example.trackpoint.network.dto.LeaveRequestDto> callback) {
        apiService.updateLeaveRequestStatus(id, status, remark).enqueue(new Callback<com.example.trackpoint.network.dto.LeaveRequestDto>() {
            @Override
            public void onResponse(Call<com.example.trackpoint.network.dto.LeaveRequestDto> call, Response<com.example.trackpoint.network.dto.LeaveRequestDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    String errorMsg = "Update leave request failed (" + response.code() + ")";
                    try {
                        if (response.errorBody() != null) {
                            String errStr = response.errorBody().string();
                            com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(errStr).getAsJsonObject();
                            if (json.has("message")) {
                                errorMsg = json.get("message").getAsString();
                            }
                        }
                    } catch (Exception ignored) {}
                    if (callback != null) callback.onError(new Exception(errorMsg));
                }
            }

            @Override
            public void onFailure(Call<com.example.trackpoint.network.dto.LeaveRequestDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t != null && t.getMessage() != null ? t.getMessage() : "Network error"));
            }
        });
    }

    public void getNotificationHistory(RepositoryCallback<List<com.example.trackpoint.network.dto.NotificationDto>> callback) {
        apiService.getNotificationHistory().enqueue(new Callback<List<com.example.trackpoint.network.dto.NotificationDto>>() {
            @Override
            public void onResponse(Call<List<com.example.trackpoint.network.dto.NotificationDto>> call, Response<List<com.example.trackpoint.network.dto.NotificationDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch notification history failed (" + response.code() + ")"));
                }
            }

            @Override
            public void onFailure(Call<List<com.example.trackpoint.network.dto.NotificationDto>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void getUnreadNotificationCount(RepositoryCallback<Integer> callback) {
        apiService.getUnreadNotificationCount().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Object countObj = response.body().get("unread_count");
                    int count = 0;
                    if (countObj instanceof Number) {
                        count = ((Number) countObj).intValue();
                    }
                    if (callback != null) callback.onSuccess(count);
                } else {
                    if (callback != null) callback.onError(new Exception("Fetch unread count failed"));
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void markNotificationAsRead(String notifId, RepositoryCallback<com.example.trackpoint.network.dto.GenericResponseDto> callback) {
        apiService.markNotificationAsRead(notifId).enqueue(new Callback<com.example.trackpoint.network.dto.GenericResponseDto>() {
            @Override
            public void onResponse(Call<com.example.trackpoint.network.dto.GenericResponseDto> call, Response<com.example.trackpoint.network.dto.GenericResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Mark as read failed"));
                }
            }

            @Override
            public void onFailure(Call<com.example.trackpoint.network.dto.GenericResponseDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }

    public void markAllNotificationsAsRead(RepositoryCallback<com.example.trackpoint.network.dto.GenericResponseDto> callback) {
        apiService.markAllNotificationsAsRead().enqueue(new Callback<com.example.trackpoint.network.dto.GenericResponseDto>() {
            @Override
            public void onResponse(Call<com.example.trackpoint.network.dto.GenericResponseDto> call, Response<com.example.trackpoint.network.dto.GenericResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError(new Exception("Mark all as read failed"));
                }
            }

            @Override
            public void onFailure(Call<com.example.trackpoint.network.dto.GenericResponseDto> call, Throwable t) {
                if (callback != null) callback.onError(new Exception(t));
            }
        });
    }
}

