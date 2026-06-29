package com.example.omtracker;

import android.util.Log;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class FirebaseHelper {

    private static FirebaseHelper instance;
    private final FirebaseFirestore db;

    private FirebaseHelper() {
        db = FirebaseFirestore.getInstance();
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }

    public void generateFamilyCode(String parentId, OnCodeGeneratedListener listener) {
        String code = String.format(Locale.US, "%06d", new Random().nextInt(1000000));
        Log.d("FirebaseHelper", "Generating code: " + code + " for parent: " + parentId);
        
        Map<String, Object> data = new HashMap<>();
        data.put("parentId", parentId);
        data.put("code", code);

        db.collection("families").document(code)
                .set(data)
                .addOnSuccessListener(aVoid -> {
                    Log.d("FirebaseHelper", "Code saved successfully to Firestore");
                    listener.onSuccess(code);
                })
                .addOnFailureListener(e -> {
                    Log.e("FirebaseHelper", "Failed to save code: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
    }

    public void joinFamily(String childId, String code, OnJoinListener listener) {
        Log.d("FirebaseHelper", "Child: " + childId + " attempting to join with code: " + code);
        db.collection("families").document(code)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String parentId = documentSnapshot.getString("parentId");
                        Log.d("FirebaseHelper", "Found parent: " + parentId + " for code: " + code);
                        
                        Map<String, Object> childData = new HashMap<>();
                        childData.put("parentId", parentId);
                        childData.put("familyCode", code);

                        db.collection("users").document(childId)
                                .set(childData, SetOptions.merge())
                                .addOnSuccessListener(aVoid -> {
                                    Log.d("FirebaseHelper", "Child data updated successfully");
                                    listener.onSuccess(parentId);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e("FirebaseHelper", "Failed to update child data: " + e.getMessage());
                                    listener.onFailure(e.getMessage());
                                });
                    } else {
                        Log.w("FirebaseHelper", "No family found for code: " + code);
                        listener.onFailure("Invalid Family Code - Code does not exist in database");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("FirebaseHelper", "Error fetching code: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
    }

    public void updateChildLocation(String childId, double lat, double lon) {
        Map<String, Object> data = new HashMap<>();
        data.put("latitude", lat);
        data.put("longitude", lon);
        data.put("lastUpdated", com.google.firebase.Timestamp.now());

        Log.d("FirebaseHelper", "Updating location for child: " + childId + " at " + lat + ", " + lon);

        db.collection("users").document(childId)
                .set(data, SetOptions.merge())
                .addOnSuccessListener(aVoid -> Log.d("FirebaseHelper", "Location updated successfully in Firestore"))
                .addOnFailureListener(e -> Log.e("FirebaseHelper", "Location update failed: " + e.getMessage()));
    }

    public interface OnCodeGeneratedListener {
        void onSuccess(String code);
        void onFailure(String error);
    }

    public interface OnJoinListener {
        void onSuccess(String parentId);
        void onFailure(String error);
    }
}