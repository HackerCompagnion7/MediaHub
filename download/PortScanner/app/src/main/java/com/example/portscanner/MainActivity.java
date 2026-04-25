package com.example.portscanner;

import android.Manifest;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.portscanner.adapter.PortResultAdapter;
import com.example.portscanner.model.PortResult;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Actividad principal de PortScanner.
 * Permite configurar IP, rango de puertos, timeout y hilos concurrentes.
 * Ejecuta el escaneo TCP Connect usando ExecutorService y muestra resultados
 * en tiempo real en un RecyclerView. Soporta deteccion de servicio (banner grabbing)
 * y exportacion de resultados a archivo de texto.
 */
public class MainActivity extends AppCompatActivity {

    // Vistas de configuracion
    private TextInputEditText etIp;
    private TextInputEditText etPortStart;
    private TextInputEditText etPortEnd;
    private TextInputEditText etTimeout;
    private TextInputEditText etThreads;
    private TextInputLayout tilPortStart;
    private TextInputLayout tilPortEnd;
    private TextInputLayout tilTimeout;
    private TextInputLayout tilThreads;
    private TextInputLayout tilIp;
    private SwitchMaterial switchServiceDetection;
    private MaterialButton btnStart;
    private MaterialButton btnLocalIp;
    private MaterialButton btnExport;

    // Vistas de resultado
    private LinearLayout progressContainer;
    private ProgressBar progressBar;
    private TextView tvProgressText;
    private TextView tvSummary;
    private TextView tvEmpty;
    private RecyclerView recyclerResults;

    // Adaptador y datos
    private PortResultAdapter adapter;

    // Estado del escaneo
    private final AtomicBoolean isScanning = new AtomicBoolean(false);
    private ExecutorService scanExecutor;
    private int totalPorts = 0;
    private final AtomicInteger scannedPorts = new AtomicInteger(0);
    private final AtomicInteger openPorts = new AtomicInteger(0);

    // Mapa de puertos comunes para deteccion de servicio
    private static final String[][] COMMON_PORTS = {
            {"21", "FTP"}, {"22", "SSH"}, {"23", "Telnet"},
            {"25", "SMTP"}, {"53", "DNS"}, {"80", "HTTP"},
            {"110", "POP3"}, {"143", "IMAP"}, {"443", "HTTPS"},
            {"445", "SMB"}, {"993", "IMAPS"}, {"995", "POP3S"},
            {"1433", "MSSQL"}, {"1521", "Oracle DB"}, {"3306", "MySQL"},
            {"3389", "RDP"}, {"5432", "PostgreSQL"}, {"5900", "VNC"},
            {"6379", "Redis"}, {"8080", "HTTP-Alt"}, {"8443", "HTTPS-Alt"},
            {"27017", "MongoDB"}, {"11211", "Memcached"}
    };

    // Permisos
    private static final int REQUEST_WRITE_STORAGE = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        initViews();
        initRecyclerView();
        setupListeners();
    }

    /**
     * Inicializa todas las referencias a vistas desde el layout.
     */
    private void initViews() {
        etIp = findViewById(R.id.et_ip);
        etPortStart = findViewById(R.id.et_port_start);
        etPortEnd = findViewById(R.id.et_port_end);
        etTimeout = findViewById(R.id.et_timeout);
        etThreads = findViewById(R.id.et_threads);
        tilIp = findViewById(R.id.til_ip);
        tilPortStart = findViewById(R.id.til_port_start);
        tilPortEnd = findViewById(R.id.til_port_end);
        tilTimeout = findViewById(R.id.til_timeout);
        tilThreads = findViewById(R.id.til_threads);
        switchServiceDetection = findViewById(R.id.switch_service_detection);
        btnStart = findViewById(R.id.btn_start);
        btnLocalIp = findViewById(R.id.btn_local_ip);
        btnExport = findViewById(R.id.btn_export);
        progressContainer = findViewById(R.id.progress_container);
        progressBar = findViewById(R.id.progress_bar);
        tvProgressText = findViewById(R.id.tv_progress_text);
        tvSummary = findViewById(R.id.tv_summary);
        tvEmpty = findViewById(R.id.tv_empty);
        recyclerResults = findViewById(R.id.recycler_results);
    }

    /**
     * Configura el RecyclerView con LinearLayoutManager y el adaptador.
     */
    private void initRecyclerView() {
        adapter = new PortResultAdapter(this);
        recyclerResults.setLayoutManager(new LinearLayoutManager(this));
        recyclerResults.setAdapter(adapter);
    }

    /**
     * Registra los listeners de click para los botones.
     */
    private void setupListeners() {
        btnStart.setOnClickListener(v -> {
            if (isScanning.get()) {
                stopScan();
            } else {
                startScan();
            }
        });

        btnLocalIp.setOnClickListener(v -> {
            String localIp = getLocalIpAddress();
            if (localIp != null) {
                etIp.setText(localIp);
                Toast.makeText(this, "IP local: " + localIp, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "No se pudo obtener la IP local", Toast.LENGTH_SHORT).show();
            }
        });

        btnExport.setOnClickListener(v -> exportResults());
    }

    /**
     * Obtiene la IP local del dispositivo Wi-Fi.
     */
    private String getLocalIpAddress() {
        try {
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null) {
                int ip = wifiManager.getConnectionInfo().getIpAddress();
                return Formatter.formatIpAddress(ip);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Valida todos los campos de entrada antes de iniciar el escaneo.
     * @return true si todos los campos son validos, false de lo contrario.
     */
    private boolean validateInputs() {
        boolean valid = true;

        // Limpiar errores previos
        tilIp.setError(null);
        tilPortStart.setError(null);
        tilPortEnd.setError(null);
        tilTimeout.setError(null);
        tilThreads.setError(null);

        String ip = etIp.getText().toString().trim();
        if (TextUtils.isEmpty(ip) || !isValidIp(ip)) {
            tilIp.setError(getString(R.string.error_invalid_ip));
            valid = false;
        }

        int portStart, portEnd;
        try {
            portStart = Integer.parseInt(etPortStart.getText().toString().trim());
            if (portStart < 1 || portStart > 65535) {
                tilPortStart.setError(getString(R.string.error_invalid_port));
                valid = false;
                portStart = -1;
            }
        } catch (NumberFormatException e) {
            tilPortStart.setError(getString(R.string.error_invalid_port));
            valid = false;
            portStart = -1;
        }

        try {
            portEnd = Integer.parseInt(etPortEnd.getText().toString().trim());
            if (portEnd < 1 || portEnd > 65535) {
                tilPortEnd.setError(getString(R.string.error_invalid_port));
                valid = false;
                portEnd = -1;
            }
        } catch (NumberFormatException e) {
            tilPortEnd.setError(getString(R.string.error_invalid_port));
            valid = false;
            portEnd = -1;
        }

        if (valid && portStart > portEnd) {
            tilPortEnd.setError(getString(R.string.error_port_range));
            valid = false;
        }

        try {
            int timeout = Integer.parseInt(etTimeout.getText().toString().trim());
            if (timeout < 1) {
                tilTimeout.setError(getString(R.string.error_invalid_timeout));
                valid = false;
            }
        } catch (NumberFormatException e) {
            tilTimeout.setError(getString(R.string.error_invalid_timeout));
            valid = false;
        }

        try {
            int threads = Integer.parseInt(etThreads.getText().toString().trim());
            if (threads < 1 || threads > 200) {
                tilThreads.setError(getString(R.string.error_invalid_threads));
                valid = false;
            }
        } catch (NumberFormatException e) {
            tilThreads.setError(getString(R.string.error_invalid_threads));
            valid = false;
        }

        return valid;
    }

    /**
     * Valida el formato de una direccion IPv4.
     */
    private boolean isValidIp(String ip) {
        if (ip == null || ip.isEmpty()) return false;
        String[] parts = ip.split("\\.");
        if (parts.length != 4) return false;
        try {
            for (String part : parts) {
                int num = Integer.parseInt(part);
                if (num < 0 || num > 255) return false;
                // Rechazar leading zeros (ej. "01" o "001")
                if (part.length() > 1 && part.startsWith("0")) return false;
            }
        } catch (NumberFormatException e) {
            return false;
        }
        return true;
    }

    /**
     * Inicia el escaneo de puertos. Valida inputs, limpia resultados previos,
     * y lanza el ExecutorService con los hilos configurados.
     */
    private void startScan() {
        if (!validateInputs()) return;

        // Ocultar teclado
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }

        String targetIp = etIp.getText().toString().trim();
        int portStart = Integer.parseInt(etPortStart.getText().toString().trim());
        int portEnd = Integer.parseInt(etPortEnd.getText().toString().trim());
        int timeout = Integer.parseInt(etTimeout.getText().toString().trim());
        int threadCount = Integer.parseInt(etThreads.getText().toString().trim());
        boolean detectService = switchServiceDetection.isChecked();

        totalPorts = portEnd - portStart + 1;
        scannedPorts.set(0);
        openPorts.set(0);

        // Actualizar UI para estado de escaneo
        isScanning.set(true);
        btnStart.setText(R.string.btn_stop);
        btnStart.setIcon(null);
        progressContainer.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        tvSummary.setVisibility(View.GONE);
        btnExport.setVisibility(View.GONE);
        progressBar.setProgress(0);
        tvProgressText.setText(getString(R.string.progress_scanning, 0));
        adapter.clearResults();

        // Deshabilitar campos durante el escaneo
        setInputsEnabled(false);

        // Crear pool de hilos
        scanExecutor = Executors.newFixedThreadPool(threadCount);

        // Latch para saber cuando terminan todos los puertos
        CountDownLatch latch = new CountDownLatch(totalPorts);

        // Escanear cada puerto en el rango
        for (int port = portStart; port <= portEnd; port++) {
            final int currentPort = port;
            scanExecutor.execute(() -> {
                try {
                    PortResult result = scanPort(targetIp, currentPort, timeout, detectService);

                    if (!isScanning.get()) {
                        latch.countDown();
                        return;
                    }

                    // Actualizar UI en el hilo principal
                    runOnUiThread(() -> {
                        if (!isScanning.get()) return;
                        adapter.addResult(result);

                        if (result.isOpen()) {
                            openPorts.incrementAndGet();
                        }

                        int scanned = scannedPorts.incrementAndGet();
                        int progress = (int) ((scanned * 100.0) / totalPorts);
                        progressBar.setProgress(progress);
                        tvProgressText.setText(getString(R.string.progress_scanning, progress));
                    });
                } catch (Exception e) {
                    // Ignorar excepciones individuales
                } finally {
                    latch.countDown();
                }
            });
        }

        // Hilo para esperar a que termine todo el escaneo
        new Thread(() -> {
            try {
                latch.await(30, TimeUnit.MINUTES);
                if (isScanning.get()) {
                    runOnUiThread(this::onScanComplete);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    /**
     * Escanea un puerto individual usando TCP Connect.
     * Si detectService es true, intenta leer el banner del servicio.
     */
    private PortResult scanPort(String ip, int port, int timeout, boolean detectService) {
        PortResult result = new PortResult(port);
        Socket socket = null;

        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(ip, port), timeout);
            result.setStatus(PortResult.STATUS_OPEN);

            if (detectService) {
                String serviceName = getServiceName(port);
                String banner = readBanner(socket, port);
                result.setService(serviceName);
                if (banner != null && !banner.isEmpty()) {
                    result.setService(serviceName + " - " + banner);
                }
            } else {
                result.setService(getServiceName(port));
            }
        } catch (IOException e) {
            result.setStatus(PortResult.STATUS_CLOSED);
        } finally {
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }

        return result;
    }

    /**
     * Intenta leer el banner de un servicio conectado al puerto abierto.
     * Se esperan datos durante un tiempo limitado.
     */
    private String readBanner(Socket socket, int port) {
        // Solo intentar leer banner en puertos comunes con servicio de texto
        if (!isTextServicePort(port)) return "";

        try {
            socket.setSoTimeout(1000); // 1 segundo para leer banner
            InputStream is = socket.getInputStream();
            // Pequeno retraso para que el servidor envie su banner
            Thread.sleep(100);

            byte[] buffer = new byte[512];
            int bytesRead = is.read(buffer);
            if (bytesRead > 0) {
                String banner = new String(buffer, 0, bytesRead, "UTF-8").trim();
                // Truncar banner largo
                if (banner.length() > 60) {
                    banner = banner.substring(0, 57) + "...";
                }
                // Limpiar caracteres de control
                banner = banner.replaceAll("[\\x00-\\x09\\x0B\\x0C\\x0E-\\x1F]", "");
                return banner;
            }
        } catch (Exception e) {
            // No se pudo leer banner, no es un error critico
        }
        return "";
    }

    /**
     * Determina si un puerto es un servicio de texto comun del que se puede leer un banner.
     */
    private boolean isTextServicePort(int port) {
        return port == 21 || port == 22 || port == 23 || port == 25
                || port == 53 || port == 110 || port == 143
                || port == 80 || port == 443 || port == 8080
                || port == 3306 || port == 5432 || port == 6379
                || port == 27017 || port == 11211;
    }

    /**
     * Obtiene el nombre del servicio conocido para un puerto dado.
     */
    private String getServiceName(int port) {
        String portStr = String.valueOf(port);
        for (String[] entry : COMMON_PORTS) {
            if (entry[0].equals(portStr)) {
                return entry[1];
            }
        }
        return "";
    }

    /**
     * Detiene el escaneo en curso.
     */
    private void stopScan() {
        isScanning.set(false);
        if (scanExecutor != null) {
            scanExecutor.shutdownNow();
            try {
                if (!scanExecutor.awaitTermination(2, TimeUnit.SECONDS)) {
                    scanExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                scanExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        btnStart.setText(R.string.btn_start);
        setInputsEnabled(true);
        tvProgressText.setText(R.string.scan_stopped);

        if (adapter.getResults().isEmpty()) {
            progressContainer.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            showSummary();
        }

        Toast.makeText(this, R.string.scan_stopped, Toast.LENGTH_SHORT).show();
    }

    /**
     * Se ejecuta cuando el escaneo se completa (todos los puertos procesados).
     */
    private void onScanComplete() {
        isScanning.set(false);
        if (scanExecutor != null) {
            scanExecutor.shutdown();
        }

        btnStart.setText(R.string.btn_start);
        setInputsEnabled(true);
        tvProgressText.setText(R.string.progress_done);
        progressBar.setProgress(100);

        showSummary();

        if (!adapter.getResults().isEmpty()) {
            btnExport.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Muestra el resumen del escaneo (total de puertos escaneados y abiertos).
     */
    private void showSummary() {
        int total = adapter.getResults().size();
        int opened = openPorts.get();
        tvSummary.setVisibility(View.VISIBLE);
        tvSummary.setText(String.format(Locale.getDefault(),
                "Escaneado: %d puertos | Abiertos: %d | Cerrados: %d",
                total, opened, total - opened));
    }

    /**
     * Habilita o deshabilita los campos de entrada segun el estado del escaneo.
     */
    private void setInputsEnabled(boolean enabled) {
        etIp.setEnabled(enabled);
        etPortStart.setEnabled(enabled);
        etPortEnd.setEnabled(enabled);
        etTimeout.setEnabled(enabled);
        etThreads.setEnabled(enabled);
        switchServiceDetection.setEnabled(enabled);
        btnLocalIp.setEnabled(enabled);
    }

    /**
     * Exporta los resultados del escaneo a un archivo de texto en Downloads.
     */
    private void exportResults() {
        if (adapter.getResults().isEmpty()) {
            Toast.makeText(this, "No hay resultados para exportar", Toast.LENGTH_SHORT).show();
            return;
        }

        // Verificar permisos de escritura en Android 10+
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        REQUEST_WRITE_STORAGE);
                return;
            }
        }

        exportToFile();
    }

    /**
     * Escribe los resultados al archivo de texto.
     */
    private void exportToFile() {
        try {
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                    .format(Calendar.getInstance().getTime());

            String fileName = "portscan_" + timestamp + ".txt";

            // Usar directorio Downloads para Android 10+
            java.io.File downloadsDir;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                downloadsDir = new java.io.File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                        "PortScanner");
            } else {
                downloadsDir = new java.io.File(
                        Environment.getExternalStorageDirectory(), "PortScanner");
            }

            if (!downloadsDir.exists()) {
                boolean created = downloadsDir.mkdirs();
                if (!created) {
                    Toast.makeText(this, R.string.export_fail, Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            java.io.File file = new java.io.File(downloadsDir, fileName);
            java.io.FileWriter writer = new java.io.FileWriter(file);

            // Escribir cabecera
            writer.write("=========================================\n");
            writer.write("  PortScanner - Resultados del escaneo\n");
            writer.write("=========================================\n");
            writer.write("Fecha: " + new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                    .format(Calendar.getInstance().getTime()) + "\n");
            writer.write("IP objetivo: " + etIp.getText().toString().trim() + "\n");
            writer.write("Rango: " + etPortStart.getText().toString().trim() + " - "
                    + etPortEnd.getText().toString().trim() + "\n");
            writer.write("Timeout: " + etTimeout.getText().toString().trim() + " ms\n");
            writer.write("Hilos: " + etThreads.getText().toString().trim() + "\n");
            writer.write("Deteccion de servicio: "
                    + (switchServiceDetection.isChecked() ? "Si" : "No") + "\n");
            writer.write("=========================================\n\n");

            // Escribir resultados abiertos primero
            List<PortResult> openResults = new ArrayList<>();
            List<PortResult> closedResults = new ArrayList<>();
            for (PortResult r : adapter.getResults()) {
                if (r.isOpen()) {
                    openResults.add(r);
                } else {
                    closedResults.add(r);
                }
            }

            writer.write("--- Puertos Abiertos (" + openResults.size() + ") ---\n");
            for (PortResult r : openResults) {
                writer.write(String.format("  Puerto %-6d [ABIERTO]", r.getPort()));
                if (r.getService() != null && !r.getService().isEmpty()) {
                    writer.write(" -> " + r.getService());
                }
                writer.write("\n");
            }

            writer.write("\n--- Puertos Cerrados (" + closedResults.size() + ") ---\n");
            for (PortResult r : closedResults) {
                writer.write("  Puerto " + r.getPort() + " [CERRADO]\n");
            }

            writer.write("\n=========================================\n");
            writer.write("Total escaneados: " + adapter.getResults().size() + "\n");
            writer.write("Abiertos: " + openResults.size() + "\n");
            writer.write("Cerrados: " + closedResults.size() + "\n");
            writer.write("=========================================\n");

            writer.flush();
            writer.close();

            Toast.makeText(this, getString(R.string.export_success, file.getAbsolutePath()),
                    Toast.LENGTH_LONG).show();

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, R.string.export_fail, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_WRITE_STORAGE) {
            if (grantResults.length > 0 && grantResults[0]
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                exportToFile();
            } else {
                Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (scanExecutor != null) {
            scanExecutor.shutdownNow();
        }
    }
}
