package com.example.unieats.activities.profiles;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.unieats.R;
import com.example.unieats.activities.auth.PasswordRestoreActivity;
import com.example.unieats.entities.User;
import com.example.unieats.helpers.DataRepository;

public class EditProfileActivity extends AppCompatActivity {

    private ImageView tvBack;
    private TextView tvChangePassword;
    private EditText etName, etEmail, etPhone;
    private Button btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        loadProfileData();
        setupListeners();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        tvChangePassword = findViewById(R.id.tvChangePassword);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        btnSave = findViewById(R.id.btnSave);
    }

    private void loadProfileData() {
        btnSave.setEnabled(false); // saving before the profile is loaded would erase the phone number
        DataRepository.requireUser(new DataRepository.Callback<User>() {
            @Override
            public void onSuccess(User u) {
                etName.setText(u.getName());
                etEmail.setText(u.getEmail());
                etPhone.setText(u.getPhone());
                btnSave.setEnabled(true);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> finish());

        tvChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(EditProfileActivity.this, PasswordRestoreActivity.class);
            startActivity(intent);
        });

        btnSave.setOnClickListener(v -> {
            String newName = etName.getText().toString().trim();
            String newPhone = etPhone.getText().toString().trim();

            if (newName.isEmpty()) {
                etName.setError("Vui lòng nhập họ tên!");
                return;
            }

            if (!newPhone.isEmpty() && !newPhone.matches("^0\\d{9,10}$")) {
                etPhone.setError("Số điện thoại không hợp lệ (10–11 số, bắt đầu bằng 0)");
                return;
            }

            btnSave.setEnabled(false);
            DataRepository.updateProfile(newName, newPhone, new DataRepository.Callback<User>() {
                @Override
                public void onSuccess(User result) {
                    Toast.makeText(EditProfileActivity.this, "Cập nhật hồ sơ thành công!", Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onError(String message) {
                    btnSave.setEnabled(true);
                    Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        });
    }
}
