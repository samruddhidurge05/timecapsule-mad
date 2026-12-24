package com.timecapsule.app.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.timecapsule.app.domain.model.MemoryDraft;
import java.util.ArrayList;
import java.util.List;

public class DraftDao {
    private final TimeCapsuleDbHelper dbHelper;

    public DraftDao(TimeCapsuleDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long insertOrUpdate(MemoryDraft draft) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(TimeCapsuleDbHelper.COL_TITLE, draft.getTitle() != null ? draft.getTitle() : "");
        cv.put(TimeCapsuleDbHelper.COL_MESSAGE, draft.getMessage() != null ? draft.getMessage() : "");
        cv.put(TimeCapsuleDbHelper.COL_CATEGORY, draft.getCategory() != null ? draft.getCategory() : "Other");
        cv.put(TimeCapsuleDbHelper.COL_IMAGE_URI, draft.getLocalImageUri());
        cv.put(TimeCapsuleDbHelper.COL_LOCATION_NAME, draft.getLocationName());
        cv.put(TimeCapsuleDbHelper.COL_LATITUDE, draft.getLatitude());
        cv.put(TimeCapsuleDbHelper.COL_LONGITUDE, draft.getLongitude());
        cv.put(TimeCapsuleDbHelper.COL_VISIBILITY, draft.getVisibility());
        cv.put(TimeCapsuleDbHelper.COL_UNLOCK_TYPE, draft.getUnlockType());
        cv.put(TimeCapsuleDbHelper.COL_UNLOCK_RADIUS, draft.getUnlockRadius());
        cv.put(TimeCapsuleDbHelper.COL_UPLOAD_STATUS, draft.getUploadStatus());
        cv.put(TimeCapsuleDbHelper.COL_ERROR_MESSAGE, draft.getErrorMessage());
        cv.put(TimeCapsuleDbHelper.COL_UPDATED_AT, System.currentTimeMillis());

        if (draft.getLocalId() > 0) {
            db.update(TimeCapsuleDbHelper.TABLE_DRAFTS, cv,
                    TimeCapsuleDbHelper.COL_ID + "=?",
                    new String[]{String.valueOf(draft.getLocalId())});
            return draft.getLocalId();
        } else {
            long id = db.insert(TimeCapsuleDbHelper.TABLE_DRAFTS, null, cv);
            draft.setLocalId(id);
            return id;
        }
    }

    public void updateStatus(long localId, String status, String errorMessage) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(TimeCapsuleDbHelper.COL_UPLOAD_STATUS, status);
        cv.put(TimeCapsuleDbHelper.COL_ERROR_MESSAGE, errorMessage);
        cv.put(TimeCapsuleDbHelper.COL_UPDATED_AT, System.currentTimeMillis());
        db.update(TimeCapsuleDbHelper.TABLE_DRAFTS, cv,
                TimeCapsuleDbHelper.COL_ID + "=?",
                new String[]{String.valueOf(localId)});
    }

    public void delete(long localId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(TimeCapsuleDbHelper.TABLE_DRAFTS,
                TimeCapsuleDbHelper.COL_ID + "=?",
                new String[]{String.valueOf(localId)});
    }

    public List<MemoryDraft> getAllDrafts() {
        List<MemoryDraft> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                TimeCapsuleDbHelper.TABLE_DRAFTS,
                null,
                TimeCapsuleDbHelper.COL_UPLOAD_STATUS + " != ?",
                new String[]{MemoryDraft.STATUS_COMPLETED},
                null,
                null,
                TimeCapsuleDbHelper.COL_UPDATED_AT + " DESC"
        )) {
            while (cursor.moveToNext()) {
                MemoryDraft d = new MemoryDraft();
                d.setLocalId(cursor.getLong(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_ID)));
                d.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_TITLE)));
                d.setMessage(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_MESSAGE)));
                d.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_CATEGORY)));
                d.setLocalImageUri(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_IMAGE_URI)));
                d.setLocationName(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_LOCATION_NAME)));
                d.setLatitude(cursor.getDouble(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_LATITUDE)));
                d.setLongitude(cursor.getDouble(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_LONGITUDE)));
                d.setVisibility(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_VISIBILITY)));
                d.setUnlockType(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_UNLOCK_TYPE)));
                d.setUnlockRadius(cursor.getInt(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_UNLOCK_RADIUS)));
                d.setUploadStatus(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_UPLOAD_STATUS)));
                d.setErrorMessage(cursor.getString(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_ERROR_MESSAGE)));
                d.setUpdatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(TimeCapsuleDbHelper.COL_UPDATED_AT)));
                list.add(d);
            }
        }
        return list;
    }
}
