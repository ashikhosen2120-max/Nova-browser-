package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM browser_profiles ORDER BY id ASC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM browser_profiles ORDER BY id ASC")
    suspend fun getAll(): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ProfileEntity): Long

    @Query("DELETE FROM browser_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeForProfile(profileId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE profileId = :profileId AND url = :url)")
    fun observeIsBookmarked(profileId: Long, url: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId AND url = :url")
    suspend fun deleteByUrl(profileId: Long, url: String)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: Long)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM browsing_history WHERE profileId = :profileId ORDER BY visitedAt DESC LIMIT 500")
    fun observeForProfile(profileId: Long): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity): Long

    @Query("DELETE FROM browsing_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM browsing_history WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: Long)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(download: DownloadEntity): Long

    @Update
    suspend fun update(download: DownloadEntity)

    @Query("UPDATE downloads SET downloadedBytes = :downloaded, totalBytes = :total, status = :status, errorMessage = :error WHERE id = :id")
    suspend fun updateProgress(id: Long, downloaded: Long, total: Long, status: String, error: String? = null)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

@Dao
interface ProxyProfileDao {
    @Query("SELECT * FROM proxy_profiles ORDER BY id ASC")
    fun observeAll(): Flow<List<ProxyProfileEntity>>

    @Query("SELECT * FROM proxy_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<ProxyProfileEntity?>

    @Query("SELECT * FROM proxy_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): ProxyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ProxyProfileEntity): Long

    @Update
    suspend fun update(profile: ProxyProfileEntity)

    @Query("UPDATE proxy_profiles SET isActive = 0")
    suspend fun clearActive()

    @Query("UPDATE proxy_profiles SET isActive = 1 WHERE id = :id")
    suspend fun setActive(id: Long)

    @Query("UPDATE proxy_profiles SET lastLatencyMs = :latencyMs, lastTestMessage = :message, lastTestedAt = :testedAt WHERE id = :id")
    suspend fun updateTestResult(id: Long, latencyMs: Long?, message: String, testedAt: Long)

    @Query("DELETE FROM proxy_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface VpnServerDao {
    @Query("SELECT * FROM vpn_servers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VpnServerEntity>>

    @Query("SELECT * FROM vpn_servers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VpnServerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(server: VpnServerEntity): Long

    @Update
    suspend fun update(server: VpnServerEntity)

    @Query("DELETE FROM vpn_servers WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FilterRuleDao {
    @Query("SELECT * FROM filter_rules ORDER BY isBuiltIn ASC, id DESC")
    fun observeAll(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules WHERE isEnabled = 1")
    suspend fun getEnabledRules(): List<FilterRuleEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(rules: List<FilterRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(rule: FilterRuleEntity): Long

    @Query("UPDATE filter_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM filter_rules WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomRule(id: Long)
}

@Dao
interface WhitelistDao {
    @Query("SELECT * FROM whitelist_domains ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WhitelistEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: WhitelistEntity): Long

    @Query("DELETE FROM whitelist_domains WHERE domain = :domain")
    suspend fun deleteByDomain(domain: String)

    @Query("DELETE FROM whitelist_domains WHERE id = :id")
    suspend fun deleteById(id: Long)
}
