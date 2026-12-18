package com.aistudio.synvorix.kxmpzq.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.aistudio.synvorix.kxmpzq.model.ActivityLog
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.EarnStream
import com.aistudio.synvorix.kxmpzq.model.EmpireProfile
import com.aistudio.synvorix.kxmpzq.model.MusicCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.MusicLanguage
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.model.PayoutRecord
import com.aistudio.synvorix.kxmpzq.model.SeoKeywordItem
import com.aistudio.synvorix.kxmpzq.model.SeoMusicNiche
import com.aistudio.synvorix.kxmpzq.model.SeoOptimizationReport
import com.aistudio.synvorix.kxmpzq.model.VaultKey
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "empire_profile")
data class EmpireProfileEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val displayName: String,
    val activeTheme: String,
    val autoHourlyTheme: Boolean,
    val language: String,
    val companionMode: String,
    val masterAutomationActive: Boolean,
    val engineVersion: String,
    val totalEarningsInr: Double,
    val totalApiCostInr: Double,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain() = EmpireProfile(
        id = id,
        userId = userId,
        displayName = displayName,
        activeTheme = activeTheme,
        autoHourlyTheme = autoHourlyTheme,
        language = language,
        companionMode = companionMode,
        masterAutomationActive = masterAutomationActive,
        engineVersion = engineVersion,
        totalEarningsInr = totalEarningsInr,
        totalApiCostInr = totalApiCostInr,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "ai_agents")
data class AiAgentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val emoji: String,
    val role: String,
    val category: String,
    val enabled: Boolean,
    val status: String,
    val performanceScore: Long,
    val tasksCompleted: Long,
    val earningsInr: Double,
    val customFactory: Boolean,
    val blueprintPrompt: String?,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain() = AiAgent(
        id = id,
        userId = userId,
        name = name,
        emoji = emoji,
        role = role,
        category = category,
        enabled = enabled,
        status = status,
        performanceScore = performanceScore,
        tasksCompleted = tasksCompleted,
        earningsInr = earningsInr,
        customFactory = customFactory,
        blueprintPrompt = blueprintPrompt,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "earn_streams")
data class EarnStreamEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val streamNumber: Long,
    val title: String,
    val category: String,
    val platform: String,
    val assignedAgent: String,
    val enabled: Boolean,
    val profitScore: Long,
    val timeScore: Long,
    val automationScore: Long,
    val scopeScore: Long,
    val earnedInr: Double,
    val discoveredByAi: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain() = EarnStream(
        id = id,
        userId = userId,
        streamNumber = streamNumber,
        title = title,
        category = category,
        platform = platform,
        assignedAgent = assignedAgent,
        enabled = enabled,
        profitScore = profitScore,
        timeScore = timeScore,
        automationScore = automationScore,
        scopeScore = scopeScore,
        earnedInr = earnedInr,
        discoveredByAi = discoveredByAi,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val agentName: String,
    val actionTitle: String,
    val detail: String,
    val category: String,
    val status: String,
    val earnedDeltaInr: Double,
    val apiCostInr: Double,
    val activeTheme: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain() = ActivityLog(
        id = id,
        userId = userId,
        agentName = agentName,
        actionTitle = actionTitle,
        detail = detail,
        category = category,
        status = status,
        earnedDeltaInr = earnedDeltaInr,
        apiCostInr = apiCostInr,
        activeTheme = activeTheme,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "vault_keys")
data class VaultKeyEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val providerName: String,
    val keyAlias: String,
    val maskedPreview: String,
    val encryptedCiphertext: String,
    val ivBase64: String,
    val rotationVersion: Long,
    val active: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain() = VaultKey(
        id = id,
        userId = userId,
        providerName = providerName,
        keyAlias = keyAlias,
        maskedPreview = maskedPreview,
        encryptedCiphertext = encryptedCiphertext,
        ivBase64 = ivBase64,
        rotationVersion = rotationVersion,
        active = active,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "payout_records")
data class PayoutRecordEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val platform: String,
    val method: String,
    val amountInr: Double,
    val taxReserveInr: Double,
    val status: String,
    val referenceNote: String?,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain() = PayoutRecord(
        id = id,
        userId = userId,
        platform = platform,
        method = method,
        amountInr = amountInr,
        taxReserveInr = taxReserveInr,
        status = status,
        referenceNote = referenceNote,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "music_track_projects")
data class MusicTrackProjectEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val categoryName: String,
    val languageName: String,
    val modeName: String,
    val bpm: Int,
    val lyrics: String,
    val djScript: String,
    val djCueStartsCsv: String,
    val djCueEndsCsv: String,
    val voiceProviderUsed: String,
    val audioFilePath: String,
    val simpleAudioPath: String,
    val remixAudioPath: String,
    val simpleVideoPath: String,
    val remixVideoPath: String,
    val thumbnailPath: String,
    val seoTitle: String,
    val seoDescription: String,
    val seoTags: String,
    val simpleYoutubeUrl: String,
    val remixYoutubeUrl: String,
    val bestTimeLabel: String = "",
    val scheduledPublishAtIso: String = "",
    val durationSec: Int,
    val copyrightVerified: Boolean,
    val createdAt: Long
) {
    fun toDomain() = MusicTrackProject(
        id = id,
        userId = userId,
        title = title,
        category = MusicCategory.fromRaw(categoryName),
        language = MusicLanguage.fromRaw(languageName),
        mode = if (modeName == MusicCreationMode.DJ_REMIX.name) MusicCreationMode.DJ_REMIX else MusicCreationMode.SIMPLE,
        bpm = bpm,
        lyrics = lyrics,
        djScript = djScript,
        djCueStartTimesSec = djCueStartsCsv.split(",").mapNotNull { it.trim().toDoubleOrNull() },
        djCueEndTimesSec = djCueEndsCsv.split(",").mapNotNull { it.trim().toDoubleOrNull() },
        voiceProviderUsed = voiceProviderUsed,
        audioFilePath = audioFilePath,
        simpleAudioPath = simpleAudioPath,
        remixAudioPath = remixAudioPath,
        simpleVideoPath = simpleVideoPath,
        remixVideoPath = remixVideoPath,
        thumbnailPath = thumbnailPath,
        seoTitle = seoTitle,
        seoDescription = seoDescription,
        seoTags = seoTags,
        simpleYoutubeUrl = simpleYoutubeUrl,
        remixYoutubeUrl = remixYoutubeUrl,
        bestTimeLabel = bestTimeLabel,
        scheduledPublishAtIso = scheduledPublishAtIso,
        durationSec = durationSec,
        copyrightVerified = copyrightVerified,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(domain: MusicTrackProject) = MusicTrackProjectEntity(
            id = domain.id,
            userId = domain.userId,
            title = domain.title,
            categoryName = domain.category.name,
            languageName = domain.language.name,
            modeName = domain.mode.name,
            bpm = domain.bpm,
            lyrics = domain.lyrics,
            djScript = domain.djScript,
            djCueStartsCsv = domain.djCueStartTimesSec.joinToString(","),
            djCueEndsCsv = domain.djCueEndTimesSec.joinToString(","),
            voiceProviderUsed = domain.voiceProviderUsed,
            audioFilePath = domain.audioFilePath,
            simpleAudioPath = domain.simpleAudioPath,
            remixAudioPath = domain.remixAudioPath,
            simpleVideoPath = domain.simpleVideoPath,
            remixVideoPath = domain.remixVideoPath,
            thumbnailPath = domain.thumbnailPath,
            seoTitle = domain.seoTitle,
            seoDescription = domain.seoDescription,
            seoTags = domain.seoTags,
            simpleYoutubeUrl = domain.simpleYoutubeUrl,
            remixYoutubeUrl = domain.remixYoutubeUrl,
            bestTimeLabel = domain.bestTimeLabel,
            scheduledPublishAtIso = domain.scheduledPublishAtIso,
            durationSec = domain.durationSec,
            copyrightVerified = domain.copyrightVerified,
            createdAt = domain.createdAt
        )
    }
}

@Entity(tableName = "seo_reports")
data class SeoReportEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val nicheName: String,
    val topicQuery: String,
    val keywordsJson: String,
    val titleOptionsJson: String,
    val selectedTitleIndex: Int,
    val seoDescription: String,
    val seoTagsJson: String,
    val thumbnailHeadline: String,
    val thumbnailPrompt: String,
    val optimizedThumbnailPath: String,
    val bestDayLabel: String,
    val bestTimeLabel: String,
    val bestTimeIsoUtc: String,
    val bestTimeMillis: Long,
    val bestTimeReason: String,
    val liveSourcesSummary: String,
    val createdAt: Long
) {
    fun toDomain(): SeoOptimizationReport {
        val kwList = runCatching {
            val arr = JSONArray(keywordsJson)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                SeoKeywordItem(
                    keyword = obj.optString("keyword"),
                    searchDemand = obj.optString("searchDemand", "High"),
                    competition = obj.optString("competition", "Medium"),
                    rankScore = obj.optInt("rankScore", 85)
                )
            }
        }.getOrDefault(emptyList())

        val titles = runCatching {
            val arr = JSONArray(titleOptionsJson)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrDefault(emptyList())

        val tags = runCatching {
            val arr = JSONArray(seoTagsJson)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrDefault(emptyList())

        return SeoOptimizationReport(
            id = id,
            userId = userId,
            niche = SeoMusicNiche.fromRaw(nicheName),
            topicQuery = topicQuery,
            keywords = kwList,
            titleOptions = titles,
            selectedTitleIndex = selectedTitleIndex.coerceIn(0, (titles.size - 1).coerceAtLeast(0)),
            seoDescription = seoDescription,
            seoTags = tags,
            thumbnailHeadline = thumbnailHeadline,
            thumbnailPrompt = thumbnailPrompt,
            optimizedThumbnailPath = optimizedThumbnailPath,
            bestDayLabel = bestDayLabel,
            bestTimeLabel = bestTimeLabel,
            bestTimeIsoUtc = bestTimeIsoUtc,
            bestTimeMillis = bestTimeMillis,
            bestTimeReason = bestTimeReason,
            liveSourcesSummary = liveSourcesSummary,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromDomain(domain: SeoOptimizationReport): SeoReportEntity {
            val kwArr = JSONArray().apply {
                domain.keywords.forEach { kw ->
                    put(
                        JSONObject().apply {
                            put("keyword", kw.keyword)
                            put("searchDemand", kw.searchDemand)
                            put("competition", kw.competition)
                            put("rankScore", kw.rankScore)
                        }
                    )
                }
            }
            val titlesArr = JSONArray(domain.titleOptions)
            val tagsArr = JSONArray(domain.seoTags)
            return SeoReportEntity(
                id = domain.id,
                userId = domain.userId,
                nicheName = domain.niche.name,
                topicQuery = domain.topicQuery,
                keywordsJson = kwArr.toString(),
                titleOptionsJson = titlesArr.toString(),
                selectedTitleIndex = domain.selectedTitleIndex,
                seoDescription = domain.seoDescription,
                seoTagsJson = tagsArr.toString(),
                thumbnailHeadline = domain.thumbnailHeadline,
                thumbnailPrompt = domain.thumbnailPrompt,
                optimizedThumbnailPath = domain.optimizedThumbnailPath,
                bestDayLabel = domain.bestDayLabel,
                bestTimeLabel = domain.bestTimeLabel,
                bestTimeIsoUtc = domain.bestTimeIsoUtc,
                bestTimeMillis = domain.bestTimeMillis,
                bestTimeReason = domain.bestTimeReason,
                liveSourcesSummary = domain.liveSourcesSummary,
                createdAt = domain.createdAt
            )
        }
    }
}

@Dao
interface SynvorixDao {
    @Query("SELECT * FROM empire_profile WHERE id = :id LIMIT 1")
    fun observeProfile(id: String): Flow<EmpireProfileEntity?>

    @Query("SELECT * FROM empire_profile WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: String): EmpireProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: EmpireProfileEntity)

    @Query("SELECT * FROM ai_agents WHERE userId = :userId ORDER BY customFactory ASC, performanceScore DESC, name ASC")
    fun observeAgents(userId: String): Flow<List<AiAgentEntity>>

    @Query("SELECT * FROM ai_agents WHERE id = :id LIMIT 1")
    suspend fun getAgent(id: String): AiAgentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgent(agent: AiAgentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgents(agents: List<AiAgentEntity>)

    @Query("SELECT * FROM earn_streams WHERE userId = :userId ORDER BY streamNumber ASC")
    fun observeStreams(userId: String): Flow<List<EarnStreamEntity>>

    @Query("SELECT * FROM earn_streams WHERE id = :id LIMIT 1")
    suspend fun getStream(id: String): EarnStreamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStream(stream: EarnStreamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStreams(streams: List<EarnStreamEntity>)

    @Query("SELECT * FROM activity_logs WHERE userId = :userId ORDER BY createdAt DESC LIMIT 100")
    fun observeLogs(userId: String): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ActivityLogEntity)

    @Query("SELECT * FROM vault_keys WHERE userId = :userId ORDER BY updatedAt DESC, rotationVersion DESC")
    fun observeVaultKeys(userId: String): Flow<List<VaultKeyEntity>>

    @Query("SELECT * FROM vault_keys WHERE userId = :userId AND providerName = :providerName AND keyAlias = :keyAlias LIMIT 1")
    suspend fun findVaultKey(userId: String, providerName: String, keyAlias: String): VaultKeyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVaultKey(key: VaultKeyEntity)

    @Query("DELETE FROM vault_keys WHERE id = :id")
    suspend fun deleteVaultKey(id: String)

    @Query("SELECT * FROM payout_records WHERE userId = :userId ORDER BY createdAt DESC")
    fun observePayouts(userId: String): Flow<List<PayoutRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayout(payout: PayoutRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayouts(payouts: List<PayoutRecordEntity>)

    @Query("SELECT * FROM music_track_projects WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeMusicTracks(userId: String): Flow<List<MusicTrackProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMusicTrack(track: MusicTrackProjectEntity)

    @Query("DELETE FROM music_track_projects WHERE id = :id")
    suspend fun deleteMusicTrack(id: String)

    @Query("SELECT * FROM seo_reports WHERE userId = :userId ORDER BY createdAt DESC LIMIT 30")
    fun observeSeoReports(userId: String): Flow<List<SeoReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeoReport(report: SeoReportEntity)

    @Query("DELETE FROM seo_reports WHERE id = :id")
    suspend fun deleteSeoReport(id: String)
}

@Database(
    entities = [
        EmpireProfileEntity::class,
        AiAgentEntity::class,
        EarnStreamEntity::class,
        ActivityLogEntity::class,
        VaultKeyEntity::class,
        PayoutRecordEntity::class,
        MusicTrackProjectEntity::class,
        SeoReportEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SynvorixDatabase : RoomDatabase() {
    abstract fun synvorixDao(): SynvorixDao

    companion object {
        @Volatile
        private var INSTANCE: SynvorixDatabase? = null

        fun getInstance(context: Context): SynvorixDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SynvorixDatabase::class.java,
                    "synvorix_empire.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

