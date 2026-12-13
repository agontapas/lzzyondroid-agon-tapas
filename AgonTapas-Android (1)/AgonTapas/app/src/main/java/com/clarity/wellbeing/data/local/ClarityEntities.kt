package com.clarity.wellbeing.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_domains")
data class BlockedDomainEntity(
    @PrimaryKey val domain: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_whitelist_rules")
data class AppWhitelistRuleEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val isAllowedDuringFocus: Boolean,
    val isDistractingSocial: Boolean
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modeName: String,
    val durationMinutes: Int,
    val completedAtMs: Long = System.currentTimeMillis()
)
