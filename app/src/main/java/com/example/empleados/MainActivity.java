package com.example.empleados;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private final List<Empleado> todos = new ArrayList<>();
    private EmpleadoRepository repositorio;
    private EmpleadoAdapter adapter;
    private CircularProgressIndicator progreso;
    private TextView tvEstado;
    private TextView tvVacio;
    private String filtro = "";
    private boolean cargado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        progreso = findViewById(R.id.progreso);
        tvEstado = findViewById(R.id.tvEstado);
        tvVacio = findViewById(R.id.tvVacio);
        TextInputEditText etBuscar = findViewById(R.id.etBuscar);

        adapter = new EmpleadoAdapter(this::abrirFormulario);
        RecyclerView rvEmpleados = findViewById(R.id.rvEmpleados);
        rvEmpleados.setLayoutManager(new LinearLayoutManager(this));
        rvEmpleados.setAdapter(adapter);

        findViewById(R.id.fabAgregar).setOnClickListener(v -> abrirFormulario(null));
        findViewById(R.id.btnAbrirMapa).setOnClickListener(v ->
                startActivity(new Intent(this, MapaEmpleadosActivity.class)));

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtro = s.toString();
                aplicarFiltro();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        repositorio = new EmpleadoRepository(this);
        repositorio.escucharConexion(this::mostrarEstadoConexion);
        repositorio.escucharEmpleados(new EmpleadoRepository.OnEmpleadosListener() {
            @Override
            public void onEmpleados(List<Empleado> empleados) {
                progreso.setVisibility(View.GONE);
                cargado = true;
                todos.clear();
                todos.addAll(empleados);
                aplicarFiltro();
            }

            @Override
            public void onError(String mensaje) {
                progreso.setVisibility(View.GONE);
                Snackbar.make(findViewById(R.id.main), getString(R.string.error_leer, mensaje),
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        repositorio.detenerEscucha();
        super.onDestroy();
    }

    private void mostrarEstadoConexion(boolean conectado) {
        tvEstado.setVisibility(conectado ? View.GONE : View.VISIBLE);
    }

    private void aplicarFiltro() {
        String busqueda = filtro.trim().toLowerCase(Locale.ROOT);
        List<Empleado> visibles = new ArrayList<>();
        for (Empleado empleado : todos) {
            if (coincide(empleado, busqueda)) {
                visibles.add(empleado);
            }
        }
        adapter.setEmpleados(visibles);
        tvVacio.setVisibility(cargado && visibles.isEmpty() ? View.VISIBLE : View.GONE);
        tvVacio.setText(todos.isEmpty() ? R.string.sin_empleados : R.string.sin_resultados);
    }

    private boolean coincide(Empleado empleado, String busqueda) {
        return busqueda.isEmpty()
                || contiene(empleado.nombreCompleto(), busqueda)
                || contiene(empleado.getDepartamento(), busqueda);
    }

    private boolean contiene(String valor, String busqueda) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(busqueda);
    }

    private void abrirFormulario(Empleado empleado) {
        Intent intent = new Intent(this, EmpleadoFormActivity.class);
        if (empleado != null) {
            intent.putExtra(EmpleadoFormActivity.EXTRA_EMPLEADO, empleado);
        }
        startActivity(intent);
    }
}
