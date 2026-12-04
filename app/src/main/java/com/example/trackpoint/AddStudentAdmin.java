package com.example.trackpoint;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.dto.StaffAdminDto;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.ArrayList;
import java.util.List;

public class AddStudentAdmin extends AppCompatActivity {

    EditText etAdminName, etAdminId, etAdminEmail, etAdminPhone;
    Spinner spAdminDepartment, spAdminYear, spAssignedStaffAdmin;
    Button btnSaveAdmin;
    ImageView btnBack;
    TrackPointRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_add_student_admin);

        repository = TrackPointRepository.getInstance(this);

        etAdminName = findViewById(R.id.etAdminName);
        etAdminId = findViewById(R.id.etAdminId);
        etAdminEmail = findViewById(R.id.etAdminEmail);
        etAdminPhone = findViewById(R.id.etAdminPhone);
        spAdminDepartment = findViewById(R.id.spAdminDepartment);
        spAdminYear = findViewById(R.id.spAdminYear);
        spAssignedStaffAdmin = findViewById(R.id.spAssignedStaffAdmin);
        btnSaveAdmin = findViewById(R.id.btnSaveAdmin);
        btnBack = findViewById(R.id.btnBack);

        ArrayAdapter<String> deptAdapter = new ArrayAdapter<String>(
                this,
                R.layout.spinner_item,
                new String[]{"Select Department", "CSE", "AI & DS", "ECE", "IT", "MECH"}
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#18233F"));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#17112D"));
                return view;
            }
        };
        deptAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spAdminDepartment.setAdapter(deptAdapter);

        ArrayAdapter<String> yearAdapter = new ArrayAdapter<String>(
                this,
                R.layout.spinner_item,
                new String[]{"Select Year", "I Year", "II Year", "III Year", "IV Year"}
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#18233F"));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#17112D"));
                return view;
            }
        };
        yearAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spAdminYear.setAdapter(yearAdapter);

        Spinner spClassDay = findViewById(R.id.spClassDay);
        ArrayAdapter<String> classDayAdapter = new ArrayAdapter<String>(
                this,
                R.layout.spinner_item,
                new String[]{"Select Day of Class", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"}
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#18233F"));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#17112D"));
                return view;
            }
        };
        classDayAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        if (spClassDay != null) {
            spClassDay.setAdapter(classDayAdapter);
        }

        loadStaffAdmins();

        btnBack.setOnClickListener(v -> finish());

        btnSaveAdmin.setOnClickListener(v -> {
            String name = etAdminName.getText().toString().trim();
            String id = etAdminId.getText().toString().trim();
            String email = etAdminEmail.getText().toString().trim();
            String phone = etAdminPhone.getText().toString().trim();

            if (name.isEmpty() || id.isEmpty() || email.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (spAdminDepartment.getSelectedItemPosition() == 0) {
                Toast.makeText(this, "Please select a department", Toast.LENGTH_SHORT).show();
                return;
            }

            if (spAdminYear.getSelectedItemPosition() == 0) {
                Toast.makeText(this, "Please select a year", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etAdminEmail.setError("Enter valid email address");
                return;
            }

            String dept = spAdminDepartment.getSelectedItem().toString();
            String year = spAdminYear.getSelectedItem().toString();
            String classDay = (spClassDay != null && spClassDay.getSelectedItemPosition() > 0)
                    ? spClassDay.getSelectedItem().toString() : "";

            android.content.SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
            String loggedInStaffName = sessionPrefs.getString("logged_in_staff_name", "");

            String assignedStaff = (spAssignedStaffAdmin != null && spAssignedStaffAdmin.getSelectedItemPosition() > 0)
                    ? spAssignedStaffAdmin.getSelectedItem().toString() : loggedInStaffName;

            if (assignedStaff == null || assignedStaff.isEmpty() || assignedStaff.equalsIgnoreCase("Select Staff Admin")) {
                if (spAssignedStaffAdmin != null && spAssignedStaffAdmin.getSelectedItemPosition() == 0) {
                    Toast.makeText(this, "Please select an assigned Staff Admin", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            StudentAdminDto newAdmin = new StudentAdminDto(
                    name,
                    id,
                    dept,
                    year,
                    email,
                    phone.startsWith("+91") ? phone : "+91 " + phone,
                    "123",
                    0,
                    assignedStaff,
                    classDay
            );

            ConfirmationDialogHelper.showConfirmationDialog(
                    this,
                    ConfirmationDialogHelper.ActionType.CREATE,
                    "Confirm Add Student Admin",
                    "Are you sure you want to add Student Admin \"" + name + "\"?",
                    "Add Student Admin",
                    () -> {
                        btnSaveAdmin.setEnabled(false);
                        repository.createStudentAdmin(newAdmin, new TrackPointRepository.RepositoryCallback<StudentAdminDto>() {
                            @Override
                            public void onSuccess(StudentAdminDto result) {
                                btnSaveAdmin.setEnabled(true);
                                Intent resultIntent = new Intent();
                                resultIntent.putExtra("adminName", name);
                                resultIntent.putExtra("adminId", id);
                                resultIntent.putExtra("department", dept);
                                resultIntent.putExtra("year", year);
                                resultIntent.putExtra("phone", phone);
                                resultIntent.putExtra("email", email);
                                resultIntent.putExtra("assignedStaff", assignedStaff);
                                resultIntent.putExtra("studentCount", 0);
                                setResult(RESULT_OK, resultIntent);

                                Toast.makeText(AddStudentAdmin.this, "Student Admin " + name + " saved to Neon database!", Toast.LENGTH_SHORT).show();
                                finish();
                            }

                            @Override
                            public void onError(Exception e) {
                                btnSaveAdmin.setEnabled(true);
                                Toast.makeText(AddStudentAdmin.this, "Failed to save Student Admin: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
            );
        });
    }

    private String getLoggedInStaffName() {
        android.content.SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String name = sessionPrefs.getString("logged_in_staff_name", "");
        if (name.trim().isEmpty()) {
            name = sessionPrefs.getString("logged_in_user_name", "");
        }
        if (name.trim().isEmpty()) {
            String tokenName = com.example.trackpoint.network.TokenManager.getInstance(this).getUserName();
            if (tokenName != null) name = tokenName;
        }
        return name.trim();
    }

    private void loadStaffAdmins() {
        if (spAssignedStaffAdmin == null) return;

        final String loggedInStaffName = getLoggedInStaffName();

        repository.getAllStaffAdmins(new TrackPointRepository.RepositoryCallback<List<StaffAdminDto>>() {
            @Override
            public void onSuccess(List<StaffAdminDto> allStaff) {
                ArrayList<String> staffNames = new ArrayList<>();
                staffNames.add("Select Staff Admin");

                if (allStaff != null) {
                    for (StaffAdminDto sa : allStaff) {
                        if (sa.getName() != null && !sa.getName().trim().isEmpty()) {
                            boolean exists = false;
                            for (String existing : staffNames) {
                                if (existing.equalsIgnoreCase(sa.getName().trim())) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (!exists) {
                                staffNames.add(sa.getName().trim());
                            }
                        }
                    }
                }

                if (!loggedInStaffName.isEmpty()) {
                    boolean exists = false;
                    for (String existing : staffNames) {
                        if (existing.equalsIgnoreCase(loggedInStaffName)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        staffNames.add(loggedInStaffName);
                    }
                }

                ArrayAdapter<String> staffAdapter = new ArrayAdapter<String>(AddStudentAdmin.this, R.layout.spinner_item, staffNames.toArray(new String[0])) {
                    @Override
                    public View getView(int position, View convertView, ViewGroup parent) {
                        TextView view = (TextView) super.getView(position, convertView, parent);
                        view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#18233F"));
                        return view;
                    }

                    @Override
                    public View getDropDownView(int position, View convertView, ViewGroup parent) {
                        TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                        view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#17112D"));
                        return view;
                    }
                };
                staffAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
                spAssignedStaffAdmin.setAdapter(staffAdapter);

                if (!loggedInStaffName.isEmpty()) {
                    for (int i = 1; i < staffNames.size(); i++) {
                        if (staffNames.get(i).equalsIgnoreCase(loggedInStaffName)) {
                            spAssignedStaffAdmin.setSelection(i);
                            break;
                        }
                    }
                }
            }

            @Override
            public void onError(Exception e) {
                ArrayList<String> staffNames = new ArrayList<>();
                staffNames.add("Select Staff Admin");
                if (!loggedInStaffName.isEmpty()) {
                    staffNames.add(loggedInStaffName);
                }

                ArrayAdapter<String> staffAdapter = new ArrayAdapter<String>(AddStudentAdmin.this, R.layout.spinner_item, staffNames) {
                    @Override
                    public View getView(int position, View convertView, ViewGroup parent) {
                        TextView view = (TextView) super.getView(position, convertView, parent);
                        view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#18233F"));
                        return view;
                    }

                    @Override
                    public View getDropDownView(int position, View convertView, ViewGroup parent) {
                        TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                        view.setTextColor(position == 0 ? Color.parseColor("#888888") : Color.parseColor("#17112D"));
                        return view;
                    }
                };
                staffAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
                spAssignedStaffAdmin.setAdapter(staffAdapter);

                if (!loggedInStaffName.isEmpty() && staffNames.size() > 1) {
                    spAssignedStaffAdmin.setSelection(1);
                }
            }
        });
    }
}
