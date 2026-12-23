package com.example.unieats.activities.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.unieats.R;
import com.example.unieats.helpers.DataRepository;

public class PasswordRestoreActivity extends AppCompatActivity {

    private EditText etEmailPhone;
    private Button btnSendOtp;
    private TextView tvBackToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_password_restore);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupListeners();
    }

    private void initViews() {
        etEmailPhone = findViewById(R.id.etEmailPhone);
        btnSendOtp = findViewById(R.id.btnSendOtp);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);
    }

    private void setupListeners() {
        btnSendOtp.setOnClickListener(v -> {
            String email = etEmailPhone.getText().toString().trim();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmailPhone.setError("Vui lòng nhập email hợp lệ");
                return;
            }
            btnSendOtp.setEnabled(false);
            DataRepository.sendPasswordReset(email, new DataRepository.Callback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    btnSendOtp.setEnabled(true);
                    Toast.makeText(PasswordRestoreActivity.this, "Đã gửi liên kết đặt lại mật khẩu tới " + email, Toast.LENGTH_LONG).show();
                }

                @Override
                public void onError(String message) {
                    btnSendOtp.setEnabled(true);
                    Toast.makeText(PasswordRestoreActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        });

        tvBackToLogin.setOnClickListener(v -> {
            Intent intent = new Intent(PasswordRestoreActivity.this, SigninActivity.class);
            startActivity(intent);
            finish();
        });
    }
}
