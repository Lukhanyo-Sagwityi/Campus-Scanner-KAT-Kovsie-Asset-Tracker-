package com.lsagwityi.campusscanner;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.concurrent.Executors;

public class UserRoleManagementActivity extends AppCompatActivity {

    DatabaseHelper db;
    ListView lvStaff;
    EditText etStaffEmail, etStaffPassword;
    Spinner spRole, spAssets, spVerifiers;
    Button btnCreateStaff, btnSetRole, btnAssign;
    Button btnApprove, btnReject, btnPending;

    ArrayAdapter<String> staffAdapter, assetsAdapter, verifiersAdapter;
    ArrayList<DatabaseHelper.User> staff;
    ArrayList<AssetModel> pending;
    ArrayList<String> verifierEmails = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.user_role_management);
        db = new DatabaseHelper(this);

        lvStaff = findViewById(R.id.lvStaff);
        etStaffEmail = findViewById(R.id.etStaffEmail);
        etStaffPassword = findViewById(R.id.etStaffPassword);
        spRole = findViewById(R.id.spRole);
        spAssets = findViewById(R.id.spAssets);
        spVerifiers = findViewById(R.id.spVerifiers);
        btnCreateStaff = findViewById(R.id.btnCreateStaff);
        btnSetRole = findViewById(R.id.btnSetRole);
        btnAssign = findViewById(R.id.btnAssign);

        btnApprove = findViewById(R.id.btnApprove);
        btnReject = findViewById(R.id.btnReject);
        btnPending = findViewById(R.id.btnPending);

        spRole.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"viewer", "verifier", "admin"}));

        refreshLists();

        btnCreateStaff.setOnClickListener(v -> {
            String email = etStaffEmail.getText().toString().trim();
            String pwd = etStaffPassword.getText().toString().trim();
            String role = ((String) spRole.getSelectedItem()).toLowerCase();

            if (!email.endsWith("@ufs4life.ac.za")) {
                Toast.makeText(this,
                        "Staff/Admin email must end with @ufs4life.ac.za",
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (TextUtils.isEmpty(pwd)) {
                Toast.makeText(this, "Password required", Toast.LENGTH_SHORT).show();
                return;
            }
            boolean ok = db.registerUser(email, pwd, role);
            Toast.makeText(this, ok ? "Staff created" : "User exists",
                    Toast.LENGTH_SHORT).show();
            if (ok) {
                etStaffEmail.setText("");
                etStaffPassword.setText("");
                refreshLists();
            }
        });

        btnSetRole.setOnClickListener(v -> {
            int pos = lvStaff.getCheckedItemPosition();
            if (pos == ListView.INVALID_POSITION || pos < 0 || pos >= staff.size()) {
                Toast.makeText(this, "Select a staff member", Toast.LENGTH_SHORT).show();
                return;
            }
            DatabaseHelper.User selected = staff.get(pos);
            String newRole = ((String) spRole.getSelectedItem()).toLowerCase();
            boolean ok = db.updateUserRole(selected.username, newRole);
            Toast.makeText(this, ok ? "Role updated" : "Failed", Toast.LENGTH_SHORT).show();
            refreshLists();
        });

        btnAssign.setOnClickListener(v -> {
            if (pending == null || pending.isEmpty() || verifierEmails.isEmpty()) {
                Toast.makeText(this,
                        "No pending assets or verifiers available",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            int a = spAssets.getSelectedItemPosition();
            int s = spVerifiers.getSelectedItemPosition();
            if (a < 0 || a >= pending.size() || s < 0 || s >= verifierEmails.size()) return;

            AssetModel asset = pending.get(a);
            String verifierEmail = verifierEmails.get(s);
            boolean ok = db.assignVerifier(asset.getId(), verifierEmail);
            Toast.makeText(this, ok ? "Verifier assigned" : "Failed",
                    Toast.LENGTH_SHORT).show();
            refreshLists();
        });

        btnApprove.setOnClickListener(v -> {
            int pos = spAssets.getSelectedItemPosition();
            if (pending == null || pos < 0 || pos >= pending.size()) {
                Toast.makeText(UserRoleManagementActivity.this, "Select a pending asset first", Toast.LENGTH_SHORT).show();
                return;
            }
            AssetModel selected = pending.get(pos);
            String currentUser = getSharedPreferences("session", MODE_PRIVATE).getString("username", "system");
            Executors.newSingleThreadExecutor().execute(() -> {
                boolean ok = db.updateAssetStatus(selected.getId(), "Approved", currentUser);
                runOnUiThread(() -> {
                    if (ok) {
                        Toast.makeText(UserRoleManagementActivity.this, "Asset approved", Toast.LENGTH_SHORT).show();
                        try { sendBroadcast(new Intent(DatabaseHelper.ACTION_ASSET_CHANGED)); } catch (Exception ignored) {}
                        refreshLists();
                    } else {
                        Toast.makeText(UserRoleManagementActivity.this, "Approve failed", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        btnReject.setOnClickListener(v -> {
            int pos = spAssets.getSelectedItemPosition();
            if (pending == null || pos < 0 || pos >= pending.size()) {
                Toast.makeText(UserRoleManagementActivity.this, "Select a pending asset first", Toast.LENGTH_SHORT).show();
                return;
            }
            AssetModel selected = pending.get(pos);
            String currentUser = getSharedPreferences("session", MODE_PRIVATE).getString("username", "system");
            Executors.newSingleThreadExecutor().execute(() -> {
                boolean ok = db.updateAssetStatus(selected.getId(), "Rejected", currentUser);
                runOnUiThread(() -> {
                    if (ok) {
                        Toast.makeText(UserRoleManagementActivity.this, "Asset rejected", Toast.LENGTH_SHORT).show();
                        try { sendBroadcast(new Intent(DatabaseHelper.ACTION_ASSET_CHANGED)); } catch (Exception ignored) {}
                        refreshLists();
                    } else {
                        Toast.makeText(UserRoleManagementActivity.this, "Reject failed", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        btnPending.setOnClickListener(v -> {
            int pos = spAssets.getSelectedItemPosition();
            if (pending == null || pos < 0 || pos >= pending.size()) {
                Toast.makeText(UserRoleManagementActivity.this, "Select a pending asset first", Toast.LENGTH_SHORT).show();
                return;
            }
            AssetModel selected = pending.get(pos);
            String currentUser = getSharedPreferences("session", MODE_PRIVATE).getString("username", "system");
            Executors.newSingleThreadExecutor().execute(() -> {
                boolean ok = db.updateAssetStatus(selected.getId(), "Pending", currentUser);
                runOnUiThread(() -> {
                    if (ok) {
                        Toast.makeText(UserRoleManagementActivity.this, "Asset set to pending", Toast.LENGTH_SHORT).show();
                        try { sendBroadcast(new Intent(DatabaseHelper.ACTION_ASSET_CHANGED)); } catch (Exception ignored) {}
                        refreshLists();
                    } else {
                        Toast.makeText(UserRoleManagementActivity.this, "Operation failed", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
    }

    private void updateAssetStatus(String newStatus) {
        try {
            if (pending == null || pending.isEmpty()) {
                Toast.makeText(this, "No pending assets available", Toast.LENGTH_SHORT).show();
                return;
            }
            int pos = spAssets.getSelectedItemPosition();
            if (pos < 0 || pos >= pending.size()) {
                Toast.makeText(this, "Please select an asset", Toast.LENGTH_SHORT).show();
                return;
            }

            AssetModel asset = pending.get(pos);
            if (asset == null) {
                Toast.makeText(this, "Invalid asset selected", Toast.LENGTH_SHORT).show();
                return;
            }

            String admin = getSharedPreferences("session", MODE_PRIVATE)
                    .getString("username", "admin");

            boolean ok = db.updateAssetStatus(asset.getId(), newStatus, admin);
            Toast.makeText(this,
                    ok ? "Asset " + newStatus : "Update failed",
                    Toast.LENGTH_SHORT).show();

            if (ok) {
                Intent i = new Intent("com.lsagwityi.campusscanner.ASSET_CHANGED");
                i.putExtra("assetId", asset.getId());
                i.putExtra("newStatus", newStatus);
                sendBroadcast(i);
            }

            refreshLists();
        } catch (Exception ex) {
            ex.printStackTrace();
            Toast.makeText(this, "Failed to update asset: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }


    private void refreshLists() {
        staff = db.getStaff();
        if (staff == null) staff = new ArrayList<>();
        ArrayList<String> staffEmails = new ArrayList<>();
        verifierEmails.clear();

        for (DatabaseHelper.User u : staff) {
            String prettyRole = u.role == null ? "user" : u.role;
            staffEmails.add(u.username + " (" + prettyRole + ")");
            if ("verifier".equalsIgnoreCase(u.role)) {
                verifierEmails.add(u.username);
            }
        }

        staffAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_single_choice,
                staffEmails);
        lvStaff.setAdapter(staffAdapter);
        lvStaff.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

        pending = db.getPendingAssets();
        ArrayList<String> assetOptions = new ArrayList<>();
        if (pending != null) {
            for (AssetModel a : pending) {
                String label = (a.getQrCode() == null ? "-" : a.getQrCode()) +
                        " - " + (a.getName() == null ? "-" : a.getName());
                assetOptions.add(label);
            }
        }
        assetsAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                assetOptions);
        spAssets.setAdapter(assetsAdapter);

        verifiersAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                verifierEmails);
        spVerifiers.setAdapter(verifiersAdapter);
    }
}
