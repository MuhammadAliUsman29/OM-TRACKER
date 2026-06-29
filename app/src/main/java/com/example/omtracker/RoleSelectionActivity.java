package com.example.omtracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

public class RoleSelectionActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "KidGuardPrefs";
    public static final String KEY_ROLE = "user_role";
    public static final String ROLE_PARENT = "parent";
    public static final String ROLE_CHILD = "child";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_selection);

        MaterialButton btnParent = findViewById(R.id.btn_parent);
        MaterialButton btnChild = findViewById(R.id.btn_child);

        btnParent.setOnClickListener(v -> saveRoleAndContinue(ROLE_PARENT));
        btnChild.setOnClickListener(v -> saveRoleAndContinue(ROLE_CHILD));
    }

    private void saveRoleAndContinue(String role) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_ROLE, role).apply();

        Toast.makeText(this, "Role saved: " + role, Toast.LENGTH_SHORT).show();

        // Navigate to MainActivity
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}