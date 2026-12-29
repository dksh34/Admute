package com.example.data

import kotlinx.coroutines.flow.Flow

class MuteBeatRepository(
    private val adEventDao: AdEventDao,
    private val detectionRuleDao: DetectionRuleDao
) {
    val adEvents: Flow<List<AdEventEntity>> = adEventDao.observeAll()
    val detectionRules: Flow<List<DetectionRuleEntity>> = detectionRuleDao.observeAll()

    suspend fun seedBuiltInRulesIfEmpty() {
        if (detectionRuleDao.count() == 0) {
            detectionRuleDao.insertAll(defaultBuiltInRules())
        }
    }

    suspend fun logAdEvent(event: AdEventEntity) {
        adEventDao.insert(event)
    }

    suspend fun deleteAdEvent(id: Long) {
        adEventDao.deleteById(id)
    }

    suspend fun clearAllHistory() {
        adEventDao.clearAll()
    }

    suspend fun addCustomRule(pattern: String, matchField: MatchField): Boolean {
        val cleaned = pattern.trim()
        if (cleaned.length < 2) return false
        detectionRuleDao.insert(
            DetectionRuleEntity(
                pattern = cleaned,
                matchField = matchField,
                isEnabled = true,
                isBuiltIn = false,
                createdAtMs = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun toggleRule(rule: DetectionRuleEntity) {
        detectionRuleDao.update(rule.copy(isEnabled = !rule.isEnabled))
    }

    suspend fun deleteCustomRule(id: Long) {
        detectionRuleDao.deleteCustomById(id)
    }

    companion object {
        fun defaultBuiltInRules(): List<DetectionRuleEntity> = listOf(
            DetectionRuleEntity(
                pattern = "Advertisement",
                matchField = MatchField.TITLE,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Audio Ad",
                matchField = MatchField.ANY,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Sponsored",
                matchField = MatchField.ANY,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Ad Break",
                matchField = MatchField.TITLE,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Spotify Free",
                matchField = MatchField.ANY,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Tap to learn more",
                matchField = MatchField.ANY,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Anuncio",
                matchField = MatchField.TITLE,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Werbung",
                matchField = MatchField.TITLE,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Publicité",
                matchField = MatchField.TITLE,
                isEnabled = true,
                isBuiltIn = true
            ),
            DetectionRuleEntity(
                pattern = "Pubblicità",
                matchField = MatchField.TITLE,
                isEnabled = true,
                isBuiltIn = true
            )
        )
    }
}
