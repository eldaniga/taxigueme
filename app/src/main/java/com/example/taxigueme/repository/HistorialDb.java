package com.example.taxigueme.repository;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.taxigueme.model.EntradaHistorial;
import com.example.taxigueme.model.EstadoViaje;

import java.util.ArrayList;
import java.util.List;

/**
 * Copia local del historial en SQLite, con la misma estructura que la clase Db de
 * la sesión 4 (SQLiteOpenHelper + ContentValues + Cursor).
 *
 * <p>Firestore es la fuente de verdad (característica 10: historial persistente en
 * la nube). Esta copia permite consultar los viajes anteriores sin conexión y
 * mostrarlos al instante mientras llega la versión del servidor.</p>
 */
public class HistorialDb extends SQLiteOpenHelper {

    private static final String NAME = "historial.db";
    private static final int VERSION = 1;
    private static final String TABLE = "viajes";
    private static final String ID = "_id";
    private static final String VIAJE_ID = "viaje_id";
    private static final String USUARIO = "usuario";
    private static final String FECHA = "fecha";
    private static final String ESTADO = "estado";
    private static final String DISTANCIA = "distancia";
    private static final String PRECIO = "precio";
    private static final String OTRA_PERSONA = "otra_persona";
    private static final String MATRICULA = "matricula";

    public HistorialDb(Context context) {
        super(context.getApplicationContext(), NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + VIAJE_ID + " TEXT NOT NULL, "
                + USUARIO + " TEXT NOT NULL, "
                + FECHA + " INTEGER NOT NULL, "
                + ESTADO + " TEXT NOT NULL, "
                + DISTANCIA + " REAL NOT NULL, "
                + PRECIO + " REAL NOT NULL, "
                + OTRA_PERSONA + " TEXT, "
                + MATRICULA + " TEXT, "
                // Un mismo viaje solo una vez por usuario: al resincronizar se reemplaza
                + "UNIQUE(" + VIAJE_ID + ", " + USUARIO + "))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Igual que en la sesión 4: al cambiar VERSION hará falta una migración.
        throw new UnsupportedOperationException("Falta migración de la base de datos");
    }

    /** Guarda (o reemplaza) las entradas de un usuario en una sola transacción. */
    public void guardar(String usuario, List<EntradaHistorial> entradas) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (EntradaHistorial e : entradas) {
                ContentValues datos = new ContentValues();
                datos.put(VIAJE_ID, e.getViajeId());
                datos.put(USUARIO, usuario);
                datos.put(FECHA, e.getFechaMs());
                datos.put(ESTADO, e.getEstado().name());
                datos.put(DISTANCIA, e.getDistanciaMetros());
                datos.put(PRECIO, e.getPrecio());
                datos.put(OTRA_PERSONA, e.getOtraPersona());
                datos.put(MATRICULA, e.getMatricula());
                db.insertWithOnConflict(TABLE, null, datos, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Lee el historial de un usuario, del más reciente al más antiguo (como readLocation, S4). */
    public List<EntradaHistorial> leer(String usuario) {
        List<EntradaHistorial> resultado = new ArrayList<>();
        String[] columnas = {VIAJE_ID, FECHA, ESTADO, DISTANCIA, PRECIO, OTRA_PERSONA, MATRICULA};
        try (Cursor cursor = getReadableDatabase().query(TABLE, columnas,
                USUARIO + " = ?", new String[]{usuario}, null, null, FECHA + " DESC")) {
            while (cursor.moveToNext()) {
                resultado.add(new EntradaHistorial(
                        cursor.getString(0), cursor.getLong(1),
                        EstadoViaje.valueOf(cursor.getString(2)),
                        cursor.getDouble(3), cursor.getDouble(4),
                        cursor.getString(5), cursor.getString(6)));
            }
        }
        return resultado;
    }

    /** Borra la copia local de un usuario (ejercicio "vaciar el histórico" de la S4). */
    public int borrar(String usuario) {
        return getWritableDatabase().delete(TABLE, USUARIO + " = ?", new String[]{usuario});
    }
}
