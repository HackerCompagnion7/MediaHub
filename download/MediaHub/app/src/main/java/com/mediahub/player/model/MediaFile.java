package com.mediahub.player.model;

/**
 * Modelo de datos para archivos multimedia locales.
 * Representa un archivo de video o audio encontrado en el almacenamiento.
 */
public class MediaFile {

    private String name;
    private String uri;
    private long duration;
    private long size;
    private String type; // "video" o "audio"

    public MediaFile() {
        this.name = "";
        this.uri = "";
        this.duration = 0;
        this.size = 0;
        this.type = "video";
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getUri() { return uri; }
    public void setUri(String uri) { this.uri = uri; }

    public long getDuration() { return duration; }
    public void setDuration(long duration) { this.duration = duration; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    /**
     * Retorna la duracion formateada como "HH:MM:SS" o "MM:SS".
     */
    public String getFormattedDuration() {
        if (duration <= 0) return "--:--";
        long seconds = duration / 1000;
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, secs);
        }
        return String.format("%02d:%02d", minutes, secs);
    }

    /**
     * Retorna el tamano formateado (KB, MB, GB).
     */
    public String getFormattedSize() {
        if (size <= 0) return "";
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0);
        if (size < 1024 * 1024 * 1024) return String.format("%.1f MB", size / (1024.0 * 1024));
        return String.format("%.2f GB", size / (1024.0 * 1024 * 1024));
    }
}
