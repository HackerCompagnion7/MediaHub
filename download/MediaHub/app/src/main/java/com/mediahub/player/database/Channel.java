package com.mediahub.player.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Entidad Room que representa un canal IPTV.
 * Persistido en SQLite para mantener los canales entre sesiones.
 */
@Entity(tableName = "channels")
public class Channel {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "name")
    public String name;

    @ColumnInfo(name = "url")
    public String url;

    @ColumnInfo(name = "category")
    public String category;

    @ColumnInfo(name = "logoUrl")
    public String logoUrl;

    public Channel() {
        this.name = "";
        this.url = "";
        this.category = "";
        this.logoUrl = "";
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
}
