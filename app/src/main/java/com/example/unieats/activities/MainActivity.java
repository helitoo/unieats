package com.example.unieats.activities;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.unieats.R;
import com.example.unieats.activities.auth.SigninActivity;
import com.example.unieats.fragments.HomeFragment;
import com.example.unieats.fragments.ProfileFragment;
import com.example.unieats.fragments.SearchFragment;
import com.example.unieats.fragments.TrendingFragment;
import com.example.unieats.entities.User;
import com.example.unieats.helpers.AuthManager;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.FooterHelper;
import com.example.unieats.helpers.LocationHelper;

import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_TAB = "tab";

    private FooterHelper.Tab currentTab = FooterHelper.Tab.HOME;

    // Distances on Home/Search need location; re-render the current tab once granted.
    private final ActivityResultLauncher<String[]> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), (Map<String, Boolean> result) -> {
                if (result.containsValue(true)) switchTab(currentTab);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check authentication state on launch
        if (!AuthManager.isLoggedIn(this)) {
            Intent intent = new Intent(this, SigninActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (savedInstanceState != null) {
            currentTab = FooterHelper.Tab.valueOf(savedInstanceState.getString(STATE_TAB, currentTab.name()));
        }
        FooterHelper.setupFooter(this, currentTab);

        // Re-check the profile on every cold start: a disabled account is signed out here.
        DataRepository.loadCurrentUser(new DataRepository.Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isDestroyed()) return;
                showFirstTab();
                if (!LocationHelper.hasPermission(MainActivity.this)) {
                    locationPermission.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
                }
            }

            @Override
            public void onError(String message) {
                if (isDestroyed()) return;
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                // A disabled account is already signed out; a temporary failure must not log the user out.
                if (AuthManager.isLoggedIn(MainActivity.this)) showFirstTab();
                else AuthManager.goToSignin(MainActivity.this);
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_TAB, currentTab.name());
    }

    /** Opens the tab the intent asks for, unless Android already restored the one the user was on. */
    private void showFirstTab() {
        if (getSupportFragmentManager().findFragmentById(R.id.fragment_container) == null) handleIntent(getIntent());
    }

    private void handleIntent(Intent intent) {
        if (intent == null) {
            switchTab(FooterHelper.Tab.HOME);
            return;
        }

        String tabExtra = intent.getStringExtra("EXTRA_TAB");
        String queryExtra = intent.getStringExtra("EXTRA_SEARCH_QUERY");

        if (tabExtra != null) {
            try {
                FooterHelper.Tab tab = FooterHelper.Tab.valueOf(tabExtra);
                switchTab(tab, queryExtra);
            } catch (Exception e) {
                switchTab(FooterHelper.Tab.HOME);
            }
        } else if (queryExtra != null) {
            switchTab(FooterHelper.Tab.SEARCH, queryExtra);
        } else if (getSupportFragmentManager().findFragmentById(R.id.fragment_container) == null) {
            switchTab(FooterHelper.Tab.HOME);
        }
    }

    public void switchTab(FooterHelper.Tab tab) {
        switchTab(tab, null);
    }

    public void switchTab(FooterHelper.Tab tab, String query) {
        currentTab = tab;
        FooterHelper.highlightTab(this, tab);

        Fragment fragment;
        switch (tab) {
            case SEARCH:
                fragment = SearchFragment.newInstance(query);
                break;
            case TRENDING:
                fragment = new TrendingFragment();
                break;
            case PROFILE:
                fragment = new ProfileFragment();
                break;
            case HOME:
            default:
                fragment = new HomeFragment();
                break;
        }

        FragmentManager fragmentManager = getSupportFragmentManager();
        fragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commitAllowingStateLoss(); // the profile may arrive after the user pressed Home
    }
}
