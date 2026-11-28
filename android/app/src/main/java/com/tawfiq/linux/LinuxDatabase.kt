package com.tawfiq.linux

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

enum class OperatingMode(val title: String, val shortLabel: String) {
    ROOTLESS_KALI("Mode A: Rootless Kali Linux", "Rootless"),
    ROOTED_KALI("Mode B: Rooted Kali / NetHunter", "Rooted"),
    NATIVE_LINUX_PORT("Mode C: Native Linux OS Porting", "Native OS")
}

enum class DistroType(
    val displayName: String,
    val rootfsLabel: String,
    val defaultShellCommand: String,
    val minRequiredStorageMb: Long,
    val officialDocsUrl: String
) {
    KALI_LINUX(
        displayName = "Kali Linux (NetHunter Rootless)",
        rootfsLabel = "nethunter-arm64-full / nano",
        defaultShellCommand = "nethunter",
        minRequiredStorageMb = 2500L,
        officialDocsUrl = "https://www.kali.org/docs/nethunter/nethunter-rootless/"
    ),
    UBUNTU(
        displayName = "Ubuntu (Termux proot-distro)",
        rootfsLabel = "proot-distro ubuntu",
        defaultShellCommand = "proot-distro login ubuntu",
        minRequiredStorageMb = 1800L,
        officialDocsUrl = "https://github.com/termux/proot-distro"
    ),
    DEBIAN(
        displayName = "Debian (Termux proot-distro)",
        rootfsLabel = "proot-distro debian",
        defaultShellCommand = "proot-distro login debian",
        minRequiredStorageMb = 1500L,
        officialDocsUrl = "https://github.com/termux/proot-distro"
    )
}

enum class InstallPhase {
    NOT_INSTALLED,
    CHECKING_PREREQUISITES,
    AWAITING_USER_TERMUX_EXECUTION,
    CONFIGURING,
    INSTALLED_STOPPED,
    RUNNING,
    INTERRUPTED,
    FAILED
}

@Entity(tableName = "linux_environments")
data class LinuxEnvironmentEntity(
    @PrimaryKey val id: String,
    val distroName: String,
    val modeName: String,
    val phaseName: String,
    val progressPercent: Int,
    val estimatedStorageMb: Long,
    val lastErrorMessage: String?,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "environment_logs")
data class EnvironmentLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val environmentId: String,
    val timestampEpochMs: Long,
    val level: String,
    val message: String
)

@Dao
interface LinuxEnvironmentDao {
    @Query("SELECT * FROM linux_environments ORDER BY updatedAtEpochMs DESC")
    fun observeAllEnvironments(): Flow<List<LinuxEnvironmentEntity>>

    @Query("SELECT * FROM linux_environments WHERE id = :id LIMIT 1")
    fun observeEnvironment(id: String): Flow<LinuxEnvironmentEntity?>

    @Query("SELECT * FROM linux_environments WHERE id = :id LIMIT 1")
    suspend fun getEnvironmentById(id: String): LinuxEnvironmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnvironment(entity: LinuxEnvironmentEntity)

    @Query("SELECT * FROM environment_logs ORDER BY timestampEpochMs DESC LIMIT 100")
    fun observeRecentLogs(): Flow<List<EnvironmentLogEntity>>

    @Insert
    suspend fun insertLog(log: EnvironmentLogEntity)

    @Query("DELETE FROM environment_logs")
    suspend fun clearLogs()
}

@Database(
    entities = [LinuxEnvironmentEntity::class, EnvironmentLogEntity::class],
    version = 1,
    exportSchema = true
)
abstract class TawfiqDatabase : RoomDatabase() {
    abstract fun linuxEnvironmentDao(): LinuxEnvironmentDao
}
