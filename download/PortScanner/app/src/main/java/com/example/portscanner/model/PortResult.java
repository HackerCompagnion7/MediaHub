package com.example.portscanner.model;

/**
 * Modelo de datos que representa el resultado del escaneo de un puerto individual.
 * Contiene el numero de puerto, su estado (abierto/cerrado/filtrado),
 * y opcionalmente el nombre del servicio detectado y el banner.
 */
public class PortResult {

    public static final int STATUS_OPEN = 0;
    public static final int STATUS_CLOSED = 1;
    public static final int STATUS_FILTERED = 2;

    private final int port;
    private int status;
    private String service;
    private String banner;

    public PortResult(int port) {
        this.port = port;
        this.status = STATUS_CLOSED;
        this.service = "";
        this.banner = "";
    }

    public int getPort() {
        return port;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service != null ? service : "";
    }

    public String getBanner() {
        return banner;
    }

    public void setBanner(String banner) {
        this.banner = banner != null ? banner : "";
    }

    public boolean isOpen() {
        return status == STATUS_OPEN;
    }

    public String getStatusText() {
        switch (status) {
            case STATUS_OPEN:
                return "ABIERTO";
            case STATUS_FILTERED:
                return "FILTRADO";
            default:
                return "CERRADO";
        }
    }
}
