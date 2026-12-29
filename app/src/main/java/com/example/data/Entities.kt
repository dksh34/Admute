package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ad_events")
data class AdEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val artist: String,
    val sourceApp: String = MediaSourceApp.SPOTIFY.label,
    val reason: String,
    val matchedRule: String,
    val actionTaken: String,
    val skipAttempted: Boolean,
    val skipSucceeded: Boolean,
    val durationMutedMs: Long,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "detection_rules")
data class DetectionRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val pattern: String,
    val matchField: MatchField = MatchField.ANY,
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)
