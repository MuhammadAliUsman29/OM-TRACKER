package com.example.omtracker;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Objects;

public class MainActivity extends AppCompatActivity {

    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check for saved role
        SharedPreferences prefs = getSharedPreferences(RoleSelectionActivity.PREFS_NAME, MODE_PRIVATE);
        role = prefs.getString(RoleSelectionActivity.KEY_ROLE, null);

        if (role == null) {
            // No role selected, redirect to RoleSelectionActivity
            Intent intent = new Intent(this, RoleSelectionActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        // Check if paired
        boolean isPaired = prefs.getBoolean(PairingActivity.KEY_PAIRED, false);
        if (!isPaired) {
            Intent intent = new Intent(this, PairingActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        TextView welcomeText = findViewById(R.id.welcome_text);
        com.google.android.material.button.MaterialButton btnViewMap = findViewById(R.id.btn_view_map);

        if (welcomeText != null) {
            String roleDisplayName = Objects.equals(role, RoleSelectionActivity.ROLE_PARENT) ? getString(R.string.i_am_parent) : getString(R.string.i_am_child);
            welcomeText.setText(getString(R.string.welcome_message, roleDisplayName));
        }

        if (RoleSelectionActivity.ROLE_PARENT.equals(role)) {
            btnViewMap.setVisibility(android.view.View.VISIBLE);
            btnViewMap.setOnClickListener(v -> {
                startActivity(new Intent(this, ChildMapActivity.class));
            });
        } else if (RoleSelectionActivity.ROLE_CHILD.equals(role)) {
            checkPermissionsAndStartService();
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void checkPermissionsAndStartService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.POST_NOTIFICATIONS
                });
            } else {
                startLocationService();
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            } else {
                startLocationService();
            }
        }
    }

    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> {
                Boolean fineLocation = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                if (fineLocation != null && fineLocation) {
                    startLocationService();
                } else {
                    Toast.makeText(this, "Location permission required for tracking", Toast.LENGTH_LONG).show();
                }
            }
    );

    private void startLocationService() {
        Intent intent = new Intent(this, LocationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }
}