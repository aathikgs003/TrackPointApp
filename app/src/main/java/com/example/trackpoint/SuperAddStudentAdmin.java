package com.example.trackpoint;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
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

public class SuperAddStudentAdmin extends AppCompatActivity {

    private EditText edtStudentAdminName, edtStudentAdminId, edtStudentAdminPhone, edtStudentAdminEmail;
    private Spinner spStudentAdminDept, spStudentAdminYear, spAssignedStaffAdmin, spClassDay;
    private Button btnSaveStudentAdmin;
    private StudentRepository repository;

    private static final String[] DEPARTMENTS = {"Select Department", "CSE", "AI & DS", "ECE", "IT", "MECH"};
    private static final String[] YEARS = {"Select Year", "I Year", "II Year", "III Year", "IV Year"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_super_add_student_admin);

        repository = new StudentRepository(this);

        ImageView btnBack = findViewById(R.id.btnBack);
        edtStudentAdminName = findViewById(R.id.edtStudentAdminName);
        edtStudentAdminId = findViewById(R.id.edtStudentAdminId);
        spStudentAdminDept = findViewById(R.id.spStudentAdminDept);
        spStudentAdminYear = findViewById(R.id.spStudentAdminYear);
        spAssignedStaffAdmin = findViewById(R.id.spAssignedStaffAdmin);
        spClassDay = findViewById(R.id.spClassDay);
        edtStudentAdminPhone = findViewById(R.id.edtStudentAdminPhone);
        edtStudentAdminEmail = findViewById(R.id.edtStudentAdminEmail);
        btnSaveStudentAdmin = findViewById(R.id.btnSaveStudentAdmin);

        ArrayAdapter<String> deptAdapter = new ArrayAdapter<String>(this, R.layout.spinner_item, DEPARTMENTS) {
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
        spStudentAdminDept.setAdapter(deptAdapter);

        ArrayAdapter<String> yearAdapter = new ArrayAdapter<String>(this, R.layout.spinner_item, YEARS) {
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
        spStudentAdminYear.setAdapter(yearAdapter);

        if (spClassDay != null) {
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
            spClassDay.setAdapter(classDayAdapter);
        }

        String preselectedDept = getIntent().getStringExtra("preselectedDept");
        String preselectedStaff = getIntent().getStringExtra("preselectedStaff");

        if (preselectedDept != null && !preselectedDept.isEmpty()) {
            boolean found = false;
            for (int i = 1; i < DEPARTMENTS.length; i++) {
                if (DEPARTMENTS[i].equalsIgnoreCase(preselectedDept)) {
                    spStudentAdminDept.setSelection(i);
                    found = true;
                    break;
                }
            }
            if (!found) spStudentAdminDept.setSelection(0);
        } else {
            spStudentAdminDept.setSelection(0);
        }

        spStudentAdminYear.setSelection(0);

        String selectedDeptStr = spStudentAdminDept.getSelectedItemPosition() > 0 ? spStudentAdminDept.getSelectedItem().toString() : "";
        updateStaffAdminSpinner(selectedDeptStr, preselectedStaff);

        spStudentAdminDept.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String deptStr = (position > 0) ? DEPARTMENTS[position] : "";
                updateStaffAdminSpinner(deptStr, null);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnBack.setOnClickListener(v -> finish());

        btnSaveStudentAdmin.setOnClickListener(v -> saveStudentAdmin());
    }

    private void updateStaffAdminSpinner(String department, String preselectedStaff) {
        TrackPointRepository cloudRepo = TrackPointRepository.getInstance(this);
        cloudRepo.getAllStaffAdmins(new TrackPointRepository.RepositoryCallback<List<StaffAdminDto>>() {
            @Override
            public void onSuccess(List<StaffAdminDto> allStaff) {
                ArrayList<String> staffNames = new ArrayList<>();
                staffNames.add("Select Staff Admin");

                if (allStaff != null) {
                    for (StaffAdminDto sa : allStaff) {
                        if (sa.getName() != null) {
                            if (department == null || department.isEmpty()
                                    || (sa.getDepartment() != null && sa.getDepartment().equalsIgnoreCase(department))
                                    || (sa.getDepartment() != null && sa.getDepartment().toLowerCase().contains(department.toLowerCase()))) {
                                staffNames.add(sa.getName());
                            }
                        }
                    }
                }

                ArrayAdapter<String> staffAdapter = new ArrayAdapter<String>(SuperAddStudentAdmin.this, R.layout.spinner_item, staffNames.toArray(new String[0])) {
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

                if (preselectedStaff != null && !preselectedStaff.isEmpty()) {
                    boolean found = false;
                    for (int i = 1; i < staffNames.size(); i++) {
                        if (staffNames.get(i).equalsIgnoreCase(preselectedStaff)) {
                            spAssignedStaffAdmin.setSelection(i);
                            found = true;
                            break;
                        }
                    }
                    if (!found) spAssignedStaffAdmin.setSelection(0);
                } else {
                    spAssignedStaffAdmin.setSelection(0);
                }
            }

            @Override
            public void onError(Exception e) {
                ArrayList<String> staffNames = new ArrayList<>();
                staffNames.add("Select Staff Admin");
                ArrayAdapter<String> staffAdapter = new ArrayAdapter<>(SuperAddStudentAdmin.this, R.layout.spinner_item, staffNames);
                spAssignedStaffAdmin.setAdapter(staffAdapter);
            }
        });
    }

    private void saveStudentAdmin() {
        String nameStr = edtStudentAdminName.getText().toString().trim();
        String idStr = edtStudentAdminId.getText().toString().trim();
        String phoneStr = edtStudentAdminPhone.getText().toString().trim();
        String emailStr = edtStudentAdminEmail.getText().toString().trim();

        if (nameStr.isEmpty() || idStr.isEmpty()) {
            Toast.makeText(this, "Please enter Student Admin Name and Admin ID", Toast.LENGTH_SHORT).show();
            return;
        }

        if (spStudentAdminDept.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please select a department", Toast.LENGTH_SHORT).show();
            return;
        }

        if (spStudentAdminYear.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please select a year", Toast.LENGTH_SHORT).show();
            return;
        }

        if (spAssignedStaffAdmin.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please select an assigned Staff Admin", Toast.LENGTH_SHORT).show();
            return;
        }

        final String dept = spStudentAdminDept.getSelectedItem().toString();
        final String year = spStudentAdminYear.getSelectedItem().toString();
        final String assignedStaff = spAssignedStaffAdmin.getSelectedItem().toString();
        final String name = nameStr;
        final String id = idStr;

        if (phoneStr.isEmpty()) {
            phoneStr = "98765 00000";
        }
        if (emailStr.isEmpty()) {
            emailStr = nameStr.toLowerCase().replaceAll("\\s+", ".") + "@college.edu";
        }

        final String formattedPhone = phoneStr.startsWith("+91") ? phoneStr : "+91 " + phoneStr;
        final String email = emailStr;
        final String classDay = (spClassDay != null && spClassDay.getSelectedItemPosition() > 0)
                ? spClassDay.getSelectedItem().toString() : "";

        StudentAdminDto adminDto = new StudentAdminDto(
                name,
                id,
                dept,
                year,
                email,
                formattedPhone,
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
                    btnSaveStudentAdmin.setEnabled(false);
                    TrackPointRepository cloudRepo = TrackPointRepository.getInstance(SuperAddStudentAdmin.this);
                    cloudRepo.createStudentAdmin(adminDto, new TrackPointRepository.RepositoryCallback<StudentAdminDto>() {
                        @Override
                        public void onSuccess(StudentAdminDto result) {
                            btnSaveStudentAdmin.setEnabled(true);
                            Intent resultIntent = new Intent();
                            resultIntent.putExtra("adminName", name);
                            resultIntent.putExtra("adminId", id);
                            resultIntent.putExtra("department", dept);
                            resultIntent.putExtra("year", year);
                            resultIntent.putExtra("phone", formattedPhone);
                            resultIntent.putExtra("email", email);
                            resultIntent.putExtra("assignedStaff", assignedStaff);

                            setResult(RESULT_OK, resultIntent);
                            Toast.makeText(SuperAddStudentAdmin.this, name + " saved to Neon database!", Toast.LENGTH_SHORT).show();
                            finish();
                        }

                        @Override
                        public void onError(Exception e) {
                            btnSaveStudentAdmin.setEnabled(true);
                            Toast.makeText(SuperAddStudentAdmin.this, "Failed to save Student Admin to Neon: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
        );
    }
}
