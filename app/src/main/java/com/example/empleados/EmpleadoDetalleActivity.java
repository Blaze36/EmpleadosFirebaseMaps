package com.example.empleados;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.Locale;

/**
 * Ficha del empleado que se abre al tocar la ventana de información (InfoWindow)
 * del marcador en el mapa de empleados.
 */
public class EmpleadoDetalleActivity extends AppCompatActivity {

    public static final String EXTRA_EMPLEADO = "empleado";
    public static final String EXTRA_DISTANCIA_METROS = "distancia_metros";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_empleado_detalle);

        MaterialToolbar toolbar = findViewById(R.id.toolbarDetalle);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.titulo_ficha);
        }

        Empleado empleado = (Empleado) getIntent().getSerializableExtra(EXTRA_EMPLEADO);
        if (empleado == null) {
            finish();
            return;
        }

        ((TextView) findViewById(R.id.tvFichaNombre)).setText(empleado.nombreCompleto());
        ((TextView) findViewById(R.id.tvFichaPuesto)).setText(empleado.getPuesto());
        ((TextView) findViewById(R.id.tvFichaDepartamento)).setText("Departamento / Sucursal: " + empleado.getDepartamento());
        ((TextView) findViewById(R.id.tvFichaCorreo)).setText("Correo: " + empleado.getCorreo());
        ((TextView) findViewById(R.id.tvFichaTelefono)).setText("Teléfono: " + empleado.getTelefono());
        ((TextView) findViewById(R.id.tvFichaSalario)).setText(String.format(Locale.US, "Salario: L %.2f", empleado.getSalario()));
        ((TextView) findViewById(R.id.tvFichaFecha)).setText("Fecha de ingreso: " + empleado.getFechaIngreso());
        ((TextView) findViewById(R.id.tvFichaLatitud)).setText(String.format(Locale.US, "1. Latitud:   %.6f", empleado.getLatitud()));
        ((TextView) findViewById(R.id.tvFichaLongitud)).setText(String.format(Locale.US, "2. Longitud:  %.6f", empleado.getLongitud()));

        TextView tvFichaDistancia = findViewById(R.id.tvFichaDistancia);
        if (getIntent().hasExtra(EXTRA_DISTANCIA_METROS)) {
            float metros = getIntent().getFloatExtra(EXTRA_DISTANCIA_METROS, 0f);
            String txt = (metros >= 1000f)
                    ? String.format(Locale.US, "Distancia desde tu ubicación: %.2f km (%.0f m)", metros / 1000f, metros)
                    : String.format(Locale.US, "Distancia desde tu ubicación: %.0f metros", metros);
            tvFichaDistancia.setText(txt);
            tvFichaDistancia.setVisibility(View.VISIBLE);
        }

        findViewById(R.id.btnEditarDesdeFicha).setOnClickListener(v -> {
            Intent i = new Intent(this, EmpleadoFormActivity.class);
            i.putExtra(EmpleadoFormActivity.EXTRA_EMPLEADO, empleado);
            startActivity(i);
            finish();
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
