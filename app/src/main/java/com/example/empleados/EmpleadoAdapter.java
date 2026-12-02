package com.example.empleados;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EmpleadoAdapter extends RecyclerView.Adapter<EmpleadoAdapter.ViewHolder> {

    public interface OnEmpleadoClickListener {
        void onEmpleadoClick(Empleado empleado);
    }

    private final List<Empleado> empleados = new ArrayList<>();
    private final OnEmpleadoClickListener listener;

    public EmpleadoAdapter(OnEmpleadoClickListener listener) {
        this.listener = listener;
    }

    public void setEmpleados(List<Empleado> nuevos) {
        empleados.clear();
        empleados.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_empleado, parent, false);
        return new ViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Empleado empleado = empleados.get(position);
        holder.tvNombre.setText(empleado.nombreCompleto());
        holder.tvPuesto.setText(holder.itemView.getContext().getString(R.string.formato_puesto,
                texto(empleado.getPuesto()), texto(empleado.getDepartamento())));
        holder.tvContacto.setText(holder.itemView.getContext().getString(R.string.formato_contacto,
                texto(empleado.getCorreo()), texto(empleado.getTelefono())));
        if (holder.tvCoordenadas != null) {
            holder.tvCoordenadas.setText(String.format(Locale.US,
                    "Lat: %.5f · Lng: %.5f", empleado.getLatitud(), empleado.getLongitud()));
        }
        holder.itemView.setOnClickListener(v -> listener.onEmpleadoClick(empleado));
    }

    @Override
    public int getItemCount() {
        return empleados.size();
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvNombre;
        final TextView tvPuesto;
        final TextView tvContacto;
        final TextView tvCoordenadas;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombre);
            tvPuesto = itemView.findViewById(R.id.tvPuesto);
            tvContacto = itemView.findViewById(R.id.tvContacto);
            tvCoordenadas = itemView.findViewById(R.id.tvCoordenadas);
        }
    }
}
