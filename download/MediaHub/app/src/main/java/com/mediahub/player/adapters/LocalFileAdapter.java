package com.mediahub.player.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mediahub.player.R;
import com.mediahub.player.model.MediaFile;

import java.util.List;

/**
 * Adaptador para el RecyclerView de archivos multimedia locales.
 * Muestra un icono (video/audio), nombre del archivo, duracion y tamano.
 */
public class LocalFileAdapter extends RecyclerView.Adapter<LocalFileAdapter.FileViewHolder> {

    public interface OnFileClickListener {
        void onFileClick(MediaFile file, int position);
    }

    private final List<MediaFile> files;
    private final OnFileClickListener listener;

    public LocalFileAdapter(List<MediaFile> files, OnFileClickListener listener) {
        this.files = files;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_local_file, parent, false);
        return new FileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        MediaFile file = files.get(position);

        holder.tvFileName.setText(file.getName());

        // Construir info: duracion + tamano
        StringBuilder info = new StringBuilder();
        if (file.getDuration() > 0) {
            info.append(file.getFormattedDuration());
        }
        if (file.getSize() > 0) {
            if (info.length() > 0) info.append(" | ");
            info.append(file.getFormattedSize());
        }
        if (file.getType().equals("audio")) {
            info.insert(0, "Audio ");
        }
        holder.tvFileInfo.setText(info.toString());

        // Icono segun tipo
        if ("audio".equals(file.getType())) {
            holder.ivFileIcon.setImageResource(R.drawable.ic_audio);
        } else {
            holder.ivFileIcon.setImageResource(R.drawable.ic_video);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onFileClick(file, holder.getAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return files != null ? files.size() : 0;
    }

    static class FileViewHolder extends RecyclerView.ViewHolder {

        ImageView ivFileIcon;
        TextView tvFileName;
        TextView tvFileInfo;

        FileViewHolder(@NonNull View itemView) {
            super(itemView);
            ivFileIcon = itemView.findViewById(R.id.iv_file_icon);
            tvFileName = itemView.findViewById(R.id.tv_file_name);
            tvFileInfo = itemView.findViewById(R.id.tv_file_info);
        }
    }
}
