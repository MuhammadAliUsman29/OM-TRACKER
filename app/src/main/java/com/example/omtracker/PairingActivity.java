package com.example.omtracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.UUID;

public class PairingActivity extends AppCompatActivity {

    public static final String KEY_PAIRED = "is_paired";
    public static final String KEY_PARENT_ID = "parent_id";
    public static final String KEY_FAMILY_CODE = "family_code";
    public static final String KEY_USER_ID = "user_id";

    private String role;
    private String userId;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pairing);

        prefs = getSharedPreferences(RoleSelectionActivity.PREFS_NAME, MODE_PRIVATE);
        role = prefs.getString(RoleSelectionActivity.KEY_ROLE, "");
        
        // Simple unique ID for now (until Firebase Auth is fully integrated)
        userId = prefs.getString(KEY_USER_ID, null);
        if (userId == null) {
            userId = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_USER_ID, userId).apply();
        }

        LinearLayout parentSection = findViewById(R.id.parent_section);
        LinearLayout childSection = findViewById(R.id.child_section);

        if (RoleSelectionActivity.ROLE_PARENT.equals(role)) {
            parentSection.setVisibility(View.VISIBLE);
            setupParentUI();
        } else {
            childSection.setVisibility(View.VISIBLE);
            setupChildUI();
        }
    }

    private void setupParentUI() {
        TextView tvCode = findViewById(R.id.tv_family_code);
        MaterialButton btnGenerate = findViewById(R.id.btn_generate_code);
        MaterialButton btnContinue = findViewById(R.id.btn_parent_continue);
        MaterialButton btnShare = findViewById(R.id.btn_share_code);

        // Check if already has a code
        String existingCode = prefs.getString(KEY_FAMILY_CODE, null);
        if (existingCode != null) {
            tvCode.setText(existingCode);
            btnContinue.setVisibility(View.VISIBLE);
            btnShare.setVisibility(View.VISIBLE);
        }

        btnGenerate.setOnClickListener(v -> {
            // Generate locally first so user can see it immediately
            String localCode = String.format(java.util.Locale.US, "%06d", new java.util.Random().nextInt(1000000));
            tvCode.setText(localCode);
            btnShare.setVisibility(View.VISIBLE);
            btnContinue.setVisibility(View.VISIBLE);
            
            FirebaseHelper.getInstance().generateFamilyCode(userId, new FirebaseHelper.OnCodeGeneratedListener() {
                @Override
                public void onSuccess(String code) {
                    // Update if Firestore gives a different code (unlikely in this impl)
                    tvCode.setText(code);
                    prefs.edit().putString(KEY_FAMILY_CODE, code).apply();
                    prefs.edit().putBoolean(KEY_PAIRED, true).apply();
                    Toast.makeText(PairingActivity.this, getString(R.string.code_generated), Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onFailure(String error) {
                    // Still keep the local code so user can use the app
                    prefs.edit().putString(KEY_FAMILY_CODE, localCode).apply();
                    prefs.edit().putBoolean(KEY_PAIRED, true).apply();
                    
                    String message = "Note: Using offline code. Please enable Firestore in console later. Error: " + error;
                    Toast.makeText(PairingActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        });

        btnShare.setOnClickListener(v -> {
            String code = tvCode.getText().toString();
            if (!code.equals("------")) {
                Intent sendIntent = new Intent();
                sendIntent.setAction(Intent.ACTION_SEND);
                sendIntent.putExtra(Intent.EXTRA_TEXT, getString(R.string.share_code_text, code));
                sendIntent.setType("text/plain");

                Intent shareIntent = Intent.createChooser(sendIntent, null);
                startActivity(shareIntent);
            }
        });

        btnContinue.setOnClickListener(v -> {
            Intent intent = new Intent(PairingActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void setupChildUI() {
        EditText etCode = findViewById(R.id.et_code);
        MaterialButton btnJoin = findViewById(R.id.btn_join_family);

        btnJoin.setOnClickListener(v -> {
            String code = etCode.getText().toString().trim();
            if (code.length() != 6) {
                Toast.makeText(this, getString(R.string.enter_6_digits), Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseHelper.getInstance().joinFamily(userId, code, new FirebaseHelper.OnJoinListener() {
                @Override
                public void onSuccess(String parentId) {
                    prefs.edit().putBoolean(KEY_PAIRED, true).apply();
                    prefs.edit().putString(KEY_PARENT_ID, parentId).apply();
                    prefs.edit().putString(KEY_FAMILY_CODE, code).apply();
                    
                    Toast.makeText(PairingActivity.this, getString(R.string.connected_success), Toast.LENGTH_SHORT).show();
                    
                    Intent intent = new Intent(PairingActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }

                @Override
                public void onFailure(String error) {
                    Toast.makeText(PairingActivity.this, getString(R.string.failed_connect, error), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
}