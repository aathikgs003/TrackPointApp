package com.example.trackpoint;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.trackpoint.network.dto.StaffAdminDto;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.ArrayList;
import java.util.List;

public class StudentAdminDetails extends AppCompatActivity {

    private ImageView btnBack, btnEditAdmin, btnDeleteAdmin;
    private Button btnViewStudents, btnAttendance, btnProgress;

    private TextView txtAdminName, txtAdminId, txtAdminDepartment, txtAdminYear, txtAdminPhone, txtAdminEmail, txtStudentsAssigned, txtAdminClassDay;

    private StudentRepository repository;
    private String adminNameParam = "";
    private String adminIdParam = "";
    private String deptParam = "";
    private String yearParam = "";
    private String phoneParam = "";
    private String emailParam = "";
    private String assignedStaffAdminParam = "";
    private String classDayParam = "";

    private static final String[] CLASS_DAYS = {"Select Day of Class", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};

    private static final String[] DEPARTMENTS = {"Select Department", "CSE", "AI & DS", "ECE", "IT", "MECH"};
    private static final String[] YEARS = {"Select Year", "I Year", "II Year", "III Year", "IV Year"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(
                        getWindow(),
                        getWindow().getDecorView()
                );

        controller.setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_student_admin_details);

        repository = new StudentRepository(this);

        LinearLayout rootLayout = findViewById(R.id.main);
        if (rootLayout != null) {
            ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (view, windowInsets) -> {
                Insets systemBars = windowInsets.getInsets(
                        WindowInsetsCompat.Type.systemBars()
                );

                view.setPadding(
                        systemBars.left,
                        systemBars.top,
                        systemBars.right,
                        systemBars.bottom
                );

                return windowInsets;
            });
        }

        btnBack = findViewById(R.id.btnBack);
        btnEditAdmin = findViewById(R.id.btnEditAdmin);
        btnDeleteAdmin = findViewById(R.id.btnDeleteAdmin);
        btnViewStudents = findViewById(R.id.btnViewStudents);
        btnAttendance = findViewById(R.id.btnAttendance);
        btnProgress = findViewById(R.id.btnProgress);

        txtAdminName = findViewById(R.id.txtAdminName);
        txtAdminId = findViewById(R.id.txtAdminId);
        txtAdminDepartment = findViewById(R.id.txtAdminDepartment);
        txtAdminYear = findViewById(R.id.txtAdminYear);
        txtAdminPhone = findViewById(R.id.txtAdminPhone);
        txtAdminEmail = findViewById(R.id.txtAdminEmail);
        txtStudentsAssigned = findViewById(R.id.txtStudentsAssigned);
        txtAdminClassDay = findViewById(R.id.txtAdminClassDay);

        Intent intent = getIntent();
        if (intent != null) {
            String name = intent.getStringExtra("adminName");
            if (name != null) adminNameParam = name;

            String id = intent.getStringExtra("adminId");
            if (id != null) adminIdParam = id;

            String dept = intent.getStringExtra("department");
            if (dept != null) deptParam = dept;

            String yr = intent.getStringExtra("year");
            if (yr != null) yearParam = yr;

            String ph = intent.getStringExtra("phone");
            if (ph != null) phoneParam = ph;

            String em = intent.getStringExtra("email");
            if (em != null) emailParam = em;

            String cday = intent.getStringExtra("classDay");
            if (cday != null) classDayParam = cday;

            String staff = intent.getStringExtra("assignedStaffAdmin");
            if (staff == null) staff = intent.getStringExtra("assignedStaff");
            if (staff == null) staff = intent.getStringExtra("staffAdmin");
            if (staff != null && !staff.isEmpty()) assignedStaffAdminParam = staff;
        }

        btnBack.setOnClickListener(v -> finish());

        if (btnEditAdmin != null) {
            btnEditAdmin.setOnClickListener(v -> showEditAdminDialog());
        }

        if (btnDeleteAdmin != null) {
            btnDeleteAdmin.setOnClickListener(v -> showDeleteConfirmationDialog());
        }

        btnViewStudents.setOnClickListener(v -> {
            Intent viewStudentsIntent = new Intent(
                    StudentAdminDetails.this, StaffAdminStudents.class
            );
            viewStudentsIntent.putExtra("adminName", adminNameParam);
            startActivity(viewStudentsIntent);
        });

        btnAttendance.setOnClickListener(v -> {
            Intent attIntent = new Intent(StudentAdminDetails.this, StaffAttendanceReport.class);
            attIntent.putExtra("adminName", adminNameParam);
            startActivity(attIntent);
        });

        btnProgress.setOnClickListener(v -> {
            Intent progressIntent = new Intent(StudentAdminDetails.this, StaffProgressHistory.class);
            progressIntent.putExtra("adminName", adminNameParam);
            progressIntent.putExtra("dailyAdminMode", true);
            startActivity(progressIntent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAdminDetails();
    }

    private void loadAdminDetails() {
        TrackPointRepository cloudRepo = TrackPointRepository.getInstance(this);

        String lookupKey = adminIdParam != null && !adminIdParam.isEmpty() ? adminIdParam : adminNameParam;

        if (lookupKey != null && !lookupKey.isEmpty()) {
            cloudRepo.getStudentAdmin(lookupKey, new TrackPointRepository.RepositoryCallback<StudentAdminDto>() {
                @Override
                public void onSuccess(StudentAdminDto admin) {
                    if (admin != null) {
                        if (admin.getName() != null) adminNameParam = admin.getName();
                        if (admin.getAdminId() != null) adminIdParam = admin.getAdminId();
                        if (admin.getDepartment() != null) deptParam = admin.getDepartment();
                        if (admin.getYear() != null) yearParam = admin.getYear();
                        if (admin.getPhone() != null) phoneParam = admin.getPhone();
                        if (admin.getEmail() != null) emailParam = admin.getEmail();
                        if (admin.getClassDay() != null) classDayParam = admin.getClassDay();
                        if (admin.getAssignedStaffAdmin() != null && !admin.getAssignedStaffAdmin().isEmpty()) {
                            assignedStaffAdminParam = admin.getAssignedStaffAdmin();
                        }

                        if (txtAdminName != null && adminNameParam != null) txtAdminName.setText(adminNameParam);
                        if (txtAdminId != null && adminIdParam != null) txtAdminId.setText(adminIdParam);
                        if (txtAdminDepartment != null && deptParam != null) txtAdminDepartment.setText(deptParam);
                        if (txtAdminYear != null && yearParam != null) txtAdminYear.setText(yearParam);
                        if (txtAdminPhone != null && phoneParam != null) txtAdminPhone.setText(phoneParam);
                        if (txtAdminEmail != null && emailParam != null) txtAdminEmail.setText(emailParam);
                        if (txtAdminClassDay != null) txtAdminClassDay.setText(classDayParam != null && !classDayParam.isEmpty() ? classDayParam : "Not Set");
                    }
                    fetchAssignedStudentsCount(cloudRepo);
                }

                @Override
                public void onError(Exception e) {
                    if (txtAdminName != null && adminNameParam != null) txtAdminName.setText(adminNameParam);
                    if (txtAdminId != null && adminIdParam != null) txtAdminId.setText(adminIdParam);
                    if (txtAdminDepartment != null && deptParam != null) txtAdminDepartment.setText(deptParam);
                    if (txtAdminYear != null && yearParam != null) txtAdminYear.setText(yearParam);
                    if (txtAdminPhone != null && phoneParam != null) txtAdminPhone.setText(phoneParam);
                    if (txtAdminEmail != null && emailParam != null) txtAdminEmail.setText(emailParam);
                    if (txtAdminClassDay != null) txtAdminClassDay.setText(classDayParam != null && !classDayParam.isEmpty() ? classDayParam : "Not Set");

                    fetchAssignedStudentsCount(cloudRepo);
                }
            });
        } else {
            fetchAssignedStudentsCount(cloudRepo);
        }
    }

    private void fetchAssignedStudentsCount(TrackPointRepository cloudRepo) {
        cloudRepo.getAllStudents(new TrackPointRepository.RepositoryCallback<List<StudentDto>>() {
            @Override
            public void onSuccess(List<StudentDto> students) {
                int count = 0;
                if (students != null) {
                    for (StudentDto s : students) {
                        if (s.getAssignedAdmin() != null && adminNameParam != null && s.getAssignedAdmin().equalsIgnoreCase(adminNameParam)) {
                            count++;
                        }
                    }
                    if (count == 0 && !students.isEmpty()) {
                        count = students.size();
                    }
                }
                if (txtStudentsAssigned != null) {
                    txtStudentsAssigned.setText(String.valueOf(count));
                }
            }

            @Override
            public void onError(Exception e) {
                if (txtStudentsAssigned != null) {
                    txtStudentsAssigned.setText("0");
                }
            }
        });
    }

    private void showEditAdminDialog() {
        LinearLayout dialogCard = new LinearLayout(this);
        dialogCard.setOrientation(LinearLayout.VERTICAL);
        dialogCard.setBackgroundResource(R.drawable.bg_dialog_card);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.bg_dialog_header);
        header.setPadding(dpToPx(20), dpToPx(16), dpToPx(20), dpToPx(16));

        ImageView headerIcon = new ImageView(this);
        headerIcon.setImageResource(R.drawable.edit_symbol);
        headerIcon.setColorFilter(Color.WHITE);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dpToPx(22), dpToPx(22));
        iconParams.setMarginEnd(dpToPx(12));
        headerIcon.setLayoutParams(iconParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Edit Student Admin Profile");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);

        header.addView(headerIcon);
        header.addView(tvTitle);

        // Body (Form fields styled identical to Student Admin Add Form)
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.WHITE);
        LinearLayout bodyLayout = new LinearLayout(this);
        bodyLayout.setOrientation(LinearLayout.VERTICAL);
        bodyLayout.setBackgroundColor(Color.WHITE);
        int padding = dpToPx(20);
        bodyLayout.setPadding(padding, dpToPx(16), padding, dpToPx(16));
        scrollView.addView(bodyLayout);

        // 1. Student Admin Name
        bodyLayout.addView(createFieldLabel("Student Admin Name *"));
        final EditText edtName = createStyledEditText("Enter student admin name", adminNameParam != null ? adminNameParam : "", InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        bodyLayout.addView(edtName);

        // 2. Admin ID / Roll No
        bodyLayout.addView(createFieldLabel("Admin ID / Roll No *"));
        final EditText edtId = createStyledEditText("Enter admin ID", adminIdParam != null ? adminIdParam : "", InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        edtId.setEnabled(false); // Locked during edit to preserve unique key
        bodyLayout.addView(edtId);

        // 3. Department
        bodyLayout.addView(createFieldLabel("Department *"));
        final Spinner spDept = createStyledSpinner();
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
        spDept.setAdapter(deptAdapter);
        if (deptParam != null) {
            for (int i = 1; i < DEPARTMENTS.length; i++) {
                if (DEPARTMENTS[i].equalsIgnoreCase(deptParam)) {
                    spDept.setSelection(i);
                    break;
                }
            }
        }
        bodyLayout.addView(spDept);

        // 4. Year
        bodyLayout.addView(createFieldLabel("Year *"));
        final Spinner spYear = createStyledSpinner();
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
        spYear.setAdapter(yearAdapter);
        if (yearParam != null) {
            for (int i = 1; i < YEARS.length; i++) {
                if (YEARS[i].equalsIgnoreCase(yearParam)) {
                    spYear.setSelection(i);
                    break;
                }
            }
        }
        bodyLayout.addView(spYear);

        // 5. Assign Under Staff Admin (Dynamically populated from Database)
        bodyLayout.addView(createFieldLabel("Assign Under Staff Admin *"));
        final Spinner spAssignedStaffAdmin = createStyledSpinner();

        ArrayList<String> initialStaff = new ArrayList<>();
        initialStaff.add("Select Staff Admin");
        if (assignedStaffAdminParam != null && !assignedStaffAdminParam.isEmpty()) {
            initialStaff.add(assignedStaffAdminParam);
        }

        ArrayAdapter<String> initialStaffAdapter = new ArrayAdapter<String>(this, R.layout.spinner_item, initialStaff) {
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
        initialStaffAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spAssignedStaffAdmin.setAdapter(initialStaffAdapter);
        if (initialStaff.size() > 1) {
            spAssignedStaffAdmin.setSelection(1);
        }
        bodyLayout.addView(spAssignedStaffAdmin);

        TrackPointRepository cloudRepo = TrackPointRepository.getInstance(this);

        // Fetch live Staff Admins from Neon DB to populate the spinner
        cloudRepo.getAllStaffAdmins(new TrackPointRepository.RepositoryCallback<List<StaffAdminDto>>() {
            @Override
            public void onSuccess(List<StaffAdminDto> allStaff) {
                ArrayList<String> staffNames = new ArrayList<>();
                staffNames.add("Select Staff Admin");
                if (allStaff != null) {
                    for (StaffAdminDto sa : allStaff) {
                        if (sa.getName() != null && !staffNames.contains(sa.getName())) {
                            staffNames.add(sa.getName());
                        }
                    }
                }
                if (assignedStaffAdminParam != null && !assignedStaffAdminParam.isEmpty() && !staffNames.contains(assignedStaffAdminParam)) {
                    staffNames.add(assignedStaffAdminParam);
                }

                ArrayAdapter<String> liveStaffAdapter = new ArrayAdapter<String>(StudentAdminDetails.this, R.layout.spinner_item, staffNames) {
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
                liveStaffAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
                spAssignedStaffAdmin.setAdapter(liveStaffAdapter);

                if (assignedStaffAdminParam != null && !assignedStaffAdminParam.isEmpty()) {
                    for (int i = 1; i < staffNames.size(); i++) {
                        if (staffNames.get(i).equalsIgnoreCase(assignedStaffAdminParam)) {
                            spAssignedStaffAdmin.setSelection(i);
                            break;
                        }
                    }
                }
            }

            @Override
            public void onError(Exception e) {}
        });

        // 6. Phone Number
        bodyLayout.addView(createFieldLabel("Phone Number *"));
        final EditText edtPhone = createStyledEditText("Enter phone number", phoneParam != null ? phoneParam : "", InputType.TYPE_CLASS_PHONE);
        bodyLayout.addView(edtPhone);

        // 7. Email Address
        bodyLayout.addView(createFieldLabel("Email Address *"));
        final EditText edtEmail = createStyledEditText("Enter email address", emailParam != null ? emailParam : "", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        bodyLayout.addView(edtEmail);

        // 8. Day of Class
        bodyLayout.addView(createFieldLabel("Day of Class *"));
        final Spinner spClassDay = createStyledSpinner();
        ArrayAdapter<String> classDayAdapter = new ArrayAdapter<String>(this, R.layout.spinner_item, CLASS_DAYS) {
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
        if (classDayParam != null) {
            for (int i = 1; i < CLASS_DAYS.length; i++) {
                if (CLASS_DAYS[i].equalsIgnoreCase(classDayParam)) {
                    spClassDay.setSelection(i);
                    break;
                }
            }
        }
        bodyLayout.addView(spClassDay);

        // Footer Buttons
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setBackgroundColor(Color.WHITE);
        footer.setPadding(dpToPx(20), dpToPx(8), dpToPx(20), dpToPx(16));

        Button btnCancel = new Button(this);
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(Color.parseColor("#68738A"));
        btnCancel.setTextSize(14);
        btnCancel.setTypeface(null, Typeface.BOLD);
        btnCancel.setAllCaps(false);
        btnCancel.setBackgroundResource(R.drawable.bg_dialog_btn_cancel);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(0, dpToPx(48), 1f);
        cancelParams.setMarginEnd(dpToPx(8));
        btnCancel.setLayoutParams(cancelParams);

        Button btnSave = new Button(this);
        btnSave.setText("Save Changes");
        btnSave.setTextColor(Color.WHITE);
        btnSave.setTextSize(14);
        btnSave.setTypeface(null, Typeface.BOLD);
        btnSave.setAllCaps(false);
        btnSave.setBackgroundResource(R.drawable.action_card);
        btnSave.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4935B8")));
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(0, dpToPx(48), 1f);
        saveParams.setMarginStart(dpToPx(8));
        btnSave.setLayoutParams(saveParams);

        footer.addView(btnCancel);
        footer.addView(btnSave);

        dialogCard.addView(header);
        dialogCard.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        dialogCard.addView(footer);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogCard)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String newName = edtName.getText().toString().trim();
            String newId = edtId.getText().toString().trim();
            String newEmail = edtEmail.getText().toString().trim();
            String newPhone = edtPhone.getText().toString().trim();
            String newDept = spDept.getSelectedItemPosition() > 0 ? spDept.getSelectedItem().toString() : "";
            String newYear = spYear.getSelectedItemPosition() > 0 ? spYear.getSelectedItem().toString() : "";
            String selectedStaff = spAssignedStaffAdmin.getSelectedItemPosition() > 0 ? spAssignedStaffAdmin.getSelectedItem().toString() : "";
            String newClassDay = spClassDay.getSelectedItemPosition() > 0 ? spClassDay.getSelectedItem().toString() : "";

            if (newName.isEmpty() || newId.isEmpty() || newEmail.isEmpty() || newPhone.isEmpty()
                    || spDept.getSelectedItemPosition() == 0
                    || spYear.getSelectedItemPosition() == 0
                    || spAssignedStaffAdmin.getSelectedItemPosition() == 0
                    || selectedStaff.equals("Select Staff Admin")) {
                Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                Toast.makeText(this, "Enter valid email address", Toast.LENGTH_SHORT).show();
                return;
            }

            String formattedPhone = newPhone.startsWith("+91") ? newPhone : "+91 " + newPhone;

            StudentAdminDto adminDto = new StudentAdminDto(
                    newName,
                    newId,
                    newDept,
                    newYear,
                    newEmail,
                    formattedPhone,
                    "123",
                    0,
                    selectedStaff,
                    newClassDay
            );

            ConfirmationDialogHelper.showConfirmationDialog(
                    this,
                    ConfirmationDialogHelper.ActionType.UPDATE,
                    "Confirm Update Student Admin",
                    "Are you sure you want to save changes for " + newName + "?",
                    "Save Changes",
                    () -> {
                        btnSave.setEnabled(false);
                        cloudRepo.updateStudentAdmin(adminIdParam, adminDto, new TrackPointRepository.RepositoryCallback<StudentAdminDto>() {
                            @Override
                            public void onSuccess(StudentAdminDto result) {
                                btnSave.setEnabled(true);
                                adminNameParam = newName;
                                adminIdParam = newId;
                                emailParam = newEmail;
                                phoneParam = formattedPhone;
                                deptParam = newDept;
                                yearParam = newYear;
                                assignedStaffAdminParam = selectedStaff;
                                classDayParam = newClassDay;

                                loadAdminDetails();
                                setResult(RESULT_OK);
                                Toast.makeText(StudentAdminDetails.this, "Student Admin profile updated in Neon database!", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                            }

                            @Override
                            public void onError(Exception e) {
                                btnSave.setEnabled(true);
                                Toast.makeText(StudentAdminDetails.this, "Failed to update student admin: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
            );
        });

        dialog.show();
    }

    private void showDeleteConfirmationDialog() {
        String deleteKey = adminIdParam != null && !adminIdParam.isEmpty() ? adminIdParam : (emailParam != null && !emailParam.isEmpty() ? emailParam : adminNameParam);
        ConfirmationDialogHelper.showConfirmationDialog(
                this,
                ConfirmationDialogHelper.ActionType.DELETE,
                "Confirm Delete Student Admin",
                "Are you sure you want to remove " + (adminNameParam != null && !adminNameParam.isEmpty() ? adminNameParam : "this Student Admin") + " from Neon database? This action cannot be undone.",
                "Delete Student Admin",
                () -> {
                    if (deleteKey != null && !deleteKey.isEmpty()) {
                        TrackPointRepository.getInstance(StudentAdminDetails.this).deleteStudentAdmin(deleteKey, new TrackPointRepository.RepositoryCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                setResult(RESULT_OK);
                                Toast.makeText(StudentAdminDetails.this, (adminNameParam != null && !adminNameParam.isEmpty() ? adminNameParam : "Student Admin") + " removed from Neon database!", Toast.LENGTH_SHORT).show();
                                finish();
                            }

                            @Override
                            public void onError(Exception e) {
                                Toast.makeText(StudentAdminDetails.this, "Failed to delete student admin: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        finish();
                    }
                }
        );
    }

    private TextView createFieldLabel(String labelText) {
        TextView tv = new TextView(this);
        tv.setText(labelText);
        tv.setTextColor(Color.parseColor("#26334D"));
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextSize(13);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dpToPx(8), 0, dpToPx(4));
        tv.setLayoutParams(params);
        return tv;
    }

    private EditText createStyledEditText(String hint, String text, int inputType) {
        EditText edt = new EditText(this);
        edt.setHint(hint);
        if (text != null) edt.setText(text);
        if (inputType != 0) edt.setInputType(inputType);
        edt.setTextColor(Color.parseColor("#18233F"));
        edt.setHintTextColor(Color.parseColor("#9299AA"));
        edt.setTextSize(14);
        edt.setBackgroundResource(R.drawable.input_box);
        int pLR = dpToPx(14);
        int pTB = dpToPx(10);
        edt.setPadding(pLR, pTB, pLR, pTB);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(48)
        );
        params.setMargins(0, 0, 0, dpToPx(12));
        edt.setLayoutParams(params);
        return edt;
    }

    private Spinner createStyledSpinner() {
        Spinner sp = new Spinner(this);
        sp.setBackgroundResource(R.drawable.spinner_box);
        int pS = dpToPx(12);
        int pE = dpToPx(32);
        sp.setPadding(pS, 0, pE, 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(48)
        );
        params.setMargins(0, 0, 0, dpToPx(12));
        sp.setLayoutParams(params);
        return sp;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
