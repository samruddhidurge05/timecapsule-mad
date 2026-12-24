package com.timecapsule.app.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class TimeCapsuleDbHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "timecapsule_local.db";
    public static final int DATABASE_VERSION = 1;

    public static final String TABLE_DRAFTS = "memory_drafts";
    public static final String COL_ID = "local_id";
    public static final String COL_TITLE = "title";
    public static final String COL_MESSAGE = "message";
    public static final String COL_CATEGORY = "category";
    public static final String COL_IMAGE_URI = "local_image_uri";
    public static final String COL_LOCATION_NAME = "location_name";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";
    public static final String COL_VISIBILITY = "visibility";
    public static final String COL_UNLOCK_TYPE = "unlock_type";
    public static final String COL_UNLOCK_RADIUS = "unlock_radius";
    public static final String COL_UPLOAD_STATUS = "upload_status";
    public static final String COL_ERROR_MESSAGE = "error_message";
    public static final String COL_UPDATED_AT = "updated_at";

    public TimeCapsuleDbHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createDraftsTable = "CREATE TABLE " + TABLE_DRAFTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_MESSAGE + " TEXT NOT NULL, "
                + COL_CATEGORY + " TEXT NOT NULL, "
                + COL_IMAGE_URI + " TEXT, "
                + COL_LOCATION_NAME + " TEXT, "
                + COL_LATITUDE + " REAL, "
                + COL_LONGITUDE + " REAL, "
                + COL_VISIBILITY + " TEXT NOT NULL, "
                + COL_UNLOCK_TYPE + " TEXT NOT NULL, "
                + COL_UNLOCK_RADIUS + " INTEGER NOT NULL, "
                + COL_UPLOAD_STATUS + " TEXT NOT NULL, "
                + COL_ERROR_MESSAGE + " TEXT, "
                + COL_UPDATED_AT + " INTEGER NOT NULL"
                + ")";
        db.execSQL(createDraftsTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DRAFTS);
        onCreate(db);
    }
}
