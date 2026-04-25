package com.mediahub.player.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.mediahub.player.R;
import com.mediahub.player.database.Channel;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador para el RecyclerView de canales IPTV.
 * Muestra el logo del canal (cargado con Glide) y el nombre.
 * Usa un GridLayout de 2 columnas.
 */
public class ChannelAdapter extends RecyclerView.Adapter<ChannelAdapter.ChannelViewHolder> {

    public interface OnChannelClickListener {
        void onChannelClick(Channel channel, int position);
    }

    private final List<Channel> channels = new ArrayList<>();
    private final OnChannelClickListener listener;
    private final Context context;

    public ChannelAdapter(List<Channel> channels, OnChannelClickListener listener) {
        this.context = listener instanceof android.view.View
                ? ((android.view.View) listener).getContext()
                : null;
        this.channels.addAll(channels);
        this.listener = listener;
    }

    /**
     * Reemplaza la lista de canales y notifica al RecyclerView.
     */
    public void setChannels(List<Channel> newChannels) {
        this.channels.clear();
        this.channels.addAll(newChannels);
    }

    @NonNull
    @Override
    public ChannelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_channel, parent, false);
        return new ChannelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChannelViewHolder holder, int position) {
        Channel channel = channels.get(position);

        holder.tvChannelName.setText(channel.getName());

        // Cargar logo con Glide, con placeholder y fallback
        if (channel.getLogoUrl() != null && !channel.getLogoUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(channel.getLogoUrl())
                    .placeholder(R.drawable.ic_video)
                    .error(R.drawable.ic_video)
                    .centerCrop()
                    .into(holder.ivChannelLogo);
        } else {
            holder.ivChannelLogo.setImageResource(R.drawable.ic_video);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onChannelClick(channel, holder.getAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return channels.size();
    }

    static class ChannelViewHolder extends RecyclerView.ViewHolder {

        ImageView ivChannelLogo;
        TextView tvChannelName;

        ChannelViewHolder(@NonNull View itemView) {
            super(itemView);
            ivChannelLogo = itemView.findViewById(R.id.iv_channel_logo);
            tvChannelName = itemView.findViewById(R.id.tv_channel_name);
        }
    }
}
