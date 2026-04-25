package com.mediahub.player.fragments;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mediahub.player.PlayerActivity;
import com.mediahub.player.R;
import com.mediahub.player.adapters.LocalFileAdapter;
import com.mediahub.player.databinding.FragmentLocalBinding;
import com.mediahub.player.model.MediaFile;
import com.mediahub.player.utils.FileUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment que muestra y reproduce archivos multimedia locales (video y audio).
 * Lista archivos del almacenamiento usando MediaStore y permite explorar
 * archivos manualmente con un file picker (SAF).
 */
public class FragmentLocal extends Fragment {

    private FragmentLocalBinding binding;
    private LocalFileAdapter adapter;
    private final List<MediaFile> mediaFiles = new ArrayList<>();

    private ActivityResultLauncher<Intent> filePickerLauncher;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLocalBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView();
        setupFilePicker();
        setupBrowseButton();
        loadMediaFiles();
    }

    /**
     * Configura el RecyclerView con LinearLayoutManager y el adaptador.
     */
    private void setupRecyclerView() {
        adapter = new LocalFileAdapter(mediaFiles, (mediaFile, position) -> {
            Intent intent = new Intent(requireContext(), PlayerActivity.class);
            intent.putExtra(PlayerActivity.EXTRA_URI, mediaFile.getUri());
            intent.putExtra(PlayerActivity.EXTRA_TITLE, mediaFile.getName());
            startActivity(intent);
        });

        binding.recyclerFiles.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerFiles.setAdapter(adapter);
    }

    /**
     * Registra el launcher para el file picker (Storage Access Framework).
     */
    private void setupFilePicker() {
        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == android.app.Activity.RESULT_OK
                            && result.getData() != null) {
                        Intent data = result.getData();
                        Uri uri = data.getData();

                        if (uri != null) {
                            // Tomar permiso persistente en la URI
                            try {
                                requireContext().getContentResolver()
                                        .takePersistableUriPermission(uri,
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            } catch (Exception ignored) {
                            }

                            // Obtener nombre del archivo
                            String fileName = "Archivo";
                            try (android.database.Cursor cursor = requireContext()
                                    .getContentResolver().query(uri, null, null, null, null)) {
                                if (cursor != null && cursor.moveToFirst()) {
                                    int nameIndex = cursor.getColumnIndex(
                                            android.provider.OpenableColumns.DISPLAY_NAME);
                                    if (nameIndex >= 0) {
                                        fileName = cursor.getString(nameIndex);
                                    }
                                }
                            } catch (Exception ignored) {
                            }

                            // Reproducir el archivo seleccionado
                            Intent intent = new Intent(requireContext(), PlayerActivity.class);
                            intent.putExtra(PlayerActivity.EXTRA_URI, uri.toString());
                            intent.putExtra(PlayerActivity.EXTRA_TITLE, fileName);
                            startActivity(intent);
                        }
                    }
                }
        );
    }

    /**
     * Configura el boton de explorar archivos.
     */
    private void setupBrowseButton() {
        binding.btnBrowse.setOnClickListener(v -> openFilePicker());
    }

    /**
     * Abre el file picker del sistema para seleccionar video o audio.
     */
    private void openFilePicker() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            String[] mimeTypes = {"video/*", "audio/*"};
            intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
            filePickerLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.file_not_found, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Carga los archivos multimedia del almacenamiento usando MediaStore.
     */
    private void loadMediaFiles() {
        if (!hasStoragePermission()) {
            showEmptyState();
            return;
        }

        // Cargar en un hilo de fondo para no bloquear la UI
        new Thread(() -> {
            List<MediaFile> files = FileUtils.getAllMediaFiles(requireContext());

            if (getActivity() != null) {
                requireActivity().runOnUiThread(() -> {
                    mediaFiles.clear();
                    mediaFiles.addAll(files);
                    adapter.notifyDataSetChanged();
                    updateFileCount();
                    updateVisibility();
                });
            }
        }).start();
    }

    /**
     * Verifica si hay permisos de almacenamiento concedidos.
     */
    private boolean hasStoragePermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            boolean video = ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED;
            boolean audio = ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED;
            return video || audio;
        } else {
            return ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
    }

    /**
     * Actualiza el contador de archivos.
     */
    private void updateFileCount() {
        if (mediaFiles.isEmpty()) {
            binding.tvFileCount.setVisibility(View.GONE);
        } else {
            binding.tvFileCount.setVisibility(View.VISIBLE);
            binding.tvFileCount.setText(getString(R.string.files_found, mediaFiles.size()));
        }
    }

    /**
     * Actualiza la visibilidad del RecyclerView y el texto vacio.
     */
    private void updateVisibility() {
        if (mediaFiles.isEmpty()) {
            binding.recyclerFiles.setVisibility(View.GONE);
            binding.tvEmptyFiles.setVisibility(View.VISIBLE);
        } else {
            binding.recyclerFiles.setVisibility(View.VISIBLE);
            binding.tvEmptyFiles.setVisibility(View.GONE);
        }
    }

    /**
     * Muestra el estado vacio sin archivos.
     */
    private void showEmptyState() {
        binding.recyclerFiles.setVisibility(View.GONE);
        binding.tvEmptyFiles.setVisibility(View.VISIBLE);
        binding.tvFileCount.setVisibility(View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
