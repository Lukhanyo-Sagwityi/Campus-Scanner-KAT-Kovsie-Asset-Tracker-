package com.lsagwityi.campusscanner;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScanAssetActivity extends AppCompatActivity {

    private TextView tvQrResult;
    private ImageView imagePreview;
    private RadioGroup rgCondition;
    private EditText etLocation, etNotes;
    private Button btnCapture, btnSave;

    private DatabaseHelper db;
    private FusedLocationProviderClient fusedLocationClient;

    private String qrCode = "";
    @Nullable
    private String photoUri = "";

    private double currentLat = 0.0, currentLng = 0.0;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<com.journeyapps.barcodescanner.ScanOptions> qrLauncher =
            registerForActivityResult(new com.journeyapps.barcodescanner.ScanContract(), result -> {
                if (result != null && result.getContents() != null) {
                    qrCode = result.getContents();
                    tvQrResult.setText("QR Code: " + qrCode);

                    // Show input fields
                    btnCapture.setVisibility(android.view.View.VISIBLE);
                    rgCondition.setVisibility(android.view.View.VISIBLE);
                    etLocation.setVisibility(android.view.View.VISIBLE);
                    etNotes.setVisibility(android.view.View.VISIBLE);
                    btnSave.setVisibility(android.view.View.VISIBLE);

                    getCurrentLocation();
                } else {
                    tvQrResult.setText("No QR code detected. Try again.");
                    finish();
                }
            });

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    Bitmap bitmap = (Bitmap) (extras != null ? extras.get("data") : null);
                    if (bitmap != null) {
                        imagePreview.setImageBitmap(bitmap);
                        imagePreview.setVisibility(android.view.View.VISIBLE);
                        photoUri = saveBitmapToMediaStore(bitmap);
                    } else {
                        Toast.makeText(this, "No preview from camera", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.scan_assets);

        db = new DatabaseHelper(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        tvQrResult = findViewById(R.id.tvQrResult);
        imagePreview = findViewById(R.id.imagePreview);
        rgCondition = findViewById(R.id.rgCondition);
        etLocation = findViewById(R.id.etLocation);
        etNotes = findViewById(R.id.etNotes);
        btnCapture = findViewById(R.id.btnCapture);
        btnSave = findViewById(R.id.btnSave);

        com.journeyapps.barcodescanner.ScanOptions options = new com.journeyapps.barcodescanner.ScanOptions();
        options.setPrompt("Scan an asset QR code");
        options.setBeepEnabled(true);
        options.setOrientationLocked(true);
        qrLauncher.launch(options);

        btnCapture.setOnClickListener(v -> {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cameraLauncher.launch(intent);
        });

        btnSave.setOnClickListener(v -> saveAsset());
    }

    private void saveAsset() {
        String locationText = etLocation.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();

        int selectedId = rgCondition.getCheckedRadioButtonId();
        String assetCondition = "";
        if (selectedId != -1) {
            // Cast to RadioButton to guarantee proper typing in all SDK versions
            RadioButton selectedRadio = (RadioButton) findViewById(selectedId);
            if (selectedRadio != null) {
                assetCondition = selectedRadio.getText().toString();
            }
        }

        if (qrCode.isEmpty()) {
            Toast.makeText(this, "QR code missing", Toast.LENGTH_SHORT).show();
            return;
        }
        if (photoUri == null || photoUri.isEmpty()) {
            Toast.makeText(this, "Capture a photo", Toast.LENGTH_SHORT).show();
            return;
        }
        if (locationText.isEmpty() || assetCondition.isEmpty()) {
            Toast.makeText(this, "Enter location & condition", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentLat == 0.0 || currentLng == 0.0) {
            Toast.makeText(this, "GPS location not detected yet", Toast.LENGTH_SHORT).show();
            return;
        }

        final String finalCondition = assetCondition;
        final String finalLocation = locationText;
        final String finalNotes = notes;

        executor.execute(() -> {
            long rowId = db.insertAssetReturnId(
                    "Unknown",
                    qrCode,
                    photoUri,
                    finalCondition,
                    finalLocation,
                    currentLat,
                    currentLng,
                    finalNotes,
                    "Pending"
            );

            runOnUiThread(() -> {
                if (rowId != -1) {
                    Toast.makeText(this, "Asset saved successfully", Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(this, AssetListActivity.class);

                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this, "Failed to save asset (check QR or DB)", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private String saveBitmapToMediaStore(Bitmap bitmap) {
        ContentResolver resolver = getContentResolver();
        ContentValues values = new ContentValues();
        String fileName = "asset_" + System.currentTimeMillis() + ".jpg";
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        }
        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) return "";
        try {
            try (java.io.OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) return "";
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                resolver.update(uri, values, null, null);
            }
            return uri.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    private void getCurrentLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 100);
            return;
        }
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        currentLat = location.getLatitude();
                        currentLng = location.getLongitude();
                    } else {
                        Toast.makeText(this, "Unable to fetch GPS", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocation();
        } else {
            Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
        }
    }
}
