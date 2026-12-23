package vn.id.tdngan.mediamtxdashboard.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import vn.id.tdngan.mediamtxdashboard.data.local.AppDatabase
import vn.id.tdngan.mediamtxdashboard.data.local.ServerProfileEntity
import vn.id.tdngan.mediamtxdashboard.data.model.ConnItem
import vn.id.tdngan.mediamtxdashboard.data.model.ForwardDestItem
import vn.id.tdngan.mediamtxdashboard.data.model.GlobalConfigSnapshot
import vn.id.tdngan.mediamtxdashboard.data.model.PathConfigItem
import vn.id.tdngan.mediamtxdashboard.data.model.PathRuntimeItem
import vn.id.tdngan.mediamtxdashboard.data.model.PathVisibility
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUser
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUserInput
import vn.id.tdngan.mediamtxdashboard.data.model.PathDetail
import vn.id.tdngan.mediamtxdashboard.data.model.PathReader
import vn.id.tdngan.mediamtxdashboard.data.model.Recording
import vn.id.tdngan.mediamtxdashboard.data.model.ServerInfo
import vn.id.tdngan.mediamtxdashboard.data.model.SessionItem
import vn.id.tdngan.mediamtxdashboard.data.model.TelemetryAggregate
import vn.id.tdngan.mediamtxdashboard.data.remote.BitrateCalculator
import vn.id.tdngan.mediamtxdashboard.data.remote.MediaMtxApiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.mtxPrefs by preferencesDataStore(name = "mediamtx_dashboard_prefs")

class MediaMtxRepository(private val context: Context) {
    private val dao = AppDatabase.getInstance(context).serverProfileDao()
    private val api = MediaMtxApiClient()
    private val bitrateCalculator = BitrateCalculator()

    private val darkThemeKey = booleanPreferencesKey("dark_theme")

    val darkThemeFlow: Flow<Boolean> = context.mtxPrefs.data.map { prefs ->
        prefs[darkThemeKey] ?: true
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.mtxPrefs.edit { it[darkThemeKey] = enabled }
    }

    fun observeProfiles(): Flow<List<ServerProfileEntity>> = dao.observeAll()

    suspend fun saveProfile(profile: ServerProfileEntity, setActive: Boolean): Long {
        val savedId = if (profile.id == 0L) {
            dao.insert(profile.copy(isActive = setActive))
        } else {
            dao.update(profile)
            profile.id
        }
        if (setActive) {
            dao.clearActive()
            dao.markActive(savedId, System.currentTimeMillis())
        }
        return savedId
    }

    suspend fun selectActiveProfile(id: Long) {
        dao.clearActive()
        dao.markActive(id, System.currentTimeMillis())
        bitrateCalculator.reset()
    }

    suspend fun deleteProfile(profile: ServerProfileEntity) {
        dao.delete(profile)
    }

    fun resetTelemetry() {
        bitrateCalculator.reset()
    }

    suspend fun testConnection(profile: ServerProfileEntity): Long = api.testConnection(profile)

    suspend fun fetchRuntimePaths(
        profile: ServerProfileEntity,
        visibilityRules: String = "",
    ): Pair<List<PathRuntimeItem>, TelemetryAggregate> {
        // Lọc TRƯỚC khi tính telemetry để path bị ẩn không rò vào tổng RX/TX.
        val raw = api.listRuntimePaths(profile)
            .filter { PathVisibility.isVisible(it.name, visibilityRules) }
        return bitrateCalculator.enrich(raw)
    }

    suspend fun fetchPathConfigs(profile: ServerProfileEntity): List<PathConfigItem> =
        api.listPathConfigs(profile)

    suspend fun addPathConfig(profile: ServerProfileEntity, item: PathConfigItem) =
        api.addPathConfig(profile, item)

    suspend fun patchPathConfig(profile: ServerProfileEntity, item: PathConfigItem) =
        api.patchPathConfig(profile, item)

    suspend fun deletePathConfig(profile: ServerProfileEntity, name: String) =
        api.deletePathConfig(profile, name)

    suspend fun fetchPathDefaults(profile: ServerProfileEntity): PathConfigItem? =
        api.getPathDefaults(profile)

    suspend fun patchPathDefaults(profile: ServerProfileEntity, item: PathConfigItem) =
        api.patchPathDefaults(profile, item)

    suspend fun fetchForwardDests(profile: ServerProfileEntity, path: String): List<ForwardDestItem> =
        api.fetchForwardDests(profile, path)

    suspend fun fetchAllSessions(profile: ServerProfileEntity): List<SessionItem> =
        api.listAllSessions(profile)

    suspend fun kickSession(profile: ServerProfileEntity, session: SessionItem) =
        api.kickSession(profile, session)

    suspend fun fetchAllConns(profile: ServerProfileEntity): List<ConnItem> =
        api.listAllConns(profile)

    suspend fun kickConn(profile: ServerProfileEntity, conn: ConnItem) =
        api.kickConn(profile, conn)

    suspend fun fetchGlobalConfig(profile: ServerProfileEntity): GlobalConfigSnapshot =
        api.getGlobalConfig(profile)

    suspend fun fetchServerInfo(profile: ServerProfileEntity): ServerInfo =
        api.getServerInfo(profile)

    suspend fun fetchInternalUsers(profile: ServerProfileEntity): List<InternalUser> =
        api.listInternalUsers(profile)

    suspend fun addInternalUser(profile: ServerProfileEntity, input: InternalUserInput): String =
        api.addInternalUser(profile, input)

    suspend fun replaceInternalUser(profile: ServerProfileEntity, id: String, input: InternalUserInput) =
        api.replaceInternalUser(profile, id, input)

    suspend fun deleteInternalUser(profile: ServerProfileEntity, id: String) =
        api.deleteInternalUser(profile, id)

    suspend fun fetchRecordings(profile: ServerProfileEntity): List<Recording> =
        api.listRecordings(profile)

    suspend fun deleteRecordingSegment(profile: ServerProfileEntity, path: String, start: String) =
        api.deleteRecordingSegment(profile, path, start)

    suspend fun fetchPathDetail(profile: ServerProfileEntity, name: String): PathDetail =
        api.getPathDetail(profile, name)

    suspend fun listPathReaders(profile: ServerProfileEntity, path: String): List<PathReader> =
        api.listPathReaders(profile, path)

    suspend fun patchGlobalConfig(profile: ServerProfileEntity, patchJson: JSONObject) =
        api.patchGlobalConfig(profile, patchJson)
}
