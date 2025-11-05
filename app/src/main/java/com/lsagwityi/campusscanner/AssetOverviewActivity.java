package com.lsagwityi.campusscanner;

import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.Executors;

public class AssetOverviewActivity extends AppCompatActivity {
    private DatabaseHelper dbHelper;
    private RecyclerView recyclerView;
    private AssetAdapterOverview adapter;

    private TextView tvTotalAssets, tvVerifiedAssets, tvPendingAssets, tvRejectedAssets;
    private EditText etSearch;
    private ImageView btnSearch;

    private ArrayList<AssetModel> assetList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.asset_overview);

        dbHelper = new DatabaseHelper(this);

        recyclerView = findViewById(R.id.recyclerViewOverview);
        tvTotalAssets = findViewById(R.id.tvTotalAssets);
        tvVerifiedAssets = findViewById(R.id.tvVerifiedAssets);
        tvPendingAssets = findViewById(R.id.tvPendingAssets);
        tvRejectedAssets = findViewById(R.id.tvRejectedAssets);
        etSearch = findViewById(R.id.etSearch);
        btnSearch = findViewById(R.id.btnSearch);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AssetAdapterOverview(this, assetList);
        recyclerView.setAdapter(adapter);

        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterAssets(s.toString(), "All");
            }

            @Override
            public void afterTextChanged(android.text.Editable s) { }
        });

        btnSearch.setOnClickListener(v -> {
            String q = etSearch.getText().toString().trim();
            filterAssets(q, "All");
        });

    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAssets();
    }

    private void loadAssets() {
        Executors.newSingleThreadExecutor().execute(() -> {
            ArrayList<AssetModel> assets = dbHelper.getAllAssets();
            if (assets == null) assets = new ArrayList<>();

            for (AssetModel a : assets) {
                Log.d("AssetOverview", "Loaded asset: QR=" + a.getQrCode() +
                        " | Name=" + a.getName() +
                        " | Status=" + a.getStatus());
            }

            final ArrayList<AssetModel> finalAssets = assets;
            runOnUiThread(() -> {
                assetList.clear();
                assetList.addAll(finalAssets);
                adapter.updateList(finalAssets);

                int total = finalAssets.size();
                int approved = dbHelper.getVerifiedCount();
                int pending = dbHelper.getPendingCount();
                int rejected = dbHelper.getRejectedCount();

                tvTotalAssets.setText("Total: " + total);
                tvVerifiedAssets.setText("Approved: " + approved);
                tvPendingAssets.setText("Pending: " + pending);
                tvRejectedAssets.setText("Rejected: " + rejected);
            });
        });
    }

    private void filterAssets(String query, String filterBy) {
        if (assetList == null) return;

        String q = (query == null) ? "" : query.trim().toLowerCase(Locale.getDefault());
        if (q.isEmpty()) {
            adapter.updateList(new ArrayList<>(assetList));
            return;
        }

        ArrayList<AssetModel> filtered = new ArrayList<>();

        for (AssetModel asset : assetList) {
            if (asset == null) continue;

            String tag = asset.getTag() == null ? "" : asset.getTag().toLowerCase(Locale.getDefault());
            String qr = asset.getQrCode() == null ? "" : asset.getQrCode().toLowerCase(Locale.getDefault());
            String name = asset.getName() == null ? "" : asset.getName().toLowerCase(Locale.getDefault());
            String notes = asset.getNotes() == null ? "" : asset.getNotes().toLowerCase(Locale.getDefault());
            String location = asset.getLocation() == null ? "" : asset.getLocation().toLowerCase(Locale.getDefault());
            String verifiedBy = asset.getVerifiedBy() == null ? "" : asset.getVerifiedBy().toLowerCase(Locale.getDefault());
            String status = asset.getStatus() == null ? "" : asset.getStatus().toLowerCase(Locale.getDefault());

            boolean matches =
                    tag.contains(q) || qr.contains(q) || name.contains(q) ||
                            notes.contains(q) || location.contains(q) ||
                            verifiedBy.contains(q) || status.contains(q);

            if (matches) filtered.add(asset);
        }

        adapter.updateList(filtered);
    }

}