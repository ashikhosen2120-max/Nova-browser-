package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "browser_profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF3B82F6,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("url")]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val title: String,
    val url: String,
    val faviconBase64: String? = null,
    val folder: String = "Speed Dial",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "browsing_history",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("visitedAt")]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val systemDownloadId: Long = -1L,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val localPath: String,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: String = "QUEUED", // QUEUED, DOWNLOADING, COMPLETED, FAILED, CANCELLED
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "proxy_profiles")
data class ProxyProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int,
    val username: String = "",
    val password: String = "",
    val notes: String = "",
    val isActive: Boolean = false,
    val lastLatencyMs: Long? = null,
    val lastTestMessage: String? = null,
    val lastTestedAt: Long? = null
)

@Entity(tableName = "vpn_servers")
data class VpnServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val protocol: String, // "WIREGUARD" or "OPENVPN"
    val endpointHost: String,
    val endpointPort: Int,
    val interfaceAddress: String = "10.0.0.2/32",
    val dnsServers: String = "1.1.1.1",
    val publicKey: String = "",
    val privateKey: String = "",
    val allowedIps: String = "0.0.0.0/0, ::/0",
    val rawConfig: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "filter_rules", indices = [Index(value = ["pattern"], unique = true)])
data class FilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val category: String = "Custom", // Ads, Trackers, Analytics, Custom
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false
)

@Entity(tableName = "whitelist_domains", indices = [Index(value = ["domain"], unique = true)])
data class WhitelistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val addedAt: Long = System.currentTimeMillis()
)
