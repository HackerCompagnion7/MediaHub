package com.mediahub.player;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.mediahub.player.database.AppDatabase;
import com.mediahub.player.databinding.ActivityMainBinding;
import com.mediahub.player.fragments.FragmentIPTV;
import com.mediahub.player.fragments.FragmentLocal;

import java.util.ArrayList;
import java.util.List;

/**
 * Actividad principal que contiene dos tabs: Local e IPTV.
 * Usa TabLayout + ViewPager2 con FragmentStateAdapter.
 * Solicita permisos en tiempo de ejecucion al iniciar.
 */
public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;

    private ActivityMainBinding binding;
    private AppDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        database = AppDatabase.getInstance(this);

        setupViewPager();
        requestPermissionsIfNeeded();
    }

    /**
     * Configura ViewPager2 con TabLayout y los dos fragments.
     */
    private void setupViewPager() {
        ViewPagerAdapter adapter = new ViewPagerAdapter(this);
        binding.viewPager.setAdapter(adapter);

        new TabLayoutMediator(
                binding.tabLayout,
                binding.viewPager,
                (tab, position) -> {
                    switch (position) {
                        case 0:
                            tab.setText(R.string.tab_local);
                            break;
                        case 1:
                            tab.setText(R.string.tab_iptv);
                            break;
                    }
                }
        ).attach();
    }

    /**
     * Solicita permisos de almacenamiento segun la version de Android.
     */
    private void requestPermissionsIfNeeded() {
        List<String> permissionsNeeded = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.READ_MEDIA_VIDEO);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.READ_MEDIA_AUDIO);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
        }

        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    permissionsNeeded.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_clear_channels) {
            showClearChannelsDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Muestra dialogo de confirmacion para eliminar todos los canales.
     */
    private void showClearChannelsDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.menu_clear_channels)
                .setMessage(R.string.channels_clear_confirm)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    database.channelDao().deleteAll();
                    Toast.makeText(this, R.string.channels_cleared, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show();
            }
        }
    }

    /**
     * Adapter para ViewPager2 que gestiona los fragments Local e IPTV.
     */
    private static class ViewPagerAdapter extends FragmentStateAdapter {

        ViewPagerAdapter(@NonNull AppCompatActivity activity) {
            super(activity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new FragmentLocal();
                case 1:
                    return new FragmentIPTV();
                default:
                    return new FragmentLocal();
            }
        }

        @Override
        public int getItemCount() {
            return 2;
        }
    }
}
