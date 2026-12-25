package com.example.unieats.activities.profiles;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unieats.R;
import com.example.unieats.adapters.ManageUserAdapter;
import com.example.unieats.entities.User;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.TextHelper;

import java.util.ArrayList;
import java.util.List;

public class ManageUserActivity extends AppCompatActivity {

    private ImageView tvBack;
    private EditText etUserSearch;
    private RecyclerView rvUsers;
    private TextView tvTotalUsersCount, tvActiveUsersCount, tvDisabledUsersCount;

    private final List<User> fullUserList = new ArrayList<>();
    private final List<User> displayUserList = new ArrayList<>();
    private ManageUserAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_manage_user);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupUserList();
        setupListeners();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        etUserSearch = findViewById(R.id.etUserSearch);
        rvUsers = findViewById(R.id.rvUsers);
        rvUsers.setLayoutManager(new LinearLayoutManager(this));

        tvTotalUsersCount = findViewById(R.id.tvTotalUsersCount);
        tvActiveUsersCount = findViewById(R.id.tvActiveUsersCount);
        tvDisabledUsersCount = findViewById(R.id.tvDisabledUsersCount);
    }

    private void setupUserList() {
        adapter = new ManageUserAdapter(displayUserList, () -> updateStatistics(fullUserList));
        rvUsers.setAdapter(adapter);
        DataRepository.getUsers(new DataRepository.Callback<List<User>>() {
            @Override
            public void onSuccess(List<User> users) {
                fullUserList.clear();
                fullUserList.addAll(users);
                updateStatistics(fullUserList);
                filterUsers(etUserSearch != null ? etUserSearch.getText().toString() : "");
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ManageUserActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void filterUsers(String query) {
        displayUserList.clear();
        if (query == null || query.trim().isEmpty()) {
            displayUserList.addAll(fullUserList);
        } else {
            String plain = TextHelper.removeAccents(query).trim();
            for (User u : fullUserList) {
                if (TextHelper.removeAccents(u.getName()).contains(plain) ||
                    TextHelper.removeAccents(u.getEmail()).contains(plain) ||
                    TextHelper.removeAccents(u.getPhone()).contains(plain) ||
                    TextHelper.removeAccents(u.getRole()).contains(plain)) {
                    displayUserList.add(u);
                }
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void updateStatistics(List<User> userList) {
        int total = userList.size();
        int activeCount = 0;
        int disabledCount = 0;

        for (User u : userList) {
            if (u.isActive()) {
                activeCount++;
            } else {
                disabledCount++;
            }
        }

        if (tvTotalUsersCount != null) tvTotalUsersCount.setText(String.valueOf(total));
        if (tvActiveUsersCount != null) tvActiveUsersCount.setText(String.valueOf(activeCount));
        if (tvDisabledUsersCount != null) tvDisabledUsersCount.setText(String.valueOf(disabledCount));
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> finish());

        if (etUserSearch != null) {
            etUserSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filterUsers(s.toString());
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
    }
}
