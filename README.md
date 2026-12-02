# EmpleadosFirebase · Tarea 3.2 + Tarea 3.3 (Módulo 013: Google Maps y Ubicación)

CRUD de empleados con **Java**, **Android Studio**, **Firebase Realtime Database**, **Google Maps SDK for Android**, **`secrets-gradle-plugin`** y **`FusedLocationProviderClient`**.

---

## Requerimientos del Módulo 013 Implementados

1. **Maps SDK y clave de API (`secrets-gradle-plugin`)**
   - El plugin `com.google.android.libraries.mapsplatform.secrets-gradle-plugin` lee `MAPS_API_KEY` desde `local.properties` (ignorado en `.gitignore` para que la clave nunca aparezca en GitHub) y usa `local.defaults.properties` como respaldo.
   - `AndroidManifest.xml` inyecta `<meta-data android:name="com.google.android.geo.API_KEY" android:value="${MAPS_API_KEY}" />`.
   - **Restricción de la clave en Google Cloud**:
     - **Paquete**: `com.example.empleados`
     - **Huella SHA-1**: `B2:6B:9B:56:1C:67:AE:15:6F:A1:CA:19:B4:84:8A:27:BE:92:35:7E`
     - **API restringida**: `Maps SDK for Android`

2. **Ubicación (`FusedLocationProviderClient`), permisos, privacidad y batería**
   - Solicita `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` **únicamente al tocar el botón** «Obtener ubicación actual (GPS)» (no al abrir la app), mostrando antes un diálogo que explica para qué se utiliza.
   - Funciona correctamente si el usuario **niega el permiso**, elige **ubicación aproximada (`ACCESS_COARSE_LOCATION`)** o tiene el **GPS apagado** (`SettingsClient` / `ResolvableApiException`), permitiendo también elegir el punto en el mapa o ingresar las coordenadas.
   - Detiene las solicitudes de ubicación en `onPause()` para ahorrar batería.

3. **Registro con ubicación y Reglas de Firebase Realtime Database**
   - Al crear o editar un empleado (`Empleado.java` y `EmpleadoRepository.java`), guarda en su nodo de Realtime Database **primero la `latitud`** y **después la `longitud`**.
   - El archivo `database.rules.json` incluye la validación de que `latitud` esté entre `-90` y `90` y `longitud` entre `-180` y `180`.

4. **Mapa de empleados (`MapaEmpleadosActivity` y `EmpleadoDetalleActivity`)**
   - Muestra un marcador por empleado (**título**: nombre completo; **descripción**: puesto).
   - Al tocar la ventana de información (`InfoWindow`) del marcador se abre la **ficha del empleado** (`EmpleadoDetalleActivity`).
   - Incluye el botón **«Mi ubicación y distancia al empleado»** para centrar el mapa en la ubicación actual y calcular la distancia con `Location.distanceBetween()`.

---

## Video de Evidencia (Tarea 3.2)
https://drive.google.com/file/d/1ME37DX8Esm4ssmdRVTVpd752EO2EQv8Z/view?usp=sharing
