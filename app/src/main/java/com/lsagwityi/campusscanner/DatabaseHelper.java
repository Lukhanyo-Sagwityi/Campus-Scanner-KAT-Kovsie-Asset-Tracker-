package com.lsagwityi.campusscanner;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "campus_scanner.db";
    private static final int DB_VERSION = 10;
    public static final String ACTION_ASSET_CHANGED = "com.lsagwityi.campusscanner.ASSET_CHANGED";

    private static final String TABLE_USERS = "users";
    private static final String COL_U_USERNAME = "username";
    private static final String COL_U_PASSWORD = "password";
    private static final String COL_U_ROLE = "role";

    private static final String TABLE_ASSETS = "assets";
    private static final String COL_ID = "id";
    private static final String COL_TAG = "tag";
    private static final String COL_NAME = "name";
    private static final String COL_QR = "qrCode";
    private static final String COL_PHOTO = "photoUri";
    private static final String COL_CONDITION = "condition";
    private static final String COL_LOCATION = "location";
    private static final String COL_LAT = "lat";
    private static final String COL_LNG = "lng";
    private static final String COL_NOTES = "notes";
    private static final String COL_STATUS = "status";
    private static final String COL_DEPT = "department";
    private static final String COL_VERIFIED_BY = "verifiedBy";
    private static final String COL_VERIFIED_AT = "verifiedAt";
    private static final String COL_SUBMISSION_DATE = "submissionDate";

    private static final String TABLE_HISTORY = "asset_history";
    private static final String COL_H_ID = "id";
    private static final String COL_H_ASSET_ID = "assetId";
    private static final String COL_H_QR = "qrCode";
    private static final String COL_H_STATUS = "status";
    private static final String COL_H_LOCATION = "location";
    private static final String COL_H_DATE = "dateMillis";
    private static final String COL_H_NOTES = "notes";
    private static final String COL_H_PHOTO = "photoUri";

    public DatabaseHelper(Context ctx) {
        super(ctx, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_USERS + " (" +
                COL_U_USERNAME + " TEXT PRIMARY KEY, " +
                COL_U_PASSWORD + " TEXT, " +
                COL_U_ROLE + " TEXT DEFAULT 'user')");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_ASSETS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TAG + " TEXT, " +
                COL_NAME + " TEXT, " +
                COL_QR + " TEXT UNIQUE, " +
                COL_PHOTO + " TEXT, " +
                COL_CONDITION + " TEXT, " +
                COL_LOCATION + " TEXT, " +
                COL_LAT + " REAL, " +
                COL_LNG + " REAL, " +
                COL_NOTES + " TEXT, " +
                COL_STATUS + " TEXT, " +
                COL_DEPT + " TEXT, " +
                COL_VERIFIED_BY + " TEXT, " +
                COL_VERIFIED_AT + " INTEGER, " +
                COL_SUBMISSION_DATE + " TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_HISTORY + " (" +
                COL_H_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_H_ASSET_ID + " INTEGER, " +
                COL_H_QR + " TEXT, " +
                COL_H_STATUS + " TEXT, " +
                COL_H_LOCATION + " TEXT, " +
                COL_H_DATE + " INTEGER, "  +
                COL_H_NOTES + " TEXT, " +
                COL_H_PHOTO + " TEXT)");

    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 9) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " +
                        COL_U_ROLE + " TEXT DEFAULT 'user'");
            } catch (Exception ignored) {
            }
        }
    }


    public static class User {
        public final String username;
        public final String role;
        public User(String username, String role) {
            this.username = username;
            this.role = role == null ? "user" : role;
        }
    }

    public boolean registerUser(String username, String password) {
        return registerUser(username, password, "user");
    }

    public boolean registerUser(String username, String password, String role) {
        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) return false;
        SQLiteDatabase db = getWritableDatabase();

        Cursor c = db.rawQuery("SELECT 1 FROM " + TABLE_USERS +
                        " WHERE " + COL_U_USERNAME + "=?",
                new String[]{username});
        boolean exists = c.moveToFirst();
        c.close();
        if (exists) return false;

        ContentValues cv = new ContentValues();
        cv.put(COL_U_USERNAME, username);
        cv.put(COL_U_PASSWORD, password);
        cv.put(COL_U_ROLE, role == null ? "user" : role.toLowerCase());
        long res = db.insert(TABLE_USERS, null, cv);
        return res != -1;
    }

    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT 1 FROM " + TABLE_USERS +
                        " WHERE " + COL_U_USERNAME + "=? AND " + COL_U_PASSWORD + "=?",
                new String[]{username, password});
        boolean valid = c.moveToFirst();
        c.close();
        return valid;
    }

    public boolean checkUserExists(String username) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT 1 FROM " + TABLE_USERS +
                " WHERE " + COL_U_USERNAME + "=?", new String[]{username});
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public String getUserRole(String username) {
        SQLiteDatabase db = getReadableDatabase();
        String role = "user";
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT " + COL_U_ROLE +
                            " FROM " + TABLE_USERS + " WHERE " + COL_U_USERNAME + "=?",
                    new String[]{username});
            if (c.moveToFirst()) {
                int idx = c.getColumnIndex(COL_U_ROLE);
                if (idx != -1) {
                    role = c.getString(idx);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (c != null) c.close();
        }
        return role == null ? "user" : role;
    }

    public boolean updateUserRole(String username, String newRole) {
        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(newRole)) return false;
        ContentValues cv = new ContentValues();
        cv.put(COL_U_ROLE, newRole.toLowerCase());
        int updated = getWritableDatabase().update(TABLE_USERS, cv,
                COL_U_USERNAME + "=?", new String[]{username});
        return updated > 0;
    }

    public ArrayList<User> getStaff() {
        ArrayList<User> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT " + COL_U_USERNAME + "," + COL_U_ROLE +
                        " FROM " + TABLE_USERS +
                        " ORDER BY " + COL_U_USERNAME + " COLLATE NOCASE",
                null);
        while (c.moveToNext()) {
            String u = c.getString(0);
            String r = c.getString(1);
            out.add(new User(u, r == null ? "user" : r));
        }
        c.close();
        return out;
    }


    public boolean insertAsset(String name, String qrCode, String photoUri, String condition,
                               String location, double lat, double lng, String notes, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NAME, TextUtils.isEmpty(name) ? "Unknown" : name);
        cv.put(COL_QR, qrCode);
        cv.put(COL_PHOTO, photoUri);
        cv.put(COL_CONDITION, condition);
        cv.put(COL_LOCATION, location);
        cv.put(COL_LAT, lat);
        cv.put(COL_LNG, lng);
        cv.put(COL_NOTES, notes);
        cv.put(COL_STATUS, status);
        cv.put(COL_DEPT, (String) null);
        String isoNow = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                java.util.Locale.getDefault()).format(new java.util.Date());
        cv.put(COL_SUBMISSION_DATE, isoNow);
        long id = db.insert(TABLE_ASSETS, null, cv);
        if (id != -1) insertHistorySnapshotById((int) id, "Created");
        return id != -1;
    }

    public AssetModel getAssetByQr(String qrCode) {
        if (qrCode == null) return null;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_ASSETS + " WHERE " + COL_QR + "=? LIMIT 1",
                new String[]{qrCode});
        try {
            if (c.moveToFirst()) {
                return mapAsset(c);
            }
            return null;
        } finally {
            c.close();
        }
    }

    public long insertAssetReturnId(String name, String qrCode, String photoUri, String condition,
                                    String location, double lat, double lng, String notes, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NAME, TextUtils.isEmpty(name) ? "Unknown" : name);
        cv.put(COL_QR, qrCode);
        cv.put(COL_PHOTO, photoUri);
        cv.put(COL_CONDITION, condition);
        cv.put(COL_LOCATION, location);
        cv.put(COL_LAT, lat);
        cv.put(COL_LNG, lng);
        cv.put(COL_NOTES, notes);
        cv.put(COL_STATUS, status);
        cv.put(COL_DEPT, (String) null);
        String isoNow = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                java.util.Locale.getDefault()).format(new java.util.Date());
        cv.put(COL_SUBMISSION_DATE, isoNow);

        long id = -1;
        try {
            id = db.insertOrThrow(TABLE_ASSETS, null, cv);
            if (id != -1) insertHistorySnapshotById((int) id, "Created");
            return id;
        } catch (android.database.sqlite.SQLiteConstraintException ex) {
            AssetModel existing = getAssetByQr(qrCode);
            if (existing != null) {
                cv.remove(COL_QR); // keep existing QR
                int rows = db.update(TABLE_ASSETS, cv, COL_QR + "=?", new String[]{qrCode});
                if (rows > 0) {
                    insertHistorySnapshotById(existing.getId(), "Updated (scan duplicate)");
                    return existing.getId();
                }
            }
            return -1;
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    public boolean updateAssetByQr(String qrCode, ContentValues changes) {
        if (qrCode == null) return false;
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.update(TABLE_ASSETS, changes, COL_QR + "=?", new String[]{qrCode});
        return rows > 0;
    }

    public boolean deleteAsset(int id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_ASSETS, COL_ID + "=?",
                new String[]{String.valueOf(id)}) > 0;
    }

    public boolean updateAssetStatus(int id, String status, String updatedBy) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_STATUS, status);
        cv.put(COL_VERIFIED_BY, updatedBy);
        cv.put(COL_VERIFIED_AT, System.currentTimeMillis());
        int rows = db.update(TABLE_ASSETS, cv,
                COL_ID + "=?", new String[]{String.valueOf(id)});
        if (rows > 0) insertHistorySnapshotById(id, status + " by " + updatedBy);
        return rows > 0;
    }

    public AssetModel getAssetById(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_ASSETS +
                " WHERE " + COL_ID + "=?", new String[]{String.valueOf(id)});
        if (c.moveToFirst()) {
            AssetModel m = mapAsset(c);
            c.close();
            return m;
        }
        c.close();
        return null;
    }

    public ArrayList<AssetModel> getAllAssets() {
        ArrayList<AssetModel> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM " + TABLE_ASSETS + " ORDER BY " + COL_ID + " DESC", null);
            while (c.moveToNext()) {
                AssetModel m = mapAsset(c);
                if (m != null) {
                    // ensure important fields are not null
                    if (m.getStatus() == null) m.setStatus("Pending");
                    if (m.getCondition() == null) m.setCondition("Unknown");
                    if (m.getName() == null) m.setName("Unnamed");
                    list.add(m);
                }
            }
        } finally {
            if (c != null) c.close();
        }
        return list;
    }

    private void insertHistorySnapshotById(int assetId, String note) {
        AssetModel asset = getAssetById(assetId);
        if (asset == null) return;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_H_ASSET_ID, assetId);
        cv.put(COL_H_QR, asset.getQrCode());
        cv.put(COL_H_STATUS, asset.getStatus());
        cv.put(COL_H_LOCATION, asset.getLocation());
        cv.put(COL_H_DATE, System.currentTimeMillis());
        cv.put(COL_H_NOTES, note);
        db.insert(TABLE_HISTORY, null, cv);
    }

    public ArrayList<AssetHistoryModel> getAssetHistoryByQr(String qrCode) {
        ArrayList<AssetHistoryModel> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_HISTORY +
                        " WHERE " + COL_H_QR + "=? ORDER BY " + COL_H_DATE + " DESC",
                new String[]{qrCode});
        while (c.moveToNext()) {
            AssetHistoryModel h = new AssetHistoryModel();
            h.setId(c.getInt(c.getColumnIndexOrThrow(COL_H_ID)));
            h.setAssetId(c.getInt(c.getColumnIndexOrThrow(COL_H_ASSET_ID)));
            h.setQrCode(c.getString(c.getColumnIndexOrThrow(COL_H_QR)));
            h.setStatus(c.getString(c.getColumnIndexOrThrow(COL_H_STATUS)));
            h.setLocation(c.getString(c.getColumnIndexOrThrow(COL_H_LOCATION)));
            h.setDateMillis(c.getLong(c.getColumnIndexOrThrow(COL_H_DATE)));
            h.setNotes(c.getString(c.getColumnIndexOrThrow(COL_H_NOTES)));
            list.add(h);
        }
        c.close();
        return list;
    }
    public ArrayList<AssetHistoryModel> getAllAssetHistory() {
        ArrayList<AssetHistoryModel> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_HISTORY + " ORDER BY " + COL_H_DATE + " DESC", null);
        while (c.moveToNext()) {
            AssetHistoryModel h = new AssetHistoryModel();
            h.setId(c.getInt(c.getColumnIndexOrThrow(COL_H_ID)));
            h.setAssetId(c.getInt(c.getColumnIndexOrThrow(COL_H_ASSET_ID)));
            h.setQrCode(c.getString(c.getColumnIndexOrThrow(COL_H_QR)));
            h.setStatus(c.getString(c.getColumnIndexOrThrow(COL_H_STATUS)));
            h.setLocation(c.getString(c.getColumnIndexOrThrow(COL_H_LOCATION)));
            h.setDateMillis(c.getLong(c.getColumnIndexOrThrow(COL_H_DATE)));
            h.setNotes(c.getString(c.getColumnIndexOrThrow(COL_H_NOTES)));
            list.add(h);
        }
        c.close();
        return list;
    }

    private AssetModel mapAsset(Cursor c) {
        AssetModel m = new AssetModel();
        m.setId(c.getInt(c.getColumnIndexOrThrow(COL_ID)));
        m.setTag(c.getString(c.getColumnIndexOrThrow(COL_TAG)));
        m.setName(c.getString(c.getColumnIndexOrThrow(COL_NAME)));
        m.setQrCode(c.getString(c.getColumnIndexOrThrow(COL_QR)));
        m.setPhotoUri(c.getString(c.getColumnIndexOrThrow(COL_PHOTO)));
        m.setCondition(c.getString(c.getColumnIndexOrThrow(COL_CONDITION)));
        m.setLocation(c.getString(c.getColumnIndexOrThrow(COL_LOCATION)));
        m.setLat(c.getDouble(c.getColumnIndexOrThrow(COL_LAT)));
        m.setLng(c.getDouble(c.getColumnIndexOrThrow(COL_LNG)));
        m.setNotes(c.getString(c.getColumnIndexOrThrow(COL_NOTES)));
        m.setStatus(c.getString(c.getColumnIndexOrThrow(COL_STATUS)));
        m.setDepartment(c.getString(c.getColumnIndexOrThrow(COL_DEPT)));
        m.setVerifiedBy(c.getString(c.getColumnIndexOrThrow(COL_VERIFIED_BY)));
        m.setVerifiedAt(c.getLong(c.getColumnIndexOrThrow(COL_VERIFIED_AT)));
        int idx = c.getColumnIndex(COL_SUBMISSION_DATE);
        if (idx != -1) m.setSubmissionDate(c.getString(idx));
        return m;
    }


    public ArrayList<AssetModel> getPendingAssets() {
        ArrayList<AssetModel> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABLE_ASSETS +
                        " WHERE " + COL_STATUS + " IS NULL OR LOWER(" + COL_STATUS + ")='pending'",
                null);
        while (c.moveToNext()) {
            out.add(mapAsset(c));
        }
        c.close();
        return out;
    }

    public boolean assignVerifier(int assetId, String verifierEmail) {
        ContentValues cv = new ContentValues();
        cv.put(COL_VERIFIED_BY, verifierEmail);
        int updated = getWritableDatabase().update(TABLE_ASSETS, cv,
                COL_ID + "=?", new String[]{String.valueOf(assetId)});
        return updated > 0;
    }

    public int getVerifiedCount() {
        int count = 0;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ASSETS +
                " WHERE LOWER(" + COL_STATUS + ")='approved'", null);
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    public int getPendingCount() {
        int count = 0;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ASSETS +
                " WHERE LOWER(" + COL_STATUS + ")='pending'", null);
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    public int getRejectedCount() {
        int count = 0;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ASSETS +
                " WHERE LOWER(" + COL_STATUS + ")='rejected'", null);
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    public Map<String, Integer> getAssetsPerDepartment() {
        Map<String, Integer> map = new HashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT department, COUNT(*) FROM assets GROUP BY department", null);
        while (c.moveToNext()) {
            String dept = c.getString(0);
            if (dept == null || dept.trim().isEmpty()) dept = "Unknown";
            int count = c.getInt(1);
            map.put(dept, count);
        }
        c.close();
        return map;
    }

}
