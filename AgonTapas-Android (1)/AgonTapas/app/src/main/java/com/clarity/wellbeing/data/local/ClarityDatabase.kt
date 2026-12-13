package com.clarity.wellbeing.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface ClarityDao {
    @Query("SELECT * FROM blocked_domains ORDER BY addedAtMs DESC")
    fun observeBlockedDomains(): Flow<List<BlockedDomainEntity>>

    @Query("SELECT domain FROM blocked_domains")
    suspend fun getBlockedDomainsOnce(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockedDomain(entity: BlockedDomainEntity)

    @Delete
    suspend fun deleteBlockedDomain(entity: BlockedDomainEntity)

    @Query("SELECT * FROM app_whitelist_rules ORDER BY appLabel ASC")
    fun observeAppRules(): Flow<List<AppWhitelistRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppRule(rule: AppWhitelistRuleEntity)

    @Query("SELECT packageName FROM app_whitelist_rules WHERE isAllowedDuringFocus = 1")
    suspend fun getAllowedPackagesOnce(): List<String>

    @Query("SELECT packageName FROM app_whitelist_rules WHERE isAllowedDuringFocus = 0")
    suspend fun getBlockedPackagesOnce(): List<String>

    @Insert
    suspend fun insertFocusSession(session: FocusSessionEntity)

    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMs DESC LIMIT 20")
    fun observeRecentSessions(): Flow<List<FocusSessionEntity>>
}

@Database(
    entities = [
        BlockedDomainEntity::class,
        AppWhitelistRuleEntity::class,
        FocusSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ClarityDatabase : RoomDatabase() {
    abstract fun clarityDao(): ClarityDao

    companion object {
        @Volatile
        private var INSTANCE: ClarityDatabase? = null

        fun getInstance(context: Context): ClarityDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClarityDatabase::class.java,
                    "clarity_wellbeing.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
