package com.example.trackpoint;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.ArrayList;
import java.util.List;

public class AddStudentActivity extends AppCompatActivity {

    TextView tvHeaderTitle;
    EditText etStudentName, etRegisterNumber, etStudentEmail, etStudentPhone;
    Spinner spDepartment, spYear, spAssignAdmin;
    Button btnSaveStudent;
    ImageView btnBack;
    TrackPointRepository repository;

    boolean isEditMode = false;
    String rollNoToEdit = null;
    String initialAssignedAdmin = "";

    String[] deptItems = new String[]{"Select Department", "CSE", "ECE", "IT", "AI & DS", "MECH"};
    String[] yearItems = new String[]{"Select Year", "I Year", "II Year", "III Year", "IV Year"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_student);

        repository = TrackPointRepository.getInstance(this);

        etStudentName = findViewById(R.id.etStudentName);
        etRegisterNumber = findViewById(R.id.etRegisterNumber);
        etStudentEmail = findViewById(R.id.etStudentEmail);
        etStudentPhone = findViewById(R.id.etStudentPhone);

        spDepartment = findViewById(R.id.spDepartment);
        spYear = findViewById(R.id.spYear);
        spAssignAdmin = findViewById(R.id.spAssignAdmin);

        btnSaveStudent = findViewById(R.id.btnSaveStudent);
        btnBack = findViewById(R.id.btnBack);

        setSpinner(spDepartment, deptItems);
        setSpinner(spYear, yearItems);

        loadStudentAdmins();

        Intent intent = getIntent();
        if (intent != null && intent.getBooleanExtra("is_edit_mode", false)) {
            isEditMode = true;
            rollNoToEdit = intent.getStringExtra("student_roll_no");
            if (rollNoToEdit == null) {
                rollNoToEdit = intent.getStringExtra("student_reg_no");
            }
        }

        if (isEditMode && rollNoToEdit != null) {
            repository.getStudentByRegNo(rollNoToEdit, new TrackPointRepository.RepositoryCallback<StudentDto>() {
                @Override
                public void onSuccess(StudentDto s) {
                    if (s != null) {
                        if (etStudentName != null) etStudentName.setText(s.getName());
                        if (etRegisterNumber != null) {
                            etRegisterNumber.setText(s.getRegisterNumber());
                            etRegisterNumber.setEnabled(false);
                        }
                        if (etStudentEmail != null) etStudentEmail.setText(s.getEmail());
                        if (etStudentPhone != null) etStudentPhone.setText(s.getPhone());
                        if (s.getAssignedAdmin() != null) {
                            initialAssignedAdmin = s.getAssignedAdmin();
                        }

                        setSpinnerSelection(spDepartment, deptItems, s.getDepartment());
                        setSpinnerSelection(spYear, yearItems, s.getYear());
                        loadStudentAdmins();
                    }
                }

                @Override
                public void onError(Exception e) {}
            });

            if (btnSaveStudent != null) {
                btnSaveStudent.setText("Update Student");
            }
        }

        btnBack.setOnClickListener(v -> finish());

        btnSaveStudent.setOnClickListener(v -> {
            String name = etStudentName.getText().toString().trim();
            String registerNumber = etRegisterNumber.getText().toString().trim();
            String email = etStudentEmail != null ? etStudentEmail.getText().toString().trim() : "";
            String phone = etStudentPhone != null ? etStudentPhone.getText().toString().trim() : "";

            String department = spDepartment.getSelectedItem() != null ? spDepartment.getSelectedItem().toString() : "";
            String year = spYear.getSelectedItem() != null ? spYear.getSelectedItem().toString() : "";
            String assignedAdmin = (spAssignAdmin != null && spAssignAdmin.getSelectedItemPosition() > 0)
                    ? spAssignAdmin.getSelectedItem().toString() : "";

            if (name.isEmpty() || registerNumber.isEmpty() || email.isEmpty() || phone.isEmpty()
                    || spDepartment.getSelectedItemPosition() == 0
                    || spYear.getSelectedItemPosition() == 0
                    || spAssignAdmin.getSelectedItemPosition() == 0) {

                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etStudentEmail.setError("Enter valid login email address");
                return;
            }

            StudentDto studentDto = new StudentDto(
                    name,
                    registerNumber,
                    department,
                    year,
                    email,
                    phone.startsWith("+91") ? phone : "+91 " + phone,
                    "123",
                    assignedAdmin
            );

            ConfirmationDialogHelper.ActionType type = isEditMode ? ConfirmationDialogHelper.ActionType.UPDATE : ConfirmationDialogHelper.ActionType.CREATE;
            String dialogTitle = isEditMode ? "Confirm Update Student" : "Confirm Add Student";
            String dialogMsg = isEditMode ? "Are you sure you want to save changes for " + name + "?" : "Are you sure you want to add student \"" + name + "\"?";
            String btnText = isEditMode ? "Save Changes" : "Add Student";

            ConfirmationDialogHelper.showConfirmationDialog(
                    this,
                    type,
                    dialogTitle,
                    dialogMsg,
                    btnText,
                    () -> {
                        btnSaveStudent.setEnabled(false);
                        if (isEditMode) {
                            repository.updateStudent(registerNumber, studentDto, new TrackPointRepository.RepositoryCallback<StudentDto>() {
                                @Override
                                public void onSuccess(StudentDto result) {
                                    btnSaveStudent.setEnabled(true);
                                    Toast.makeText(AddStudentActivity.this, "Student " + name + " updated successfully on Neon database!", Toast.LENGTH_SHORT).show();
                                    finish();
                                }

                                @Override
                                public void onError(Exception e) {
                                    btnSaveStudent.setEnabled(true);
                                    Toast.makeText(AddStudentActivity.this, "Failed to update student: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                        } else { // Add Mode
                            repository.createStudent(studentDto, new TrackPointRepository.RepositoryCallback<StudentDto>() {
                                @Override
                                public void onSuccess(StudentDto result) {
                                    btnSaveStudent.setEnabled(true);
                                    Toast.makeText(AddStudentActivity.this, "Student " + name + " saved to Neon database!", Toast.LENGTH_SHORT).show();
                                    finish();
                                }

                                @Override
                                public void onError(Exception e) {
                                    btnSaveStudent.setEnabled(true);
                                    Toast.makeText(AddStudentActivity.this, "Failed to save student: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    }
            );
        });
    }

    private String getLoggedInAdminName() {
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String name = sessionPrefs.getString("logged_in_admin_name", "");
        if (name.trim().isEmpty()) {
            name = sessionPrefs.getString("logged_in_user_name", "");
        }
        if (name.trim().isEmpty()) {
            String tokenName = com.example.trackpoint.network.TokenManager.getInstance(this).getUserName();
            if (tokenName != null) name = tokenName;
        }
        return name.trim();
    }

    private String getLoggedInRole() {
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String role = sessionPrefs.getString("logged_in_role", "");
        if (role.trim().isEmpty()) {
            String tokenRole = com.example.trackpoint.network.TokenManager.getInstance(this).getRole();
            if (tokenRole != null) role = tokenRole;
        }
        return role.trim();
    }

    private void loadStudentAdmins() {
        if (spAssignAdmin == null) return;

        final String loggedInAdminName = getLoggedInAdminName();
        final String loggedInRole = getLoggedInRole();

        repository.getAllStudentAdmins(new TrackPointRepository.RepositoryCallback<List<StudentAdminDto>>() {
            @Override
            public void onSuccess(List<StudentAdminDto> adminsList) {
                ArrayList<String> adminNames = new ArrayList<>();
                adminNames.add("Select Student Admin");
                if (adminsList != null) {
                    for (StudentAdminDto sa : adminsList) {
                        if (sa.getName() != null && !sa.getName().trim().isEmpty()) {
                            boolean exists = false;
                            for (String existing : adminNames) {
                                if (existing.equalsIgnoreCase(sa.getName().trim())) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (!exists) {
                                adminNames.add(sa.getName().trim());
                            }
                        }
                    }
                }

                if (!loggedInAdminName.isEmpty()) {
                    boolean exists = false;
                    for (String existing : adminNames) {
                        if (existing.equalsIgnoreCase(loggedInAdminName)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        adminNames.add(loggedInAdminName);
                    }
                }

                if (!initialAssignedAdmin.isEmpty()) {
                    boolean exists = false;
                    for (String existing : adminNames) {
                        if (existing.equalsIgnoreCase(initialAssignedAdmin)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        adminNames.add(initialAssignedAdmin);
                    }
                }

                setSpinner(spAssignAdmin, adminNames.toArray(new String[0]));

                String targetToSelect = "";
                if (!initialAssignedAdmin.isEmpty()) {
                    targetToSelect = initialAssignedAdmin;
                } else if ("STUDENT_ADMIN".equalsIgnoreCase(loggedInRole) || !loggedInAdminName.isEmpty()) {
                    targetToSelect = loggedInAdminName;
                }

                if (!targetToSelect.isEmpty()) {
                    for (int i = 1; i < adminNames.size(); i++) {
                        if (adminNames.get(i).equalsIgnoreCase(targetToSelect)) {
                            spAssignAdmin.setSelection(i);
                            break;
                        }
                    }
                }
            }

            @Override
            public void onError(Exception e) {
                ArrayList<String> adminNames = new ArrayList<>();
                adminNames.add("Select Student Admin");

                if (!loggedInAdminName.isEmpty()) {
                    adminNames.add(loggedInAdminName);
                }
                if (!initialAssignedAdmin.isEmpty() && !initialAssignedAdmin.equalsIgnoreCase(loggedInAdminName)) {
                    adminNames.add(initialAssignedAdmin);
                }

                setSpinner(spAssignAdmin, adminNames.toArray(new String[0]));

                String targetToSelect = !initialAssignedAdmin.isEmpty() ? initialAssignedAdmin : loggedInAdminName;
                if (!targetToSelect.isEmpty()) {
                    for (int i = 1; i < adminNames.size(); i++) {
                        if (adminNames.get(i).equalsIgnoreCase(targetToSelect)) {
                            spAssignAdmin.setSelection(i);
                            break;
                        }
                    }
                }
            }
        });
    }

    private void setSpinner(Spinner spinner, String[] items) {
        if (spinner == null || items == null) return;
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.spinner_item,
                items
        );
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void setSpinnerSelection(Spinner spinner, String[] items, String value) {
        if (spinner == null || value == null) return;
        for (int i = 0; i < items.length; i++) {
            if (items[i].equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                break;
            }
        }
    }
}
