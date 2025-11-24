package com.example.as_airecalidad.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import com.example.as_airecalidad.model.HistoryItem;
import com.example.as_airecalidad.model.FavoriteItem;
import com.example.as_airecalidad.model.AlertItem;

import java.util.ArrayList;

public class DBAireCalidad extends SQLiteOpenHelper {

    private static final String DB_NAME = "AireCalidad.db";
    private static final int DB_VERSION = 2;

    public DBAireCalidad(@Nullable Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE history(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "city TEXT NOT NULL," +
                "country TEXT," +
                "pm25 REAL," +
                "pm10 REAL," +
                "us_aqi INTEGER," +
                "level TEXT," +
                "timestamp INTEGER," +
                "location TEXT)");

        db.execSQL("CREATE TABLE favorites(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "city TEXT NOT NULL," +
                "country TEXT," +
                "added_date INTEGER)");

        db.execSQL("CREATE TABLE alerts(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "city TEXT NOT NULL," +
                "country TEXT," +
                "threshold TEXT," +
                "active INTEGER DEFAULT 1," +
                "created_date INTEGER," +
                "last_notified_level TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE alerts ADD COLUMN last_notified_level TEXT");
            } catch (Exception e) {
            }
        }
    }

    public long insertarHistorial(HistoryItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("city", item.getCity());
        values.put("country", item.getCountry());
        values.put("pm25", item.getPm25());
        values.put("pm10", item.getPm10());
        values.put("level", item.getLevel());
        values.put("timestamp", item.getTimestamp());
        values.put("location", item.getLocation());
        long resultado = db.insert("history", null, values);
        db.close();
        return resultado;
    }

    public ArrayList<HistoryItem> obtenerHistorial() {
        ArrayList<HistoryItem> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, pm25, pm10, level, timestamp, location FROM history ORDER BY timestamp DESC", null);
            if (cursor.moveToFirst()) {
                do {
                    HistoryItem item = new HistoryItem();
                    item.setId(cursor.getLong(0));
                    item.setCity(cursor.getString(1));
                    item.setCountry(cursor.getString(2));
                    item.setPm25(cursor.getDouble(3));
                    item.setPm10(cursor.getDouble(4));
                    item.setLevel(cursor.getString(5));
                    item.setTimestamp(cursor.getLong(6));
                    item.setLocation(cursor.getString(7));
                    lista.add(item);
                } while (cursor.moveToNext());
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return lista;
    }

    public ArrayList<HistoryItem> obtenerHistorialPorCiudad(String city) {
        ArrayList<HistoryItem> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, pm25, pm10, level, timestamp, location FROM history WHERE city = ? ORDER BY timestamp DESC", new String[]{city});
            if (cursor.moveToFirst()) {
                do {
                    HistoryItem item = new HistoryItem();
                    item.setId(cursor.getLong(0));
                    item.setCity(cursor.getString(1));
                    item.setCountry(cursor.getString(2));
                    item.setPm25(cursor.getDouble(3));
                    item.setPm10(cursor.getDouble(4));
                    item.setLevel(cursor.getString(5));
                    item.setTimestamp(cursor.getLong(6));
                    item.setLocation(cursor.getString(7));
                    lista.add(item);
                } while (cursor.moveToNext());
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return lista;
    }

    public boolean eliminarHistorial(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int filas = db.delete("history", "id = ?", new String[]{String.valueOf(id)});
        db.close();
        return filas > 0;
    }

    public long insertarFavorito(FavoriteItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("city", item.getCity());
        values.put("country", item.getCountry());
        values.put("added_date", item.getAddedDate());
        long resultado = db.insert("favorites", null, values);
        db.close();
        return resultado;
    }

    public ArrayList<FavoriteItem> obtenerFavoritos() {
        ArrayList<FavoriteItem> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, added_date FROM favorites ORDER BY added_date DESC", null);
            if (cursor.moveToFirst()) {
                do {
                    FavoriteItem item = new FavoriteItem();
                    item.setId(cursor.getLong(0));
                    item.setCity(cursor.getString(1));
                    item.setCountry(cursor.getString(2));
                    item.setAddedDate(cursor.getLong(3));
                    lista.add(item);
                } while (cursor.moveToNext());
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return lista;
    }

    public FavoriteItem obtenerFavoritoPorCiudad(String city, String country) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        FavoriteItem item = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, added_date FROM favorites WHERE city = ? AND country = ? LIMIT 1", new String[]{city, country});
            if (cursor.moveToFirst()) {
                item = new FavoriteItem();
                item.setId(cursor.getLong(0));
                item.setCity(cursor.getString(1));
                item.setCountry(cursor.getString(2));
                item.setAddedDate(cursor.getLong(3));
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return item;
    }

    public boolean eliminarFavorito(String city, String country) {
        SQLiteDatabase db = this.getWritableDatabase();
        int filas = db.delete("favorites", "city = ? AND country = ?", new String[]{city, country});
        db.close();
        return filas > 0;
    }

    public FavoriteItem obtenerFavoritoPorId(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        FavoriteItem item = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, added_date FROM favorites WHERE id = ? LIMIT 1", new String[]{String.valueOf(id)});
            if (cursor.moveToFirst()) {
                item = new FavoriteItem();
                item.setId(cursor.getLong(0));
                item.setCity(cursor.getString(1));
                item.setCountry(cursor.getString(2));
                item.setAddedDate(cursor.getLong(3));
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return item;
    }

    public boolean actualizarFavorito(FavoriteItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("city", item.getCity());
        values.put("country", item.getCountry());
        values.put("added_date", item.getAddedDate());
        int filas = db.update("favorites", values, "id = ?", new String[]{String.valueOf(item.getId())});
        db.close();
        return filas > 0;
    }

    public boolean eliminarFavoritoPorId(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int filas = db.delete("favorites", "id = ?", new String[]{String.valueOf(id)});
        db.close();
        return filas > 0;
    }

    public long insertarAlerta(AlertItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("city", item.getCity());
        values.put("country", item.getCountry());
        values.put("threshold", item.getThreshold());
        values.put("active", item.isActive() ? 1 : 0);
        values.put("created_date", item.getCreatedDate());
        values.put("last_notified_level", item.getLastNotifiedLevel());
        long resultado = db.insert("alerts", null, values);
        db.close();
        return resultado;
    }

    public boolean actualizarAlerta(AlertItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("city", item.getCity());
        values.put("country", item.getCountry());
        values.put("threshold", item.getThreshold());
        values.put("active", item.isActive() ? 1 : 0);
        values.put("last_notified_level", item.getLastNotifiedLevel());
        int filas = db.update("alerts", values, "id = ?", new String[]{String.valueOf(item.getId())});
        db.close();
        return filas > 0;
    }

    public ArrayList<AlertItem> obtenerAlertas() {
        ArrayList<AlertItem> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, threshold, active, created_date, last_notified_level FROM alerts ORDER BY created_date DESC", null);
            if (cursor.moveToFirst()) {
                do {
                    AlertItem item = new AlertItem();
                    item.setId(cursor.getLong(0));
                    item.setCity(cursor.getString(1));
                    item.setCountry(cursor.getString(2));
                    item.setThreshold(cursor.getString(3));
                    item.setActive(cursor.getInt(4) == 1);
                    item.setCreatedDate(cursor.getLong(5));
                    item.setLastNotifiedLevel(cursor.getString(6));
                    lista.add(item);
                } while (cursor.moveToNext());
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return lista;
    }

    public ArrayList<AlertItem> obtenerAlertasActivas() {
        ArrayList<AlertItem> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, threshold, active, created_date, last_notified_level FROM alerts WHERE active = 1", null);
            if (cursor.moveToFirst()) {
                do {
                    AlertItem item = new AlertItem();
                    item.setId(cursor.getLong(0));
                    item.setCity(cursor.getString(1));
                    item.setCountry(cursor.getString(2));
                    item.setThreshold(cursor.getString(3));
                    item.setActive(cursor.getInt(4) == 1);
                    item.setCreatedDate(cursor.getLong(5));
                    item.setLastNotifiedLevel(cursor.getString(6));
                    lista.add(item);
                } while (cursor.moveToNext());
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return lista;
    }

    public AlertItem obtenerAlertaPorCiudad(String city, String country) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        AlertItem item = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, threshold, active, created_date, last_notified_level FROM alerts WHERE city = ? AND country = ? LIMIT 1", new String[]{city, country});
            if (cursor.moveToFirst()) {
                item = new AlertItem();
                item.setId(cursor.getLong(0));
                item.setCity(cursor.getString(1));
                item.setCountry(cursor.getString(2));
                item.setThreshold(cursor.getString(3));
                item.setActive(cursor.getInt(4) == 1);
                item.setCreatedDate(cursor.getLong(5));
                item.setLastNotifiedLevel(cursor.getString(6));
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return item;
    }

    public boolean eliminarAlerta(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int filas = db.delete("alerts", "id = ?", new String[]{String.valueOf(id)});
        db.close();
        return filas > 0;
    }

    public AlertItem obtenerAlertaPorId(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        AlertItem item = null;
        try {
            cursor = db.rawQuery("SELECT id, city, country, threshold, active, created_date, last_notified_level FROM alerts WHERE id = ? LIMIT 1", new String[]{String.valueOf(id)});
            if (cursor.moveToFirst()) {
                item = new AlertItem();
                item.setId(cursor.getLong(0));
                item.setCity(cursor.getString(1));
                item.setCountry(cursor.getString(2));
                item.setThreshold(cursor.getString(3));
                item.setActive(cursor.getInt(4) == 1);
                item.setCreatedDate(cursor.getLong(5));
                item.setLastNotifiedLevel(cursor.getString(6));
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return item;
    }
}

