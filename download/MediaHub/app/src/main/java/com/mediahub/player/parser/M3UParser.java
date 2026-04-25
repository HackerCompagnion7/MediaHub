package com.mediahub.player.parser;

import com.mediahub.player.database.Channel;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Parser de listas M3U estandar y extendido.
 * Soporta atributos tvg-logo, group-title y tvg-name.
 * Extrae nombre del canal, URL del stream, categoria y logo.
 */
public class M3UParser {

    private static final String TAG = "M3UParser";

    /**
     * Parsea el contenido de un archivo M3U y retorna la lista de canales.
     * Soporta formato estandar (#EXTINF:duracion,nombre) y extendido
     * (con tvg-logo, group-title, etc.).
     *
     * @param m3uContent contenido completo del archivo M3U
     * @return lista de canales extraidos, vacia si no se encuentran
     */
    public static List<Channel> parse(String m3uContent) {
        List<Channel> channels = new ArrayList<>();

        if (m3uContent == null || m3uContent.trim().isEmpty()) {
            Log.w(TAG, "Contenido M3U vacio o nulo");
            return channels;
        }

        // Normalizar lineas: manejar \r\n y \n
        String[] lines = m3uContent.replace("\r\n", "\n").replace("\r", "\n").split("\n");

        String currentName = "";
        String currentLogo = "";
        String currentCategory = "";

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();

            // Verificar cabecera
            if (i == 0 && line.startsWith("#EXTM3U")) {
                continue;
            }

            if (line.startsWith("#EXTINF:")) {
                // Reiniciar valores para este canal
                currentName = "";
                currentLogo = "";
                currentCategory = "";

                // Extraer tvg-logo
                currentLogo = extractAttribute(line, "tvg-logo");

                // Extraer group-title
                currentCategory = extractAttribute(line, "group-title");

                // Extraer tvg-name como fallback
                String tvgName = extractAttribute(line, "tvg-name");

                // Extraer nombre del canal (despues de la ultima coma)
                int commaIndex = line.lastIndexOf(',');
                if (commaIndex >= 0 && commaIndex < line.length() - 1) {
                    currentName = line.substring(commaIndex + 1).trim();
                }

                // Si no hay nombre despues de la coma, usar tvg-name
                if (currentName.isEmpty() && !tvgName.isEmpty()) {
                    currentName = tvgName;
                }

            } else if (line.startsWith("#")) {
                // Otras directivas, ignorar
                continue;

            } else if (!line.isEmpty()) {
                // Esta es la URL del stream
                if (!currentName.isEmpty()) {
                    Channel channel = new Channel();
                    channel.setName(currentName);
                    channel.setUrl(line);
                    channel.setCategory(currentCategory);
                    channel.setLogoUrl(currentLogo);
                    channels.add(channel);
                }
                // Limpiar para el siguiente canal
                currentName = "";
                currentLogo = "";
                currentCategory = "";
            }
        }

        Log.i(TAG, "Parseados " + channels.size() + " canales de M3U");
        return channels;
    }

    /**
     * Extrae el valor de un atributo dentro de comillas dobles de una linea.
     * Ejemplo: extractAttribute('#EXTINF:-1 tvg-logo="http://...", "tvg-logo") -> "http://..."
     *
     * @param line       linea del archivo M3U
     * @param attrName   nombre del atributo sin comillas
     * @return valor del atributo, o cadena vacia si no se encuentra
     */
    private static String extractAttribute(String line, String attrName) {
        String searchKey = attrName + "=\"";
        int startIndex = line.indexOf(searchKey);
        if (startIndex < 0) {
            // Intentar con comilla simple
            searchKey = attrName + "='";
            startIndex = line.indexOf(searchKey);
            char quote = '\'';
            if (startIndex < 0) return "";
            int endIndex = line.indexOf(quote, startIndex + searchKey.length());
            if (endIndex < 0) return "";
            return line.substring(startIndex + searchKey.length(), endIndex).trim();
        } else {
            int endIndex = line.indexOf('"', startIndex + searchKey.length());
            if (endIndex < 0) return "";
            return line.substring(startIndex + searchKey.length(), endIndex).trim();
        }
    }
}
