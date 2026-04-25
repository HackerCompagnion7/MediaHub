package com.example.portscanner.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.portscanner.R;
import com.example.portscanner.model.PortResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador para el RecyclerView que muestra los resultados del escaneo de puertos.
 * Cada item muestra: indicador de color, numero de puerto, servicio detectado y estado.
 */
public class PortResultAdapter extends RecyclerView.Adapter<PortResultAdapter.ViewHolder> {

    private final List<PortResult> results = new ArrayList<>();
    private final Context context;

    public PortResultAdapter(Context context) {
        this.context = context;
    }

    public void addResult(PortResult result) {
        results.add(result);
        notifyItemInserted(results.size() - 1);
    }

    public void clearResults() {
        results.clear();
        notifyDataSetChanged();
    }

    public List<PortResult> getResults() {
        return results;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_port_result, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PortResult result = results.get(position);

        holder.tvPort.setText("Puerto " + result.getPort());
        holder.tvStatus.setText(result.getStatusText());

        // Color del indicador segun estado
        GradientDrawable indicator = (GradientDrawable) holder.statusIndicator.getBackground();
        if (result.isOpen()) {
            int color = ContextCompat.getColor(context, R.color.status_open);
            indicator.setColor(color);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_open));
        } else {
            int color = ContextCompat.getColor(context, R.color.status_closed);
            indicator.setColor(color);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_closed));
        }

        // Servicio detectado
        if (result.isOpen() && result.getService() != null && !result.getService().isEmpty()) {
            holder.tvService.setText(result.getService());
            holder.tvService.setVisibility(View.VISIBLE);
        } else {
            holder.tvService.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return results.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        View statusIndicator;
        TextView tvPort;
        TextView tvStatus;
        TextView tvService;

        ViewHolder(View itemView) {
            super(itemView);
            statusIndicator = itemView.findViewById(R.id.status_indicator);
            tvPort = itemView.findViewById(R.id.tv_port);
            tvStatus = itemView.findViewById(R.id.tv_status);
            tvService = itemView.findViewById(R.id.tv_service);
        }
    }
}
