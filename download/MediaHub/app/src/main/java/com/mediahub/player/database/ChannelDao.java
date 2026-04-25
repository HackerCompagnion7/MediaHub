package com.mediahub.player.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/**
 * Data Access Object para operaciones CRUD de canales IPTV.
 * Todas las operaciones se ejecutan sobre la tabla "channels".
 */
@Dao
public interface ChannelDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Channel> channels);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Channel channel);

    @Query("SELECT * FROM channels ORDER BY name ASC")
    List<Channel> getAllChannels();

    @Query("SELECT * FROM channels WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    List<Channel> searchChannels(String query);

    @Query("SELECT COUNT(*) FROM channels")
    int getChannelCount();

    @Query("DELETE FROM channels")
    void deleteAll();
}
