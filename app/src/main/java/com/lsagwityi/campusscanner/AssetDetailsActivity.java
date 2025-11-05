package com.lsagwityi.campusscanner;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapView;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

public class AssetDetailsActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String MAPVIEW_BUNDLE_KEY = "MapViewBundleKey";

    private ImageView imageAsset, imageQrCode;
    private MapView mapView;
    private TextView textQrCode, textCondition, textNotes;

    private DatabaseHelper dbHelper;
    private int assetId;
    private AssetModel asset;
    private GoogleMap googleMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.asset_details);

        dbHelper       = new DatabaseHelper(this);
        imageAsset     = findViewById(R.id.imageAsset);
        imageQrCode    = findViewById(R.id.imageQrCode);
        mapView        = findViewById(R.id.mapView);
        textQrCode     = findViewById(R.id.textQrCode);
        textCondition  = findViewById(R.id.textCondition);
        textNotes      = findViewById(R.id.textNotes);

        Bundle mapViewBundle = null;
        if (savedInstanceState != null) {
            mapViewBundle = savedInstanceState.getBundle(MAPVIEW_BUNDLE_KEY);
        }
        mapView.onCreate(mapViewBundle);
        mapView.getMapAsync(this);

        assetId = getIntent().getIntExtra("assetId", -1);
        if (assetId != -1) {
            asset = dbHelper.getAssetById(assetId);
            if (asset != null) displayAssetDetails(asset);
        }
    }

    private void displayAssetDetails(AssetModel asset) {
        if (asset == null) return;

        // Load photo safely
        if (!TextUtils.isEmpty(asset.getPhotoUri())) {
            Glide.with(this).load(Uri.parse(asset.getPhotoUri())).into(imageAsset);
        } else {
            imageAsset.setImageResource(R.mipmap.ic_launcher);
        }

        try {
            String qr = asset.getQrCode();
            if (!TextUtils.isEmpty(qr)) {
                BarcodeEncoder encoder = new BarcodeEncoder();
                Bitmap bmp = encoder.encodeBitmap(qr, BarcodeFormat.QR_CODE, 512, 512);
                imageQrCode.setImageBitmap(bmp);
                textQrCode.setText(qr);
            } else {
                imageQrCode.setImageResource(R.drawable.ic_qr_placholder); // add placeholder drawable
                textQrCode.setText("No QR");
            }
        } catch (Exception e) {
            e.printStackTrace();
            imageQrCode.setImageResource(R.mipmap.ic_launcher);
            if (asset.getQrCode() != null) textQrCode.setText(asset.getQrCode());
        }

        textCondition.setText(asset.getCondition() == null ? "Unknown" : asset.getCondition());
        textNotes.setText(asset.getNotes() == null ? "-" : asset.getNotes());

        try {
            if (textCondition.getBackground() instanceof GradientDrawable) {
                GradientDrawable bg = (GradientDrawable) textCondition.getBackground();
                String c = asset.getCondition() == null ? "" : asset.getCondition().toLowerCase();
                if (c.contains("good")) {
                    bg.setColor(getResources().getColor(android.R.color.holo_green_dark));
                } else if (c.contains("fair")) {
                    bg.setColor(getResources().getColor(android.R.color.holo_orange_light));
                } else if (c.contains("poor") || c.contains("damaged")) {
                    bg.setColor(getResources().getColor(android.R.color.holo_red_dark));
                } else {
                    bg.setColor(getResources().getColor(android.R.color.darker_gray));
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        if (googleMap != null) {
            double lat = asset.getLat();
            double lng = asset.getLng();
            if (!Double.isNaN(lat) && !Double.isNaN(lng) && (lat != 0.0 || lng != 0.0)) {
                LatLng latLng = new LatLng(lat, lng);
                googleMap.clear();
                googleMap.addMarker(new MarkerOptions().position(latLng).title(
                        TextUtils.isEmpty(asset.getLocation()) ? "Asset location" : asset.getLocation()));
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f));
            }
        }
    }
    @Override
    public void onMapReady(GoogleMap googleMap) {
        this.googleMap = googleMap;

        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setScrollGesturesEnabled(false);
        googleMap.getUiSettings().setZoomGesturesEnabled(false);
        googleMap.getUiSettings().setTiltGesturesEnabled(false);
        googleMap.getUiSettings().setRotateGesturesEnabled(false);

        googleMap.setMapType(GoogleMap.MAP_TYPE_HYBRID);

        if (asset != null) {
            double lat = asset.getLat();
            double lng = asset.getLng();
            if (!Double.isNaN(lat) && !Double.isNaN(lng) && (lat != 0.0 || lng != 0.0)) {
                LatLng latLng = new LatLng(lat, lng);

                googleMap.clear();
                googleMap.addMarker(new MarkerOptions()
                        .position(latLng)
                        .title(TextUtils.isEmpty(asset.getLocation()) ? "Asset location" : asset.getLocation()));

                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 17f));

                googleMap.setOnMapClickListener(clickedLatLng -> {
                    String uri = "geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" +
                            (TextUtils.isEmpty(asset.getLocation()) ? "Asset" : asset.getLocation()) + ")";
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                    intent.setPackage("com.google.android.apps.maps"); // force open in Google Maps if available
                    if (intent.resolveActivity(getPackageManager()) != null) {
                        startActivity(intent);
                    } else {
                        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                        startActivity(browserIntent);
                    }
                });
            }
        }
    }


    @Override protected void onStart() { super.onStart(); mapView.onStart(); }
    @Override protected void onResume() { super.onResume(); mapView.onResume(); }
    @Override protected void onPause() { mapView.onPause(); super.onPause(); }
    @Override protected void onStop() { mapView.onStop(); super.onStop(); }
    @Override protected void onDestroy() { mapView.onDestroy(); super.onDestroy(); }
    @Override public void onLowMemory() { super.onLowMemory(); mapView.onLowMemory(); }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        Bundle mapViewBundle = outState.getBundle(MAPVIEW_BUNDLE_KEY);
        if (mapViewBundle == null) {
            mapViewBundle = new Bundle();
            outState.putBundle(MAPVIEW_BUNDLE_KEY, mapViewBundle);
        }
        mapView.onSaveInstanceState(mapViewBundle);
    }
}
