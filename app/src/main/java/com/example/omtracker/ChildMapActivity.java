package com.example.omtracker;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class ChildMapActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private Marker childMarker;
    private TextView tvStatus, tvLastUpdated;
    private ListenerRegistration locationListener;
    private String familyCode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_child_map);

        tvStatus = findViewById(R.id.tv_child_status);
        tvLastUpdated = findViewById(R.id.tv_last_updated);

        SharedPreferences prefs = getSharedPreferences(RoleSelectionActivity.PREFS_NAME, MODE_PRIVATE);
        familyCode = prefs.getString(PairingActivity.KEY_FAMILY_CODE, "");

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        listenToChildLocation();
    }

    private void listenToChildLocation() {
        if (familyCode.isEmpty()) {
            Log.w("ChildMapActivity", "Family code is empty, cannot listen to location");
            return;
        }

        Log.d("ChildMapActivity", "Listening to location for familyCode: " + familyCode);

        // In a real app, you'd find the child linked to this family code
        // For this demo, we'll listen to the collection of users with this familyCode
        locationListener = FirebaseFirestore.getInstance().collection("users")
                .whereEqualTo("familyCode", familyCode)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e("ChildMapActivity", "Listen failed.", error);
                        return;
                    }

                    if (value != null && !value.isEmpty()) {
                        Log.d("ChildMapActivity", "Received location update from Firestore: " + value.size() + " documents");
                        DocumentSnapshot doc = value.getDocuments().get(0); // For simplicity, take the first child
                        Double lat = doc.getDouble("latitude");
                        Double lon = doc.getDouble("longitude");
                        Timestamp timestamp = doc.getTimestamp("lastUpdated");

                        Log.d("ChildMapActivity", "Child location: " + lat + ", " + lon);

                        if (lat != null && lon != null) {
                            LatLng childLatLng = new LatLng(lat, lon);
                            updateMarker(childLatLng);
                            updateUI(timestamp);
                        }
                    } else {
                        Log.d("ChildMapActivity", "No child found for this family code");
                    }
                });
    }

    private void updateMarker(LatLng latLng) {
        if (childMarker == null) {
            childMarker = mMap.addMarker(new MarkerOptions().position(latLng).title("Child"));
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f));
        } else {
            childMarker.setPosition(latLng);
        }
    }

    private void updateUI(Timestamp timestamp) {
        tvStatus.setText(getString(R.string.child_online));
        if (timestamp != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            tvLastUpdated.setText(getString(R.string.last_updated, sdf.format(timestamp.toDate())));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationListener != null) {
            locationListener.remove();
        }
    }
}