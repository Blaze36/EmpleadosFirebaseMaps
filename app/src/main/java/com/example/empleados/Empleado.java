package com.example.empleados;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

public class Empleado implements Serializable {

    private String id;
    private String nombre;
    private String apellido;
    private String puesto;
    private String departamento;
    private String correo;
    private String telefono;
    private double salario;
    private String fechaIngreso;
    private double latitud;
    private double longitud;

    public Empleado() {
    }

    public Empleado(String nombre, String apellido, String puesto, String departamento,
                    String correo, String telefono, double salario, String fechaIngreso,
                    double latitud, double longitud) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.puesto = puesto;
        this.departamento = departamento;
        this.correo = correo;
        this.telefono = telefono;
        this.salario = salario;
        this.fechaIngreso = fechaIngreso;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public String nombreCompleto() {
        String nombreTexto = nombre == null ? "" : nombre;
        String apellidoTexto = apellido == null ? "" : apellido;
        return (nombreTexto + " " + apellidoTexto).trim();
    }

    /**
     * Convierte el empleado a un mapa ordenado para Realtime Database,
     * guardando primero la latitud (-90 a 90) y después la longitud (-180 a 180).
     */
    public Map<String, Object> toMap() {
        Map<String, Object> campos = new LinkedHashMap<>();
        campos.put("id", id);
        campos.put("nombre", nombre);
        campos.put("apellido", apellido);
        campos.put("puesto", puesto);
        campos.put("departamento", departamento);
        campos.put("correo", correo);
        campos.put("telefono", telefono);
        campos.put("salario", salario);
        campos.put("fechaIngreso", fechaIngreso);
        // Requerimiento 3: primero la latitud, después la longitud
        campos.put("latitud", latitud);
        campos.put("longitud", longitud);
        return campos;
    }

    public static boolean coordenadasValidas(double lat, double lng) {
        return !Double.isNaN(lat) && !Double.isNaN(lng)
                && lat >= -90.0 && lat <= 90.0
                && lng >= -180.0 && lng <= 180.0;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getPuesto() {
        return puesto;
    }

    public void setPuesto(String puesto) {
        this.puesto = puesto;
    }

    public String getDepartamento() {
        return departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public double getSalario() {
        return salario;
    }

    public void setSalario(double salario) {
        this.salario = salario;
    }

    public String getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(String fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public double getLatitud() {
        return latitud;
    }

    public void setLatitud(double latitud) {
        this.latitud = latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public void setLongitud(double longitud) {
        this.longitud = longitud;
    }
}
