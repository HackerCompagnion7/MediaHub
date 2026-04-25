package com.mediahub.player;

import android.content.Context;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.PlaybackException;
import com.google.android.exoplayer2.Player;
import com.mediahub.player.databinding.ActivityPlayerBinding;

/**
 * Actividad de reproduccion que usa ExoPlayer.
 * Recibe la URI del medio (local o stream) mediante Intent extra "URI"
 * y un titulo opcional mediante "TITLE".
 * Incluye controles personalizados de volumen y brillo.
 */
public class PlayerActivity extends AppCompatActivity {

    public static final String EXTRA_URI = "URI";
    public static final String EXTRA_TITLE = "TITLE";

    private ActivityPlayerBinding binding;
    private ExoPlayer player;
    private AudioManager audioManager;
    private int maxVolume;
    private float originalBrightness = -1.0f;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);

        // Guardar brillo original para restaurar al salir
        WindowManager.LayoutParams params = getWindow().getAttributes();
        originalBrightness = params.screenBrightness;

        // Obtener URI y titulo del Intent
        String uriString = getIntent().getStringExtra(EXTRA_URI);
        String title = getIntent().getStringExtra(EXTRA_TITLE);

        if (uriString == null || uriString.isEmpty()) {
            Toast.makeText(this, R.string.file_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Mostrar titulo si existe
        if (title != null && !title.isEmpty()) {
            binding.tvMediaTitle.setText(title);
            binding.tvMediaTitle.setVisibility(android.view.View.VISIBLE);
        }

        setupExoPlayer(uriString);
        setupVolumeSlider();
        setupBrightnessSlider();
    }

    /**
     * Configura ExoPlayer con la URI recibida.
     */
    private void setupExoPlayer(String uriString) {
        player = new ExoPlayer.Builder(this).build();
        binding.playerView.setPlayer(player);

        MediaItem mediaItem = MediaItem.fromUri(Uri.parse(uriString));
        player.setMediaItem(mediaItem);
        player.prepare();
        player.setPlayWhenReady(true);

        // Manejar errores de reproduccion
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                String errorMsg = error.getMessage();
                if (errorMsg == null) errorMsg = "Error desconocido";
                android.util.Log.e("PlayerActivity", "Playback error: " + errorMsg, error);
                Toast.makeText(PlayerActivity.this,
                        getString(R.string.player_error) + ": " + errorMsg,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Configura el slider de volumen (0-100% del sistema).
     */
    private void setupVolumeSlider() {
        int currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
        int percent = (int) ((currentVolume * 100.0) / maxVolume);

        binding.volumeSlider.setMax(100);
        binding.volumeSlider.setProgress(percent);
        binding.tvVolumePercent.setText(percent + "%");

        binding.volumeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    int volume = Math.round((maxVolume * progress) / 100.0f);
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0);
                    binding.tvVolumePercent.setText(progress + "%");
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });
    }

    /**
     * Configura el slider de brillo (0-100% del sistema mediante WindowManager).
     */
    private void setupBrightnessSlider() {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        float current = params.screenBrightness;
        int percent;
        if (current < 0) {
            // -1 significa que usa el brillo del sistema por defecto
            percent = 50;
        } else {
            percent = Math.round(current * 100);
        }

        binding.brightnessSlider.setMax(100);
        binding.brightnessSlider.setProgress(percent);
        binding.tvBrightnessPercent.setText(percent + "%");

        binding.brightnessSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    WindowManager.LayoutParams lp = getWindow().getAttributes();
                    lp.screenBrightness = progress / 100f;
                    getWindow().setAttributes(lp);
                    binding.tvBrightnessPercent.setText(progress + "%");
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (player != null) {
            player.setPlayWhenReady(false);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Liberar player
        if (player != null) {
            player.release();
            player = null;
        }
        // Restaurar brillo original
        try {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.screenBrightness = originalBrightness;
            getWindow().setAttributes(lp);
        } catch (Exception e) {
            // Ignorar si la ventana ya fue destruida
        }
    }

    /**
     * Maneja el boton de volumen del hardware.
     */
    @Override
    public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            int current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
            int newVolume = Math.min(current + 1, maxVolume);
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0);
            int percent = (int) ((newVolume * 100.0) / maxVolume);
            binding.volumeSlider.setProgress(percent);
            return true;
        } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            int current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
            int newVolume = Math.max(current - 1, 0);
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0);
            int percent = (int) ((newVolume * 100.0) / maxVolume);
            binding.volumeSlider.setProgress(percent);
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
