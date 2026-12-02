package com.example.empleados;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.provider.Settings;
import android.util.Patterns;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.common.api.ResolvableApiException;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class EmpleadoFormActivity extends AppCompatActivity {

    public static final String EXTRA_EMPLEADO = "empleado";

    private static final String[] PERMISOS_UBICACION = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    private EmpleadoRepository repositorio;
    private Empleado original;
    private boolean conectado;

    private TextInputLayout tilNombre;
    private TextInputLayout tilApellido;
    private TextInputLayout tilPuesto;
    private TextInputLayout tilDepartamento;
    private TextInputLayout tilCorreo;
    private TextInputLayout tilTelefono;
    private TextInputLayout tilSalario;
    private TextInputLayout tilFecha;
    private TextInputLayout tilLatitud;
    private TextInputLayout tilLongitud;
    private TextInputEditText etNombre;
    private TextInputEditText etApellido;
    private TextInputEditText etPuesto;
    private TextInputEditText etDepartamento;
    private TextInputEditText etCorreo;
    private TextInputEditText etTelefono;
    private TextInputEditText etSalario;
    private TextInputEditText etFecha;
    private TextInputEditText etLatitud;
    private TextInputEditText etLongitud;
    private TextView tvEstadoUbicacion;
    private MaterialButton btnGuardar;
    private MaterialButton btnEliminar;
    private LinearProgressIndicator progreso;

    private FusedLocationProviderClient fusedLocationClient;
    private CancellationTokenSource cancellationTokenSource;
    private boolean esperandoActualizacionUnica = false;

    private final LocationCallback locationCallbackUnico = new LocationCallback() {
        @Override
        public void onLocationResult(@NonNull LocationResult resultado) {
            Location loc = resultado.getLastLocation();
            if (loc != null) {
                mostrarUbicacionObtenida(loc, tienePermisoFino());
                detenerUbicacion();
            }
        }
    };

    /**
     * Respuesta del usuario al cuadro de permisos de ubicación (Fina y Aproximada juntas).
     * Respeta si el usuario elige ubicación aproximada o niega el permiso.
     */
    private final ActivityResultLauncher<String[]> lanzadorPermisos = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            resultado -> {
                boolean fina = Boolean.TRUE.equals(resultado.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean aproximada = Boolean.TRUE.equals(resultado.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fina || aproximada) {
                    verificarGpsYObtenerUbicacion(fina);
                } else {
                    manejarPermisoDenegado();
                }
            }
    );

    /** Respuesta al diálogo del sistema para activar el GPS (SettingsClient). */
    private final ActivityResultLauncher<IntentSenderRequest> lanzadorActivarGps = registerForActivityResult(
            new ActivityResultContracts.StartIntentSenderForResult(),
            result -> {
                if (gpsActivo()) {
                    obtenerUbicacion(tienePermisoFino());
                } else {
                    tvEstadoUbicacion.setText("GPS apagado. Puedes elegir el punto en el mapa o escribir la latitud y longitud.");
                }
            }
    );

    /** Respuesta al elegir coordenadas directamente en el mapa. */
    private final ActivityResultLauncher<Intent> lanzadorElegirEnMapa = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    double lat = result.getData().getDoubleExtra(MapaEmpleadosActivity.EXTRA_LATITUD_SELECCIONADA, 15.50417);
                    double lng = result.getData().getDoubleExtra(MapaEmpleadosActivity.EXTRA_LONGITUD_SELECCIONADA, -88.02500);
                    asignarCoordenadas(lat, lng);
                    tvEstadoUbicacion.setText("Ubicación seleccionada en el mapa (primero latitud, después longitud).");
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_empleado_form);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        tilNombre = findViewById(R.id.tilNombre);
        tilApellido = findViewById(R.id.tilApellido);
        tilPuesto = findViewById(R.id.tilPuesto);
        tilDepartamento = findViewById(R.id.tilDepartamento);
        tilCorreo = findViewById(R.id.tilCorreo);
        tilTelefono = findViewById(R.id.tilTelefono);
        tilSalario = findViewById(R.id.tilSalario);
        tilFecha = findViewById(R.id.tilFecha);
        tilLatitud = findViewById(R.id.tilLatitud);
        tilLongitud = findViewById(R.id.tilLongitud);
        etNombre = findViewById(R.id.etNombre);
        etApellido = findViewById(R.id.etApellido);
        etPuesto = findViewById(R.id.etPuesto);
        etDepartamento = findViewById(R.id.etDepartamento);
        etCorreo = findViewById(R.id.etCorreo);
        etTelefono = findViewById(R.id.etTelefono);
        etSalario = findViewById(R.id.etSalario);
        etFecha = findViewById(R.id.etFecha);
        etLatitud = findViewById(R.id.etLatitud);
        etLongitud = findViewById(R.id.etLongitud);
        tvEstadoUbicacion = findViewById(R.id.tvEstadoUbicacion);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnEliminar = findViewById(R.id.btnEliminar);
        progreso = findViewById(R.id.progreso);

        original = (Empleado) getIntent().getSerializableExtra(EXTRA_EMPLEADO);
        if (original != null) {
            getSupportActionBar().setTitle(R.string.titulo_editar);
            rellenarFormulario(original);
            btnEliminar.setVisibility(View.VISIBLE);
        } else {
            getSupportActionBar().setTitle(R.string.titulo_nuevo);
        }

        // Requerimiento 2: Pedir ACCESS_FINE_LOCATION y ACCESS_COARSE_LOCATION al tocar un botón (NO al abrir la app)
        findViewById(R.id.btnObtenerUbicacion).setOnClickListener(v -> explicarYSolicitarPermiso());

        findViewById(R.id.btnElegirEnMapa).setOnClickListener(v -> {
            Intent i = new Intent(this, MapaEmpleadosActivity.class);
            i.putExtra(MapaEmpleadosActivity.EXTRA_MODO_SELECCION, true);
            lanzadorElegirEnMapa.launch(i);
        });

        etFecha.setOnClickListener(v -> mostrarSelectorFecha());
        btnGuardar.setOnClickListener(v -> guardar());
        btnEliminar.setOnClickListener(v -> confirmarEliminacion());

        repositorio = new EmpleadoRepository(this);
        repositorio.escucharConexion(estado -> conectado = estado);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Ahorro de batería (Módulo 013): detener solicitudes pendientes al salir de la pantalla
        detenerUbicacion();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        repositorio.detenerEscucha();
        super.onDestroy();
    }

    /**
     * Explica al usuario para qué se usa la ubicación antes de solicitar
     * ACCESS_FINE_LOCATION y ACCESS_COARSE_LOCATION.
     */
    private void explicarYSolicitarPermiso() {
        if (tieneAlgunPermisoUbicacion()) {
            verificarGpsYObtenerUbicacion(tienePermisoFino());
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Permiso de ubicación")
                .setMessage("La aplicación necesita acceso a tu ubicación (precisa o aproximada) para registrar la latitud y longitud de la sucursal o lugar de trabajo del empleado y mostrarlo en el mapa.\n\nSi decides no concederlo, podrás seguir usando la app eligiendo el punto en el mapa o ingresando las coordenadas.")
                .setPositiveButton("Continuar", (d, w) -> lanzadorPermisos.launch(PERMISOS_UBICACION))
                .setNegativeButton("Cancelar", (d, w) ->
                        tvEstadoUbicacion.setText("Solicitud cancelada. Puedes elegir el punto en el mapa o escribir la latitud y longitud."))
                .show();
    }

    private void verificarGpsYObtenerUbicacion(boolean fina) {
        int prioridad = fina
                ? Priority.PRIORITY_HIGH_ACCURACY
                : Priority.PRIORITY_BALANCED_POWER_ACCURACY;

        LocationRequest solicitud = new LocationRequest.Builder(prioridad, 10_000).build();
        LocationSettingsRequest req = new LocationSettingsRequest.Builder()
                .addLocationRequest(solicitud)
                .build();

        LocationServices.getSettingsClient(this)
                .checkLocationSettings(req)
                .addOnSuccessListener(r -> obtenerUbicacion(fina))
                .addOnFailureListener(e -> {
                    if (e instanceof ResolvableApiException) {
                        tvEstadoUbicacion.setText("El GPS está apagado. Solicitud para activarlo…");
                        lanzadorActivarGps.launch(new IntentSenderRequest.Builder(
                                ((ResolvableApiException) e).getResolution()).build());
                    } else if (!gpsActivo()) {
                        mostrarDialogoGpsApagado();
                    } else {
                        obtenerUbicacion(fina);
                    }
                });
    }

    @SuppressLint("MissingPermission")
    private void obtenerUbicacion(boolean fina) {
        if (!tieneAlgunPermisoUbicacion()) {
            manejarPermisoDenegado();
            return;
        }

        int prioridad = fina
                ? Priority.PRIORITY_HIGH_ACCURACY
                : Priority.PRIORITY_BALANCED_POWER_ACCURACY;

        tvEstadoUbicacion.setText(fina
                ? "Obteniendo ubicación precisa (GPS) con FusedLocationProviderClient…"
                : "Obteniendo ubicación aproximada (COARSE) con FusedLocationProviderClient…");

        if (cancellationTokenSource != null) {
            cancellationTokenSource.cancel();
        }
        cancellationTokenSource = new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(prioridad, cancellationTokenSource.getToken())
                .addOnSuccessListener(this, loc -> {
                    if (loc != null) {
                        mostrarUbicacionObtenida(loc, fina);
                    } else {
                        intentarUltimaUbicacion(prioridad, fina);
                    }
                })
                .addOnFailureListener(this, e -> intentarUltimaUbicacion(prioridad, fina));
    }

    @SuppressLint("MissingPermission")
    private void intentarUltimaUbicacion(int prioridad, boolean fina) {
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, ultima -> {
            if (ultima != null) {
                mostrarUbicacionObtenida(ultima, fina);
            } else if (!gpsActivo()) {
                mostrarDialogoGpsApagado();
            } else if (!esperandoActualizacionUnica) {
                esperandoActualizacionUnica = true;
                LocationRequest req = new LocationRequest.Builder(prioridad, 2_000)
                        .setMaxUpdates(1)
                        .build();
                fusedLocationClient.requestLocationUpdates(req, locationCallbackUnico, Looper.getMainLooper());
            }
        });
    }

    private void detenerUbicacion() {
        if (cancellationTokenSource != null) {
            cancellationTokenSource.cancel();
            cancellationTokenSource = null;
        }
        if (esperandoActualizacionUnica) {
            fusedLocationClient.removeLocationUpdates(locationCallbackUnico);
            esperandoActualizacionUnica = false;
        }
    }

    private void mostrarUbicacionObtenida(Location loc, boolean fina) {
        asignarCoordenadas(loc.getLatitude(), loc.getLongitude());
        String tipo = fina ? "Ubicación precisa (FINE)" : "Ubicación aproximada (COARSE)";
        tvEstadoUbicacion.setText(String.format(Locale.getDefault(),
                "%s obtenida (±%d m). Primero latitud, después longitud.",
                tipo, Math.round(loc.getAccuracy())));
    }

    private void asignarCoordenadas(double latitud, double longitud) {
        etLatitud.setText(String.format(Locale.US, "%.6f", latitud));
        etLongitud.setText(String.format(Locale.US, "%.6f", longitud));
        tilLatitud.setError(null);
        tilLongitud.setError(null);
    }

    private void manejarPermisoDenegado() {
        tvEstadoUbicacion.setText("Permiso de ubicación denegado. La app sigue funcionando: elige el lugar en el mapa o ingresa latitud y longitud.");
        new MaterialAlertDialogBuilder(this)
                .setTitle("Permiso de ubicación denegado")
                .setMessage("No se concedió el permiso de ubicación. La app sigue funcionando normalmente:\n\n"
                        + "• Puedes pulsar «Elegir en el mapa» para señalar la sucursal.\n"
                        + "• Puedes escribir la latitud y longitud manualmente.\n"
                        + "• O puedes abrir Ajustes si deseas activar el permiso.")
                .setPositiveButton("Elegir en el mapa", (d, w) -> {
                    Intent i = new Intent(this, MapaEmpleadosActivity.class);
                    i.putExtra(MapaEmpleadosActivity.EXTRA_MODO_SELECCION, true);
                    lanzadorElegirEnMapa.launch(i);
                })
                .setNeutralButton("Ajustes", (d, w) ->
                        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", getPackageName(), null))))
                .setNegativeButton("Continuar aquí", null)
                .show();
    }

    private void mostrarDialogoGpsApagado() {
        tvEstadoUbicacion.setText("El GPS está apagado. Actívalo o elige el punto en el mapa.");
        new MaterialAlertDialogBuilder(this)
                .setTitle("GPS desactivado")
                .setMessage("La ubicación del dispositivo está desactivada. Puedes encender el GPS o elegir la ubicación directamente en el mapa.")
                .setPositiveButton("Activar GPS", (d, w) ->
                        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                .setNeutralButton("Elegir en el mapa", (d, w) -> {
                    Intent i = new Intent(this, MapaEmpleadosActivity.class);
                    i.putExtra(MapaEmpleadosActivity.EXTRA_MODO_SELECCION, true);
                    lanzadorElegirEnMapa.launch(i);
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void guardar() {
        if (!validarFormulario()) {
            mostrar(getString(R.string.error_revisar));
            return;
        }
        if (!conectado) {
            mostrar(getString(R.string.aviso_sin_conexion));
        }
        mostrarCargando(true);
        Empleado empleado = leerFormulario();
        if (original == null) {
            repositorio.crear(empleado, alTerminar(R.string.guardado_ok, R.string.error_guardar));
        } else {
            repositorio.actualizar(empleado, alTerminar(R.string.guardado_ok, R.string.error_guardar));
        }
    }

    private void confirmarEliminacion() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.titulo_eliminar)
                .setMessage(getString(R.string.mensaje_eliminar, original.nombreCompleto()))
                .setPositiveButton(R.string.eliminar, (dialogo, opcion) -> {
                    mostrarCargando(true);
                    repositorio.eliminar(original.getId(),
                            alTerminar(R.string.eliminado_ok, R.string.error_eliminar));
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private EmpleadoRepository.OnOperacionListener alTerminar(int mensajeExito, int mensajeError) {
        return new EmpleadoRepository.OnOperacionListener() {
            @Override
            public void onExito() {
                Toast.makeText(EmpleadoFormActivity.this, mensajeExito, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String mensaje) {
                mostrarCargando(false);
                mostrar(getString(mensajeError, mensaje));
            }
        };
    }

    private boolean validarFormulario() {
        boolean valido = true;
        valido &= marcar(tilNombre, errorObligatorio(texto(etNombre)));
        valido &= marcar(tilApellido, errorObligatorio(texto(etApellido)));
        valido &= marcar(tilPuesto, errorObligatorio(texto(etPuesto)));
        valido &= marcar(tilDepartamento, errorObligatorio(texto(etDepartamento)));
        valido &= marcar(tilCorreo, errorCorreo(texto(etCorreo)));
        valido &= marcar(tilTelefono, errorTelefono(texto(etTelefono)));
        valido &= marcar(tilSalario, errorSalario(texto(etSalario)));
        valido &= marcar(tilFecha, errorObligatorio(texto(etFecha)));
        valido &= marcar(tilLatitud, errorLatitud(texto(etLatitud)));
        valido &= marcar(tilLongitud, errorLongitud(texto(etLongitud)));
        return valido;
    }

    private boolean marcar(TextInputLayout campo, String error) {
        campo.setError(error);
        return error == null;
    }

    private String errorObligatorio(String valor) {
        return valor.isEmpty() ? getString(R.string.error_obligatorio) : null;
    }

    private String errorCorreo(String valor) {
        if (valor.isEmpty()) {
            return getString(R.string.error_obligatorio);
        }
        return Patterns.EMAIL_ADDRESS.matcher(valor).matches() ? null : getString(R.string.error_correo);
    }

    private String errorTelefono(String valor) {
        if (valor.isEmpty()) {
            return getString(R.string.error_obligatorio);
        }
        return valor.matches("\\+?\\d{8,15}") ? null : getString(R.string.error_telefono);
    }

    private String errorSalario(String valor) {
        if (valor.isEmpty()) {
            return getString(R.string.error_obligatorio);
        }
        try {
            return Double.parseDouble(valor) > 0 ? null : getString(R.string.error_salario);
        } catch (NumberFormatException e) {
            return getString(R.string.error_salario);
        }
    }

    private String errorLatitud(String valor) {
        if (valor.isEmpty()) {
            return getString(R.string.error_obligatorio);
        }
        try {
            double lat = Double.parseDouble(valor.replace(',', '.'));
            return (lat >= -90.0 && lat <= 90.0) ? null : getString(R.string.error_latitud);
        } catch (NumberFormatException e) {
            return getString(R.string.error_latitud);
        }
    }

    private String errorLongitud(String valor) {
        if (valor.isEmpty()) {
            return getString(R.string.error_obligatorio);
        }
        try {
            double lng = Double.parseDouble(valor.replace(',', '.'));
            return (lng >= -180.0 && lng <= 180.0) ? null : getString(R.string.error_longitud);
        } catch (NumberFormatException e) {
            return getString(R.string.error_longitud);
        }
    }

    private Empleado leerFormulario() {
        double lat = Double.parseDouble(texto(etLatitud).replace(',', '.'));
        double lng = Double.parseDouble(texto(etLongitud).replace(',', '.'));
        Empleado empleado = new Empleado(
                texto(etNombre),
                texto(etApellido),
                texto(etPuesto),
                texto(etDepartamento),
                texto(etCorreo),
                texto(etTelefono),
                Double.parseDouble(texto(etSalario)),
                texto(etFecha),
                lat,
                lng);
        if (original != null) {
            empleado.setId(original.getId());
        }
        return empleado;
    }

    private void rellenarFormulario(Empleado empleado) {
        etNombre.setText(empleado.getNombre());
        etApellido.setText(empleado.getApellido());
        etPuesto.setText(empleado.getPuesto());
        etDepartamento.setText(empleado.getDepartamento());
        etCorreo.setText(empleado.getCorreo());
        etTelefono.setText(empleado.getTelefono());
        etSalario.setText(formatearSalario(empleado.getSalario()));
        etFecha.setText(empleado.getFechaIngreso());
        asignarCoordenadas(empleado.getLatitud(), empleado.getLongitud());
    }

    private String formatearSalario(double salario) {
        return salario == Math.rint(salario) ? String.valueOf((long) salario) : String.valueOf(salario);
    }

    private void mostrarSelectorFecha() {
        Calendar calendario = Calendar.getInstance();
        try {
            Date fecha = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(texto(etFecha));
            if (fecha != null) {
                calendario.setTime(fecha);
            }
        } catch (ParseException e) {
            // Sin fecha válida previa: el selector muestra la fecha de hoy.
        }
        DatePickerDialog selector = new DatePickerDialog(this, (vista, anio, mes, dia) -> {
            etFecha.setText(String.format(Locale.US, "%04d-%02d-%02d", anio, mes + 1, dia));
            tilFecha.setError(null);
        }, calendario.get(Calendar.YEAR), calendario.get(Calendar.MONTH), calendario.get(Calendar.DAY_OF_MONTH));
        selector.getDatePicker().setMaxDate(System.currentTimeMillis());
        selector.show();
    }

    private void mostrarCargando(boolean cargando) {
        progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
        btnGuardar.setEnabled(!cargando);
        btnEliminar.setEnabled(!cargando);
    }

    private void mostrar(String mensaje) {
        Snackbar.make(findViewById(R.id.main), mensaje, Snackbar.LENGTH_LONG).show();
    }

    private String texto(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    private boolean tienePermisoFino() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean tieneAlgunPermisoUbicacion() {
        return tienePermisoFino()
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean gpsActivo() {
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (lm == null) return false;
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }
}
