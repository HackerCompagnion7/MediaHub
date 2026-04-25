package com.mediahub.player.utils;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;

import com.mediahub.player.model.MediaFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Utilidades para explorar y obtener archivos multimedia del almacenamiento.
 * Usa MediaStore para consultar videos y audios de forma eficiente.
 */
public class FileUtils {

    private static final String TAG = "FileUtils";

    /**
     * Obtiene todos los archivos de video del almacenamiento usando MediaStore.
     *
     * @param contexto contexto de la aplicacion o actividad
     * @return lista de archivos de video encontrados
     */
    public static List<MediaFile> getVideoFiles(Context contexto) {
        List<MediaFile> files = new ArrayList<>();
        String[] projection = {
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE
        };
        String sortOrder = MediaStore.Video.Media.DISPLAY_NAME + " ASC";

        try (Cursor cursor = contexto.getContentResolver().query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection, null, null, sortOrder)) {

            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID);
                int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME);
                int durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION);
                int sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String name = cursor.getString(nameCol);
                    long duration = cursor.getLong(durCol);
                    long size = cursor.getLong(sizeCol);
                    Uri contentUri = ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id);

                    MediaFile file = new MediaFile();
                    file.setName(name);
                    file.setUri(contentUri.toString());
                    file.setDuration(duration);
                    file.setSize(size);
                    file.setType("video");
                    files.add(file);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error al consultar videos: " + e.getMessage(), e);
        }

        Log.i(TAG, "Encontrados " + files.size() + " videos");
        return files;
    }

    /**
     * Obtiene todos los archivos de audio del almacenamiento usando MediaStore.
     *
     * @param contexto contexto de la aplicacion o actividad
     * @return lista de archivos de audio encontrados
     */
    public static List<MediaFile> getAudioFiles(Context contexto) {
        List<MediaFile> files = new ArrayList<>();
        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE
        };
        String sortOrder = MediaStore.Audio.Media.DISPLAY_NAME + " ASC";

        try (Cursor cursor = contexto.getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection, null, null, sortOrder)) {

            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME);
                int durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
                int sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String name = cursor.getString(nameCol);
                    long duration = cursor.getLong(durCol);
                    long size = cursor.getLong(sizeCol);
                    Uri contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);

                    MediaFile file = new MediaFile();
                    file.setName(name);
                    file.setUri(contentUri.toString());
                    file.setDuration(duration);
                    file.setSize(size);
                    file.setType("audio");
                    files.add(file);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error al consultar audios: " + e.getMessage(), e);
        }

        Log.i(TAG, "Encontrados " + files.size() + " audios");
        return files;
    }

    /**
     * Obtiene todos los archivos multimedia (video + audio) combinados.
     *
     * @param contexto contexto de la aplicacion o actividad
     * @return lista de todos los archivos multimedia encontrados
     */
    public static List<MediaFile> getAllMediaFiles(Context contexto) {
        List<MediaFile> allFiles = new ArrayList<>();
        allFiles.addAll(getVideoFiles(contexto));
        allFiles.addAll(getAudioFiles(contexto));
        return allFiles;
    }
}
