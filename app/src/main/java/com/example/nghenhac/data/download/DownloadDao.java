package com.example.nghenhac.data.download;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface DownloadDao {
    @Query("SELECT * FROM download_tasks ORDER BY createdAt DESC")
    LiveData<List<DownloadTask>> observe();
    @Query("SELECT * FROM download_tasks WHERE sourceKey = :key LIMIT 1")
    DownloadTask bySource(String key);
    @Query("SELECT * FROM download_tasks WHERE id = :id LIMIT 1")
    DownloadTask byId(String id);
    @Query("SELECT * FROM download_tasks WHERE state NOT IN ('COMPLETED','FAILED','CANCELLED')")
    List<DownloadTask> interrupted();
    @Query("SELECT * FROM download_tasks WHERE state = 'COMPLETED'")
    List<DownloadTask> completed();
    @Query("SELECT * FROM download_tasks WHERE state = 'COMPLETED' OR (state = 'FAILED' AND failure = 'missing' AND localUri IS NOT NULL)")
    List<DownloadTask> reconcilable();
    @Insert void insert(DownloadTask task);
    @Update void update(DownloadTask task);
    @Query("DELETE FROM download_tasks WHERE id = :id")
    void delete(String id);
}

