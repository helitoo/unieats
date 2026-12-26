package com.example.unieats.activities.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.unieats.R;
import com.example.unieats.activities.MainActivity;
import com.example.unieats.entities.User;
import com.example.unieats.helpers.DataRepository;

public class SignupActivity extends AppCompatActivity {

    private EditText etFullName, etEmailPhone, etPassword, etConfirmPassword;
    private CheckBox cbTerms;
    private Button btnSignup;
    private TextView tvSignInPrompt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_signup);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupListeners();
    }

    private void initViews() {
        etFullName = findViewById(R.id.etFullName);
        etEmailPhone = findViewById(R.id.etEmailPhone);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        cbTerms = findViewById(R.id.cbTerms);
        btnSignup = findViewById(R.id.btnSignup);
        tvSignInPrompt = findViewById(R.id.tvSignInPrompt);
    }

    private void setupListeners() {
        SigninActivity.setupPasswordToggle(etPassword, findViewById(R.id.tvTogglePassword));
        SigninActivity.setupPasswordToggle(etConfirmPassword, findViewById(R.id.tvToggleConfirmPassword));

        btnSignup.setOnClickListener(v -> performSignup());

        tvSignInPrompt.setOnClickListener(v -> {
            Intent intent = new Intent(SignupActivity.this, SigninActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void performSignup() {
        String name = etFullName.getText().toString().trim();
        String email = etEmailPhone.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirmPassword.getText().toString();

        if (name.isEmpty()) {
            etFullName.setError("Vui lòng nhập họ tên");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmailPhone.setError("Vui lòng nhập email hợp lệ");
            return;
        }
        String problem = passwordProblem(password);
        if (problem != null) {
            etPassword.requestFocus(); // the error popup only opens on the focused field
            etPassword.setError(problem);
            return;
        }
        if (!password.equals(confirm)) {
            etConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            return;
        }
        if (!cbTerms.isChecked()) {
            Toast.makeText(this, "Vui lòng đồng ý với điều khoản sử dụng!", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSignup.setEnabled(false);
        DataRepository.signUp(name, email, password, new DataRepository.Callback<User>() {
            @Override
            public void onSuccess(User user) {
                Toast.makeText(SignupActivity.this, "Tạo tài khoản thành công!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(SignupActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message) {
                btnSignup.setEnabled(true);
                Toast.makeText(SignupActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Mirrors the Firebase Auth password policy (Console > Authentication > Settings); lists every unmet rule, null when the password complies. */
    static String passwordProblem(String password) {
        StringBuilder missing = new StringBuilder();
        if (password.length() < 6) missing.append("\n• ít nhất 6 ký tự");
        if (!password.matches(".*[A-Z].*")) missing.append("\n• ít nhất 1 chữ hoa");
        if (!password.matches(".*[a-z].*")) missing.append("\n• ít nhất 1 chữ thường");
        if (!password.matches(".*[0-9].*")) missing.append("\n• ít nhất 1 chữ số");
        if (!password.matches(".*[^A-Za-z0-9].*")) missing.append("\n• ít nhất 1 ký tự đặc biệt");
        return missing.length() == 0 ? null : "Mật khẩu phải có:" + missing;
    }
}
