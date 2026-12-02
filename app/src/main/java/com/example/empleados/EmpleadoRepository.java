package com.example.empleados;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class EmpleadoRepository {

    private static final String TAG = "EmpleadoRepository";
    private static final String NODO_EMPLEADOS = "empleados";
    private static final Comparator<Empleado> POR_APELLIDO = Comparator
            .comparing(Empleado::getApellido, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(Empleado::getNombre, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    private final Context contexto;
    private final DatabaseReference empleadosRef;
    private final DatabaseReference conexionRef;
    private ValueEventListener listaListener;
    private ValueEventListener conexionListener;

    public EmpleadoRepository(Context contexto) {
        this.contexto = contexto.getApplicationContext();
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        empleadosRef = database.getReference(NODO_EMPLEADOS);
        conexionRef = database.getReference(".info/connected");
    }

    public void escucharEmpleados(OnEmpleadosListener listener) {
        listaListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                listener.onEmpleados(convertir(snapshot));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(mensajeDe(error));
            }
        };
        empleadosRef.addValueEventListener(listaListener);
    }

    public void escucharConexion(OnConexionListener listener) {
        conexionListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                listener.onCambioConexion(Boolean.TRUE.equals(snapshot.getValue(Boolean.class)));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onCambioConexion(false);
            }
        };
        conexionRef.addValueEventListener(conexionListener);
    }

    public void detenerEscucha() {
        if (listaListener != null) {
            empleadosRef.removeEventListener(listaListener);
            listaListener = null;
        }
        if (conexionListener != null) {
            conexionRef.removeEventListener(conexionListener);
            conexionListener = null;
        }
    }

    public void crear(Empleado empleado, OnOperacionListener listener) {
        DatabaseReference nuevoRef = empleadosRef.push();
        empleado.setId(nuevoRef.getKey());
        // Usa toMap() (LinkedHashMap) para guardar primero la latitud y después la longitud
        nuevoRef.setValue(empleado.toMap(), (error, ref) -> notificar(error, listener));
    }

    public void actualizar(Empleado empleado, OnOperacionListener listener) {
        empleadosRef.child(empleado.getId())
                .updateChildren(empleado.toMap(), (error, ref) -> notificar(error, listener));
    }

    public void eliminar(String id, OnOperacionListener listener) {
        empleadosRef.child(id).removeValue((error, ref) -> notificar(error, listener));
    }

    private void notificar(DatabaseError error, OnOperacionListener listener) {
        if (error == null) {
            listener.onExito();
        } else {
            listener.onError(mensajeDe(error));
        }
    }

    private List<Empleado> convertir(DataSnapshot snapshot) {
        List<Empleado> empleados = new ArrayList<>();
        for (DataSnapshot hijo : snapshot.getChildren()) {
            try {
                Empleado empleado = hijo.getValue(Empleado.class);
                if (empleado != null) {
                    empleado.setId(hijo.getKey());
                    empleados.add(empleado);
                }
            } catch (DatabaseException e) {
                Log.w(TAG, "Registro omitido por formato incorrecto: " + hijo.getKey(), e);
            }
        }
        Collections.sort(empleados, POR_APELLIDO);
        return empleados;
    }

    private String mensajeDe(DatabaseError error) {
        switch (error.getCode()) {
            case DatabaseError.PERMISSION_DENIED:
                return contexto.getString(R.string.error_permiso);
            case DatabaseError.NETWORK_ERROR:
            case DatabaseError.DISCONNECTED:
                return contexto.getString(R.string.error_red);
            default:
                return contexto.getString(R.string.error_generico, error.getMessage());
        }
    }

    public interface OnEmpleadosListener {
        void onEmpleados(List<Empleado> empleados);

        void onError(String mensaje);
    }

    public interface OnConexionListener {
        void onCambioConexion(boolean conectado);
    }

    public interface OnOperacionListener {
        void onExito();

        void onError(String mensaje);
    }
}
