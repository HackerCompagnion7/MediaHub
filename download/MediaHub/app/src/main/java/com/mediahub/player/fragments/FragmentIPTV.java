package com.mediahub.player.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.mediahub.player.PlayerActivity;
import com.mediahub.player.R;
import com.mediahub.player.adapters.ChannelAdapter;
import com.mediahub.player.database.AppDatabase;
import com.mediahub.player.database.Channel;
import com.mediahub.player.databinding.FragmentIptvBinding;
import com.mediahub.player.parser.M3UParser;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Fragment IPTV: importa listas M3U, muestra canales en grid de 2 columnas,
 * filtra por nombre con TextWatcher en tiempo real y reproduce canales al hacer clic.
 */
public class FragmentIPTV extends Fragment {

    private static final String TAG = "FragmentIPTV";

    private FragmentIptvBinding binding;
    private ChannelAdapter adapter;
    private AppDatabase database;
    private final List<Channel> allChannels = new ArrayList<>();
    private ExecutorService executorService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentIptvBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        database = AppDatabase.getInstance(requireContext());
        executorService = Executors.newSingleThreadExecutor();

        setupRecyclerView();
        setupSearchFilter();
        setupImportButton();
        loadChannelsFromDatabase();
    }

    /**
     * Configura el RecyclerView con GridLayoutManager de 2 columnas.
     */
    private void setupRecyclerView() {
        adapter = new ChannelAdapter(allChannels, (channel, position) -> {
            Intent intent = new Intent(requireContext(), PlayerActivity.class);
            intent.putExtra(PlayerActivity.EXTRA_URI, channel.getUrl());
            intent.putExtra(PlayerActivity.EXTRA_TITLE, channel.getName());
            startActivity(intent);
        });

        GridLayoutManager layoutManager = new GridLayoutManager(requireContext(), 2);
        binding.recyclerChannels.setLayoutManager(layoutManager);
        binding.recyclerChannels.setAdapter(adapter);
    }

    /**
     * Configura el TextWatcher para filtro de busqueda en tiempo real.
     * Filtra la lista del adapter y hace notifyDataSetChanged.
     */
    private void setupSearchFilter() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterChannels(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    /**
     * Filtra los canales por nombre segun la consulta de busqueda.
     * Actualiza la lista del adapter y notifica los cambios.
     */
    private void filterChannels(String query) {
        List<Channel> filtered;
        if (query == null || query.trim().isEmpty()) {
            filtered = new ArrayList<>(allChannels);
        } else {
            filtered = new ArrayList<>();
            String lowerQuery = query.toLowerCase().trim();
            for (Channel channel : allChannels) {
                if (channel.getName().toLowerCase().contains(lowerQuery)) {
                    filtered.add(channel);
                }
            }
        }
        adapter.setChannels(filtered);
        adapter.notifyDataSetChanged();
        updateVisibility(filtered);
    }

    /**
     * Configura el boton de importar lista M3U.
     */
    private void setupImportButton() {
        binding.btnImport.setOnClickListener(v -> {
            String url = binding.etM3uUrl.getText().toString().trim();
            if (url.isEmpty()) {
                binding.tilM3uUrl.setError("Ingresa una URL");
                return;
            }
            binding.tilM3uUrl.setError(null);
            importM3U(url);
        });
    }

    /**
     * Carga los canales guardados en la base de datos al iniciar.
     */
    private void loadChannelsFromDatabase() {
        executorService.execute(() -> {
            try {
                List<Channel> channels = database.channelDao().getAllChannels();
                if (getActivity() != null) {
                    requireActivity().runOnUiThread(() -> {
                        allChannels.clear();
                        allChannels.addAll(channels);
                        adapter.setChannels(allChannels);
                        adapter.notifyDataSetChanged();
                        updateVisibility(allChannels);
                        updateChannelCount();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error cargando canales: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Descarga y parsea la lista M3U desde la URL indicada.
     * Ejecuta la descarga en un hilo de fondo y actualiza la UI en el hilo principal.
     */
    private void importM3U(String m3uUrl) {
        binding.progressImport.setVisibility(View.VISIBLE);
        binding.btnImport.setEnabled(false);

        executorService.execute(() -> {
            String content = downloadM3U(m3uUrl);

            if (getActivity() == null) return;

            if (content == null || content.isEmpty()) {
                requireActivity().runOnUiThread(() -> {
                    binding.progressImport.setVisibility(View.GONE);
                    binding.btnImport.setEnabled(true);
                    Toast.makeText(requireContext(), R.string.download_error,
                            Toast.LENGTH_LONG).show();
                });
                return;
            }

            List<Channel> parsedChannels = M3UParser.parse(content);

            requireActivity().runOnUiThread(() -> {
                binding.progressImport.setVisibility(View.GONE);
                binding.btnImport.setEnabled(true);

                if (parsedChannels.isEmpty()) {
                    Toast.makeText(requireContext(), R.string.import_error,
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                // Guardar en base de datos en segundo plano
                executorService.execute(() -> {
                    try {
                        database.channelDao().deleteAll();
                        database.channelDao().insertAll(parsedChannels);
                        Log.i(TAG, "Guardados " + parsedChannels.size() + " canales en DB");
                    } catch (Exception e) {
                        Log.e(TAG, "Error guardando canales: " + e.getMessage(), e);
                    }
                });

                // Actualizar UI
                allChannels.clear();
                allChannels.addAll(parsedChannels);
                binding.etSearch.setText("");
                adapter.setChannels(allChannels);
                adapter.notifyDataSetChanged();
                updateVisibility(allChannels);
                updateChannelCount();

                Toast.makeText(requireContext(),
                        getString(R.string.import_success, parsedChannels.size()),
                        Toast.LENGTH_LONG).show();
            });
        });
    }

    /**
     * Descarga el contenido de una URL M3U usando HttpURLConnection.
     *
     * @param urlString URL del archivo M3U
     * @return contenido del archivo, o null si hay error
     */
    private String downloadM3U(String urlString) {
        HttpURLConnection connection = null;
        InputStream inputStream = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("User-Agent", "MediaHub/1.0");

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "Error HTTP descargando M3U: " + responseCode);
                return null;
            }

            inputStream = connection.getInputStream();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            reader.close();
            return content.toString();

        } catch (Exception e) {
            Log.e(TAG, "Error descargando M3U: " + e.getMessage(), e);
            return null;
        } finally {
            if (inputStream != null) {
                try { inputStream.close(); } catch (Exception ignored) { }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Actualiza el contador de canales.
     */
    private void updateChannelCount() {
        if (allChannels.isEmpty()) {
            binding.tvChannelCount.setVisibility(View.GONE);
        } else {
            binding.tvChannelCount.setVisibility(View.VISIBLE);
            binding.tvChannelCount.setText(getString(R.string.channels_loaded, allChannels.size()));
        }
    }

    /**
     * Actualiza la visibilidad del RecyclerView y el texto vacio.
     */
    private void updateVisibility(List<Channel> channels) {
        if (channels.isEmpty()) {
            binding.recyclerChannels.setVisibility(View.GONE);
            binding.tvEmptyChannels.setVisibility(View.VISIBLE);
        } else {
            binding.recyclerChannels.setVisibility(View.VISIBLE);
            binding.tvEmptyChannels.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (executorService != null) {
            executorService.shutdownNow();
        }
        binding = null;
    }
}
