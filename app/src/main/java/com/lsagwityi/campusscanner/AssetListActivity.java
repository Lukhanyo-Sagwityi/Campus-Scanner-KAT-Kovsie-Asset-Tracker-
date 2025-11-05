package com.lsagwityi.campusscanner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.concurrent.Executors;

public class AssetListActivity extends AppCompatActivity {

    private RecyclerView rvAssets;
    private AssetAdapter adapter;
    private DatabaseHelper db;
    private ArrayList<AssetModel> assetList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.asset_list);

        rvAssets = findViewById(R.id.recyclerViewAssets);
        db = new DatabaseHelper(this);

        rvAssets.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AssetAdapter(this, assetList, new AssetAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(AssetModel asset) {
                Intent intent = new Intent(AssetListActivity.this, AssetDetailsActivity.class);
                intent.putExtra("assetId", asset.getId());
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(AssetModel asset) {
                Executors.newSingleThreadExecutor().execute(() -> {
                    boolean ok = db.deleteAsset(asset.getId());
                    runOnUiThread(() -> {
                        if (ok) {
                            Toast.makeText(AssetListActivity.this, "Asset deleted", Toast.LENGTH_SHORT).show();
                            loadAssets();
                        } else {
                            Toast.makeText(AssetListActivity.this, "Delete failed", Toast.LENGTH_SHORT).show();
                        }
                    });
                });
            }
        });
        rvAssets.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAssets();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        loadAssets();
    }

    private void loadAssets() {
        Executors.newSingleThreadExecutor().execute(() -> {
            ArrayList<AssetModel> assets = db.getAllAssets();
            if (assets == null) assets = new ArrayList<>();
            final ArrayList<AssetModel> finalAssets = assets;
            runOnUiThread(() -> adapter.updateList(finalAssets));
        });
    }
}
