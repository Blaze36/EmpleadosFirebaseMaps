# Empleados Firebase + Google Maps (Módulo 013)

Aplicación Android en **Java** para registrar empleados en **Firebase Realtime Database** y visualizar su ubicación en **Google Maps**.

## Funcionalidades

- **CRUD de empleados** conectado a Firebase Realtime Database.
- **Google Maps SDK for Android** integrado con `secrets-gradle-plugin` (`MAPS_API_KEY` en `local.properties`, no se sube a GitHub).
- **Ubicación con FusedLocationProviderClient**:
  - Solicita `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` solo al tocar el botón de ubicación.
  - Explica el uso del permiso antes de solicitarlo.
  - Funciona si se niega el permiso, se usa ubicación aproximada o el GPS está apagado (permite elegir en mapa o ingresar coordenadas).
  - Detiene actualizaciones en `onPause()` para cuidar batería.
- **Registro con coordenadas**: al guardar, se envían `latitud` y `longitud` (latitud primero, longitud después).
- **Validación en Realtime Database**: `database.rules.json` valida latitud `-90..90` y longitud `-180..180`.
- **Mapa de empleados**:
  - Un marcador por empleado (título: nombre, snippet: puesto).
  - Al tocar el InfoWindow se abre la ficha del empleado.
  - Botón para centrar en la ubicación actual y mostrar distancia al empleado seleccionado.

## Configuración rápida

1. Clona el repositorio y ábrelo en Android Studio.
2. Crea/edita `local.properties` (no se versiona) y agrega:
   ```properties
  MAPS_API_KEY=AIzaSyApyF2iE2Ma5oiFUuBrILKSEs7Orx4xUGk
   ```
3. Coloca tu `google-services.json` en `app/`.
4. En Firebase Realtime Database:
   - Publica las reglas de `database.rules.json`.
   - Importa `datos_ejemplo_realtime_database.json` si deseas datos de prueba.
5. Ejecuta la app en un emulador/dispositivo con Google Play Services.

## Archivos importantes

- `app/src/main/java/com/example/empleados/EmpleadoFormActivity.java` – formulario, permisos y captura de ubicación.
- `app/src/main/java/com/example/empleados/MapaEmpleadosActivity.java` – mapa, marcadores y distancia.
- `app/src/main/java/com/example/empleados/EmpleadoDetalleActivity.java` – ficha del empleado.
- `database.rules.json` – reglas de validación para RTDB.
- `datos_ejemplo_realtime_database.json` – datos de ejemplo con lat/lng.

## Evidencias

- Captura de restricción de clave / evidencias: `evidencias/Evidencias.png`
- Video Tarea 3.2: https://drive.google.com/file/d/1ME37DX8Esm4ssmdRVTVpd752EO2EQv8Z/view?usp=sharing

## Nota

La clave de Google Maps **no está incluida** en el repositorio. Debe configurarse localmente en `local.properties`.
