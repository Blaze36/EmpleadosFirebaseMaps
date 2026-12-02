package com.example.empleados;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.MenuItem;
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
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Requerimiento 4 (Mapa de empleados):
 * - Muestra un marcador por empleado (título: nombre; descripción: puesto).
 * - Al tocar la ventana de información del marcador se abre la ficha del empleado.
 * - Botón para centrar el mapa en la ubicación actual y mostrar la distancia al empleado seleccionado.
 */
public class MapaEmpleadosActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_MODO_SELECCION = "modo_seleccion_punto";
    public static final String EXTRA_LATITUD_SELECCIONADA = "latitud_seleccionada";
    public static final String EXTRA_LONGITUD_SELECCIONADA = "longitud_seleccionada";

    private static final LatLng SAN_PEDRO_SULA = new LatLng(15.5042, -88.0250);
    private static final String[] PERMISOS_UBICACION = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    private GoogleMap mapa;
    private EmpleadoRepository repositorio;
    private List<Empleado> empleados = new ArrayList<>();
    private Empleado empleadoSeleccionado;
    private Location miUbicacionActual;
    private boolean modoSeleccionPunto;

    private TextView tvEmpleadoSeleccionado;
    private TextView tvDistancia;

    private FusedLocationProviderClient fusedLocationClient;
    private CancellationTokenSource cancellationTokenSource;

    private final ActivityResultLauncher<String[]> lanzadorPermisos = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            resultado -> {
                boolean fina = Boolean.TRUE.equals(resultado.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean aproximada = Boolean.TRUE.equals(resultado.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fina || aproximada) {
                    habilitarMiUbicacionEnMapa();
                    verificarGpsYCentrar(fina);
                } else {
                    tvDistancia.setText("Permiso de ubicación denegado. Puedes seguir viendo los marcadores y fichas de empleados.");
                }
            }
    );

    private final ActivityResultLauncher<IntentSenderRequest> lanzadorActivarGps = registerForActivityResult(
            new ActivityResultContracts.StartIntentSenderForResult(),
            result -> {
                if (gpsActivo()) {
                    obtenerUbicacionYCentrar(tienePermisoFino());
                } else {
                    tvDistancia.setText("GPS apagado. Actívalo para medir la distancia desde tu ubicación.");
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mapa_empleados);

        modoSeleccionPunto = getIntent().getBooleanExtra(EXTRA_MODO_SELECCION, false);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarMapa);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            if (modoSeleccionPunto) {
                getSupportActionBar().setTitle("Mantén presionado el mapa");
            }
        }

        tvEmpleadoSeleccionado = findViewById(R.id.tvEmpleadoSeleccionado);
        tvDistancia = findViewById(R.id.tvDistancia);

        if (modoSeleccionPunto) {
            tvEmpleadoSeleccionado.setText("Mantén presionado un punto en el mapa para usar sus coordenadas.");
        }

        findViewById(R.id.btnCentrarUbicacion).setOnClickListener(v -> solicitarPermisoYCentrar());

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapa);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        repositorio = new EmpleadoRepository(this);
        repositorio.escucharEmpleados(new EmpleadoRepository.OnEmpleadosListener() {
            @Override
            public void onEmpleados(List<Empleado> lista) {
                empleados = lista;
                dibujarMarcadores();
            }

            @Override
            public void onError(String mensaje) {
                Toast.makeText(MapaEmpleadosActivity.this, mensaje, Toast.LENGTH_SHORT).show();
            }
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

    @Override
    protected void onStop() {
        super.onStop();
        if (cancellationTokenSource != null) {
            cancellationTokenSource.cancel();
            cancellationTokenSource = null;
        }
    }

    @Override
    protected void onDestroy() {
        repositorio.detenerEscucha();
        super.onDestroy();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mapa = googleMap;
        mapa.getUiSettings().setZoomControlsEnabled(true);
        mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(SAN_PEDRO_SULA, 13f));

        if (tieneAlgunPermisoUbicacion()) {
            habilitarMiUbicacionEnMapa();
        }

        // Al tocar un marcador se selecciona el empleado y se actualiza la distancia
        mapa.setOnMarkerClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof Empleado) {
                empleadoSeleccionado = (Empleado) tag;
                tvEmpleadoSeleccionado.setText(empleadoSeleccionado.nombreCompleto()
                        + " · " + empleadoSeleccionado.getPuesto());
                actualizarDistancia();
            }
            return false; // muestra también la ventana de información
        });

        // Al tocar la ventana de información del marcador se abre la ficha del empleado
        mapa.setOnInfoWindowClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof Empleado) {
                abrirFicha((Empleado) tag);
            }
        });

        // Pulsación larga para elegir un punto en el mapa (cuando no hay permiso de GPS)
        mapa.setOnMapLongClickListener(latLng -> {
            if (modoSeleccionPunto) {
                Intent data = new Intent();
                data.putExtra(EXTRA_LATITUD_SELECCIONADA, latLng.latitude);
                data.putExtra(EXTRA_LONGITUD_SELECCIONADA, latLng.longitude);
                setResult(RESULT_OK, data);
                finish();
            }
        });

        dibujarMarcadores();
    }

    private void dibujarMarcadores() {
        if (mapa == null) return;
        mapa.clear();

        Marker primero = null;
        for (Empleado e : empleados) {
            if (!Empleado.coordenadasValidas(e.getLatitud(), e.getLongitud())) {
                continue;
            }
            if (e.getLatitud() == 0.0 && e.getLongitud() == 0.0) {
                continue;
            }
            LatLng pos = new LatLng(e.getLatitud(), e.getLongitud());
            // Marcador por empleado: título = nombre, descripción = puesto
            Marker mk = mapa.addMarker(new MarkerOptions()
                    .position(pos)
                    .title(e.nombreCompleto())
                    .snippet(e.getPuesto()));
            if (mk != null) {
                mk.setTag(e);
                if (primero == null) {
                    primero = mk;
                }
            }
        }

        if (primero != null && empleadoSeleccionado == null) {
            empleadoSeleccionado = (Empleado) primero.getTag();
            if (empleadoSeleccionado != null) {
                tvEmpleadoSeleccionado.setText(empleadoSeleccionado.nombreCompleto()
                        + " · " + empleadoSeleccionado.getPuesto());
            }
            primero.showInfoWindow();
            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(primero.getPosition(), 14f));
            actualizarDistancia();
        }
    }

    private void solicitarPermisoYCentrar() {
        if (tieneAlgunPermisoUbicacion()) {
            habilitarMiUbicacionEnMapa();
            verificarGpsYCentrar(tienePermisoFino());
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Permiso para centrar en tu ubicación")
                .setMessage("La app usa tu ubicación (precisa o aproximada) para centrar el mapa donde estás y mostrar la distancia al empleado seleccionado.")
                .setPositiveButton("Conceder", (d, w) -> lanzadorPermisos.launch(PERMISOS_UBICACION))
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void verificarGpsYCentrar(boolean fina) {
        int prioridad = fina
                ? Priority.PRIORITY_HIGH_ACCURACY
                : Priority.PRIORITY_BALANCED_POWER_ACCURACY;

        LocationRequest solicitud = new LocationRequest.Builder(prioridad, 10_000).build();
        LocationSettingsRequest req = new LocationSettingsRequest.Builder()
                .addLocationRequest(solicitud)
                .build();

        LocationServices.getSettingsClient(this)
                .checkLocationSettings(req)
                .addOnSuccessListener(r -> obtenerUbicacionYCentrar(fina))
                .addOnFailureListener(e -> {
                    if (e instanceof ResolvableApiException) {
                        lanzadorActivarGps.launch(new IntentSenderRequest.Builder(
                                ((ResolvableApiException) e).getResolution()).build());
                    } else if (!gpsActivo()) {
                        new MaterialAlertDialogBuilder(this)
                                .setTitle("GPS apagado")
                                .setMessage("Activa el GPS para centrar el mapa en tu ubicación actual y calcular la distancia.")
                                .setPositiveButton("Ajustes", (d, w) ->
                                        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                                .setNegativeButton(R.string.cancelar, null)
                                .show();
                    } else {
                        obtenerUbicacionYCentrar(fina);
                    }
                });
    }

    @SuppressLint("MissingPermission")
    private void obtenerUbicacionYCentrar(boolean fina) {
        if (!tieneAlgunPermisoUbicacion()) return;

        int prioridad = fina
                ? Priority.PRIORITY_HIGH_ACCURACY
                : Priority.PRIORITY_BALANCED_POWER_ACCURACY;

        tvDistancia.setText("Obteniendo ubicación actual…");

        if (cancellationTokenSource != null) {
            cancellationTokenSource.cancel();
        }
        cancellationTokenSource = new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(prioridad, cancellationTokenSource.getToken())
                .addOnSuccessListener(this, loc -> {
                    if (loc != null) {
                        centrarEn(loc);
                    } else {
                        fusedLocationClient.getLastLocation().addOnSuccessListener(this, ultima -> {
                            if (ultima != null) {
                                centrarEn(ultima);
                            } else {
                                tvDistancia.setText("Sin lectura GPS reciente. En el emulador usa Extended Controls -> Location.");
                            }
                        });
                    }
                });
    }

    private void centrarEn(Location loc) {
        miUbicacionActual = loc;
        if (mapa != null) {
            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(loc.getLatitude(), loc.getLongitude()), 15f));
        }
        actualizarDistancia();
    }

    private void actualizarDistancia() {
        if (empleadoSeleccionado == null) {
            return;
        }
        if (miUbicacionActual == null) {
            tvDistancia.setText("Pulsa «Mi ubicación y distancia» para medir la distancia a "
                    + empleadoSeleccionado.nombreCompleto() + ".");
            return;
        }
        float[] d = new float[1];
        Location.distanceBetween(
                miUbicacionActual.getLatitude(),
                miUbicacionActual.getLongitude(),
                empleadoSeleccionado.getLatitud(),
                empleadoSeleccionado.getLongitud(),
                d
        );
        float metros = d[0];
        String textoDistancia = (metros >= 1000f)
                ? String.format(Locale.US, "%.2f km (%.0f m)", metros / 1000f, metros)
                : String.format(Locale.US, "%.0f metros", metros);
        tvDistancia.setText("Distancia a " + empleadoSeleccionado.nombreCompleto() + ": " + textoDistancia);
    }

    private void abrirFicha(Empleado empleado) {
        Intent i = new Intent(this, EmpleadoDetalleActivity.class);
        i.putExtra(EmpleadoDetalleActivity.EXTRA_EMPLEADO, empleado);
        if (miUbicacionActual != null) {
            float[] d = new float[1];
            Location.distanceBetween(
                    miUbicacionActual.getLatitude(),
                    miUbicacionActual.getLongitude(),
                    empleado.getLatitud(),
                    empleado.getLongitud(),
                    d
            );
            i.putExtra(EmpleadoDetalleActivity.EXTRA_DISTANCIA_METROS, d[0]);
        }
        startActivity(i);
    }

    @SuppressLint("MissingPermission")
    private void habilitarMiUbicacionEnMapa() {
        if (mapa != null && tieneAlgunPermisoUbicacion()) {
            mapa.setMyLocationEnabled(true);
        }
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
