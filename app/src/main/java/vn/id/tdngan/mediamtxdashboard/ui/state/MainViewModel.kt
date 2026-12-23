package vn.id.tdngan.mediamtxdashboard.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import vn.id.tdngan.mediamtxdashboard.data.local.ServerProfileEntity
import vn.id.tdngan.mediamtxdashboard.data.model.ConnectionState
import vn.id.tdngan.mediamtxdashboard.data.model.ConnItem
import vn.id.tdngan.mediamtxdashboard.data.model.FormatUtils
import vn.id.tdngan.mediamtxdashboard.data.model.ForwardDestItem
import vn.id.tdngan.mediamtxdashboard.data.model.GlobalConfigSnapshot
import vn.id.tdngan.mediamtxdashboard.data.model.PathConfigItem
import vn.id.tdngan.mediamtxdashboard.data.model.PathDetail
import vn.id.tdngan.mediamtxdashboard.data.model.PathReader
import vn.id.tdngan.mediamtxdashboard.data.model.PathRuntimeItem
import vn.id.tdngan.mediamtxdashboard.data.model.PathVisibility
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUser
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUserInput
import vn.id.tdngan.mediamtxdashboard.data.model.Recording
import vn.id.tdngan.mediamtxdashboard.data.model.ServerInfo
import vn.id.tdngan.mediamtxdashboard.data.remote.MediaMtxApiException
import vn.id.tdngan.mediamtxdashboard.data.model.SessionItem
import vn.id.tdngan.mediamtxdashboard.data.model.StreamProtocol
import vn.id.tdngan.mediamtxdashboard.data.model.TelemetryAggregate
import vn.id.tdngan.mediamtxdashboard.data.repository.MediaMtxRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class PathFilter { ALL, READY, WITH_VIEWERS, WAITING }

data class PreviewState(
    val pathName: String? = null,
    val protocol: StreamProtocol = StreamProtocol.HLS,
    val customUrl: String = "",
    val isExpanded: Boolean = true,
    val reloadNonce: Int = 0,
) {
    fun resolveStreamUrl(profile: ServerProfileEntity?): String? {
        if (protocol == StreamProtocol.CUSTOM) {
            return customUrl.trim().takeIf { it.isNotBlank() }
        }
        val path = pathName ?: return null
        val srv = profile ?: return null
        return when (protocol) {
            StreamProtocol.HLS -> srv.buildHlsUrl(path)
            StreamProtocol.RTSP -> srv.buildRtspUrl(path)
            StreamProtocol.WEBRTC -> srv.buildWebRtcUrl(path)
            StreamProtocol.CUSTOM -> customUrl.trim().takeIf { it.isNotBlank() }
        }
    }
}

data class MainUiState(
    val darkTheme: Boolean = true,
    val profiles: List<ServerProfileEntity> = emptyList(),
    val activeProfile: ServerProfileEntity? = null,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val autoPollEnabled: Boolean = true,
    val isRefreshing: Boolean = false,
    val runtimePaths: List<PathRuntimeItem> = emptyList(),
    val telemetry: TelemetryAggregate = TelemetryAggregate(),
    val pathConfigs: List<PathConfigItem> = emptyList(),
    val pathDefaults: PathConfigItem? = null,
    val sessions: List<SessionItem> = emptyList(),
    val conns: List<ConnItem> = emptyList(),
    val globalConfig: GlobalConfigSnapshot? = null,
    val serverInfo: ServerInfo? = null,
    val internalUsers: List<InternalUser> = emptyList(),
    val isLoadingInternalUsers: Boolean = false,
    val authUsersUnsupported: Boolean = false,
    val recordings: List<Recording> = emptyList(),
    val isLoadingRecordings: Boolean = false,
    val recordingsUnsupported: Boolean = false,
    val pathDetailName: String? = null,
    val pathDetail: PathDetail? = null,
    val pathDetailReaders: List<PathReader> = emptyList(),
    val pathDetailForwardDests: List<ForwardDestItem> = emptyList(),
    val pathDetailNotFound: Boolean = false,
    val isLoadingPathDetail: Boolean = false,
    val searchQuery: String = "",
    val pathFilter: PathFilter = PathFilter.ALL,
    val preview: PreviewState = PreviewState(),
    val serverSheetVisible: Boolean = false,
    val editingProfile: ServerProfileEntity? = null,
    val testResultMessage: String? = null,
    val isTestingConnection: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MediaMtxRepository(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var pollingJob: Job? = null

    init {
        viewModelScope.launch {
            repository.darkThemeFlow.collect { isDark ->
                _uiState.update { it.copy(darkTheme = isDark) }
            }
        }
        viewModelScope.launch {
            repository.observeProfiles().collect { profiles ->
                val active = profiles.firstOrNull { it.isActive } ?: profiles.firstOrNull()
                val prevId = _uiState.value.activeProfile?.id
                _uiState.update { state ->
                    state.copy(
                        profiles = profiles,
                        activeProfile = active,
                    )
                }
                if (active != null && active.id != prevId) {
                    repository.resetTelemetry()
                    _uiState.update {
                        it.copy(
                            serverInfo = null,
                            conns = emptyList(),
                            pathDefaults = null,
                            internalUsers = emptyList(),
                            authUsersUnsupported = false,
                            recordings = emptyList(),
                            recordingsUnsupported = false,
                            pathDetailName = null,
                            pathDetail = null,
                            pathDetailReaders = emptyList(),
                            pathDetailForwardDests = emptyList(),
                            pathDetailNotFound = false,
                        )
                    }
                    restartPolling(active)
                } else if (active == null) {
                    stopPolling()
                    _uiState.update {
                        it.copy(
                            connectionState = ConnectionState.Disconnected,
                            runtimePaths = emptyList(),
                            pathConfigs = emptyList(),
                            pathDefaults = null,
                            sessions = emptyList(),
                            conns = emptyList(),
                            globalConfig = null,
                            serverInfo = null,
                            internalUsers = emptyList(),
                            authUsersUnsupported = false,
                            recordings = emptyList(),
                            recordingsUnsupported = false,
                            pathDetailName = null,
                            pathDetail = null,
                            pathDetailReaders = emptyList(),
                            pathDetailForwardDests = emptyList(),
                            pathDetailNotFound = false,
                            telemetry = TelemetryAggregate(),
                        )
                    }
                }
            }
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(enabled)
        }
    }

    fun toggleAutoPoll(enabled: Boolean) {
        _uiState.update { it.copy(autoPollEnabled = enabled) }
        val active = _uiState.value.activeProfile
        if (enabled && active != null) {
            restartPolling(active)
        } else {
            stopPolling()
        }
    }

    fun openServerSheet(editing: ServerProfileEntity? = null) {
        _uiState.update {
            it.copy(
                serverSheetVisible = true,
                editingProfile = editing,
                testResultMessage = null,
            )
        }
    }

    fun closeServerSheet() {
        _uiState.update {
            it.copy(
                serverSheetVisible = false,
                editingProfile = null,
                testResultMessage = null,
                isTestingConnection = false,
            )
        }
    }

    fun testServerConnection(profile: ServerProfileEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnection = true, testResultMessage = null) }
            try {
                val latency = repository.testConnection(profile)
                _uiState.update {
                    it.copy(
                        isTestingConnection = false,
                        testResultMessage = "Kết nối thành công (${latency} ms)",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTestingConnection = false,
                        testResultMessage = e.message ?: "Không thể kết nối tới máy chủ",
                    )
                }
            }
        }
    }

    fun saveAndConnectProfile(profile: ServerProfileEntity) {
        viewModelScope.launch {
            try {
                repository.saveProfile(profile, setActive = true)
                _uiState.update {
                    it.copy(
                        serverSheetVisible = false,
                        editingProfile = null,
                        testResultMessage = null,
                    )
                }
                _messages.tryEmit("Đã lưu và đang kết nối tới ${profile.name}")
            } catch (e: Exception) {
                _messages.tryEmit("Lỗi lưu cấu hình: ${e.message}")
            }
        }
    }

    fun selectProfile(profile: ServerProfileEntity) {
        viewModelScope.launch {
            repository.selectActiveProfile(profile.id)
            _messages.tryEmit("Chuyển sang máy chủ ${profile.name}")
        }
    }

    fun deleteProfile(profile: ServerProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
            _messages.tryEmit("Đã xóa máy chủ ${profile.name}")
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setPathFilter(filter: PathFilter) {
        _uiState.update { it.copy(pathFilter = filter) }
    }

    fun selectPreviewPath(pathName: String) {
        _uiState.update { state ->
            val nextProtocol = if (state.preview.protocol == StreamProtocol.CUSTOM) {
                StreamProtocol.HLS
            } else {
                state.preview.protocol
            }
            state.copy(
                preview = state.preview.copy(
                    pathName = pathName,
                    protocol = nextProtocol,
                    isExpanded = true,
                    reloadNonce = state.preview.reloadNonce + 1,
                )
            )
        }
    }

    fun setPreviewProtocol(protocol: StreamProtocol) {
        _uiState.update { state ->
            state.copy(
                preview = state.preview.copy(
                    protocol = protocol,
                    reloadNonce = state.preview.reloadNonce + 1,
                )
            )
        }
    }

    fun setCustomPreviewUrl(url: String) {
        _uiState.update { state ->
            state.copy(
                preview = state.preview.copy(
                    protocol = StreamProtocol.CUSTOM,
                    customUrl = url,
                    isExpanded = true,
                    reloadNonce = state.preview.reloadNonce + 1,
                )
            )
        }
    }

    fun reloadPreview() {
        _uiState.update { state ->
            state.copy(
                preview = state.preview.copy(reloadNonce = state.preview.reloadNonce + 1)
            )
        }
    }

    fun togglePreviewExpanded() {
        _uiState.update { state ->
            state.copy(
                preview = state.preview.copy(isExpanded = !state.preview.isExpanded)
            )
        }
    }

    fun refreshNow() {
        val active = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            pollOnce(active, includeHeavy = true, manual = true)
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun restartPolling(profile: ServerProfileEntity) {
        stopPolling()
        if (!_uiState.value.autoPollEnabled) {
            viewModelScope.launch {
                pollOnce(profile, includeHeavy = true, manual = true)
            }
            return
        }
        pollingJob = viewModelScope.launch {
            _uiState.update { it.copy(connectionState = ConnectionState.Connecting) }
            var tick = 0
            while (isActive) {
                pollOnce(profile, includeHeavy = (tick % 3 == 0), manual = false)
                tick++
                val delayMs = profile.pollIntervalSeconds.coerceIn(1, 30) * 1000L
                delay(delayMs)
            }
        }
    }

    private suspend fun pollOnce(
        profile: ServerProfileEntity,
        includeHeavy: Boolean,
        manual: Boolean,
    ) {
        if (manual) _uiState.update { it.copy(isRefreshing = true) }
        val startMs = System.currentTimeMillis()
        // show/hide: quy tắc lọc path theo profile (xem PathVisibility) — áp cho mọi danh sách path.
        val rules = profile.pathVisibilityRules
        try {
            val (paths, telemetry) = repository.fetchRuntimePaths(profile, rules)
            val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

            val configs = if (includeHeavy) {
                runCatching { repository.fetchPathConfigs(profile) }
                    .getOrNull()
                    ?.filter { PathVisibility.isVisible(it.name, rules) }
            } else null
            val pathDefaults = if (includeHeavy) {
                runCatching { repository.fetchPathDefaults(profile) }.getOrNull()
            } else null
            val sessions = if (includeHeavy) {
                runCatching { repository.fetchAllSessions(profile) }
                    .getOrNull()
                    ?.filter { PathVisibility.isVisible(it.path, rules) }
            } else null
            val conns = if (includeHeavy) {
                runCatching { repository.fetchAllConns(profile) }
                    .getOrNull()
                    ?.filter { PathVisibility.isVisible(it.path, rules) }
            } else null
            val globalCfg = if (includeHeavy && (_uiState.value.globalConfig == null || manual)) {
                runCatching { repository.fetchGlobalConfig(profile) }.getOrNull()
            } else null
            val serverInfo = if (includeHeavy && (_uiState.value.serverInfo == null || manual)) {
                runCatching { repository.fetchServerInfo(profile) }.getOrNull()
            } else null

            _uiState.update { state ->
                val currentPreviewPath = state.preview.pathName
                // Giu path preview chi khi no ton tai o server hien tai; neu khong (vd vo doi
                // server) thi tu chon lai path ready dau tien.
                val autoPickedPath = if (currentPreviewPath == null || paths.none { it.name == currentPreviewPath }) {
                    paths.firstOrNull { it.ready }?.name ?: paths.firstOrNull()?.name
                } else {
                    currentPreviewPath
                }
                state.copy(
                    isRefreshing = false,
                    connectionState = ConnectionState.Connected(
                        lastUpdatedEpochMs = System.currentTimeMillis(),
                        latencyMs = latencyMs,
                    ),
                    runtimePaths = paths,
                    telemetry = telemetry,
                    pathConfigs = configs ?: state.pathConfigs,
                    pathDefaults = pathDefaults ?: state.pathDefaults,
                    sessions = sessions ?: state.sessions,
                    conns = conns ?: state.conns,
                    globalConfig = globalCfg ?: state.globalConfig,
                    serverInfo = serverInfo ?: state.serverInfo,
                    preview = state.preview.copy(pathName = autoPickedPath),
                )
            }
        } catch (e: Exception) {
            _uiState.update { state ->
                state.copy(
                    isRefreshing = false,
                    connectionState = ConnectionState.Error(
                        message = e.message ?: "Mất kết nối tới MediaMTX",
                    ),
                )
            }
        }
    }

    fun addPathConfig(item: PathConfigItem) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.addPathConfig(profile, item)
                _messages.tryEmit("Đã thêm path '${item.name}'")
                pollOnce(profile, includeHeavy = true, manual = true)
            } catch (e: Exception) {
                _messages.tryEmit("Không thể thêm path: ${e.message}")
            }
        }
    }

    fun updatePathConfig(item: PathConfigItem) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.patchPathConfig(profile, item)
                _messages.tryEmit("Đã cập nhật path '${item.name}'")
                pollOnce(profile, includeHeavy = true, manual = true)
            } catch (e: Exception) {
                _messages.tryEmit("Không thể cập nhật path: ${e.message}")
            }
        }
    }

    fun deletePathConfig(name: String) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.deletePathConfig(profile, name)
                _messages.tryEmit("Đã xóa cấu hình path '$name'")
                pollOnce(profile, includeHeavy = true, manual = true)
            } catch (e: Exception) {
                _messages.tryEmit("Không thể xóa path: ${e.message}")
            }
        }
    }

    // #7: lưu mặc định cho path mới — PATCH merge từng phần; server trả 400 (vd
    // 'invalid record format') sẽ hiện thông báo lỗi qua snackbar.
    fun patchPathDefaults(item: PathConfigItem) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.patchPathDefaults(profile, item)
                val refreshed = repository.fetchPathDefaults(profile)
                _uiState.update { it.copy(pathDefaults = refreshed) }
                _messages.tryEmit("Đã cập nhật mặc định cho path mới")
            } catch (e: Exception) {
                _messages.tryEmit("Lỗi lưu mặc định path: ${e.message}")
            }
        }
    }

    fun kickSession(session: SessionItem) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.kickSession(profile, session)
                _messages.tryEmit("Đã ngắt kết nối ${session.protocol.label} (${session.remoteAddr})")
                pollOnce(profile, includeHeavy = true, manual = true)
            } catch (e: Exception) {
                _messages.tryEmit("Lỗi ngắt kết nối: ${e.message}")
            }
        }
    }

    // #10: ngắt một 'conn' (kết nối vận chuyển RTSP/RTMP/SRT) — kể cả conn chưa có session.
    fun kickConn(conn: ConnItem) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.kickConn(profile, conn)
                _messages.tryEmit("Đã ngắt kết nối ${conn.protocol.label} (${conn.remoteAddr})")
                pollOnce(profile, includeHeavy = true, manual = true)
            } catch (e: Exception) {
                _messages.tryEmit("Lỗi ngắt kết nối: ${e.message}")
            }
        }
    }

    fun loadInternalUsers() {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInternalUsers = true, authUsersUnsupported = false) }
            try {
                val users = repository.fetchInternalUsers(profile)
                _uiState.update { it.copy(internalUsers = users, isLoadingInternalUsers = false) }
            } catch (e: Exception) {
                // 404 = server cũ không có endpoint internal-users → hiện hướng dẫn, không báo lỗi.
                val unsupported = e is MediaMtxApiException && e.statusCode == 404
                _uiState.update { it.copy(isLoadingInternalUsers = false, authUsersUnsupported = unsupported) }
                if (!unsupported) _messages.tryEmit("Lỗi tải danh sách user: ${e.message}")
            }
        }
    }

    fun saveInternalUser(existing: InternalUser?, input: InternalUserInput) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInternalUsers = true) }
            try {
                if (existing == null) {
                    repository.addInternalUser(profile, input)
                    _messages.tryEmit("Đã thêm user '${input.user}'")
                } else {
                    repository.replaceInternalUser(profile, existing.id, input)
                    _messages.tryEmit("Đã cập nhật user '${input.user}'")
                }
                loadInternalUsers()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoadingInternalUsers = false) }
                _messages.tryEmit("Lỗi lưu user: ${e.message}")
            }
        }
    }

    fun deleteInternalUser(user: InternalUser) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.deleteInternalUser(profile, user.id)
                _messages.tryEmit("Đã xóa user '${user.user}'")
                loadInternalUsers()
            } catch (e: Exception) {
                _messages.tryEmit("Lỗi xóa user: ${e.message}")
            }
        }
    }

    fun loadRecordings() {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRecordings = true, recordingsUnsupported = false) }
            try {
                val list = repository.fetchRecordings(profile)
                    .filter { PathVisibility.isVisible(it.name, profile.pathVisibilityRules) }
                _uiState.update { it.copy(recordings = list, isLoadingRecordings = false) }
            } catch (e: Exception) {
                // 404 = server cũ không có endpoint recordings → hiện hướng dẫn, không báo lỗi.
                val unsupported = e is MediaMtxApiException && e.statusCode == 404
                _uiState.update { it.copy(isLoadingRecordings = false, recordingsUnsupported = unsupported) }
                if (!unsupported) _messages.tryEmit("Lỗi tải danh sách bản ghi: ${e.message}")
            }
        }
    }

    fun deleteRecordingSegment(recordingName: String, segmentStart: String) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.deleteRecordingSegment(profile, recordingName, segmentStart)
                _messages.tryEmit("Đã xóa segment ${FormatUtils.formatSegmentStart(segmentStart)}")
                loadRecordings()
            } catch (e: Exception) {
                _messages.tryEmit("Lỗi xóa segment: ${e.message}")
            }
        }
    }

    fun openPathDetail(name: String) {
        if (name.isBlank()) return
        val profile = _uiState.value.activeProfile ?: return
        // Path bị quy tắc profile ẩn thì không mở chi tiết (chống rò qua state cũ).
        if (!PathVisibility.isVisible(name, profile.pathVisibilityRules)) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    pathDetailName = name,
                    isLoadingPathDetail = true,
                    pathDetail = null,
                    pathDetailReaders = emptyList(),
                    pathDetailForwardDests = emptyList(),
                    pathDetailNotFound = false,
                )
            }
            var detail: PathDetail? = null
            var notFound = false
            try {
                detail = repository.fetchPathDetail(profile, name)
            } catch (e: Exception) {
                if (e is MediaMtxApiException && e.statusCode == 404) {
                    notFound = true // path chưa chạy (chưa có publisher) — không phải lỗi.
                } else {
                    _messages.tryEmit("Lỗi tải chi tiết path: ${e.message}")
                }
            }
            val readers = if (detail != null) {
                try {
                    repository.listPathReaders(profile, name)
                } catch (_: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
            val forwardDests = if (detail != null) {
                try {
                    repository.fetchForwardDests(profile, name)
                } catch (_: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
            _uiState.update {
                it.copy(
                    pathDetail = detail,
                    pathDetailNotFound = notFound,
                    pathDetailReaders = readers,
                    pathDetailForwardDests = forwardDests,
                    isLoadingPathDetail = false,
                )
            }
        }
    }

    fun closePathDetail() {
        _uiState.update {
            it.copy(
                pathDetailName = null,
                pathDetail = null,
                pathDetailReaders = emptyList(),
                pathDetailForwardDests = emptyList(),
                pathDetailNotFound = false,
                isLoadingPathDetail = false,
            )
        }
    }

    fun patchGlobalConfig(patchJson: JSONObject) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                repository.patchGlobalConfig(profile, patchJson)
                val refreshed = repository.fetchGlobalConfig(profile)
                _uiState.update { it.copy(globalConfig = refreshed) }
                _messages.tryEmit("Đã lưu cấu hình toàn cục MediaMTX")
            } catch (e: Exception) {
                _messages.tryEmit("Lỗi cập nhật cấu hình: ${e.message}")
            }
        }
    }

    fun reloadGlobalConfig() {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            try {
                val refreshed = repository.fetchGlobalConfig(profile)
                _uiState.update { it.copy(globalConfig = refreshed) }
                _messages.tryEmit("Đã tải lại cấu hình từ máy chủ")
            } catch (e: Exception) {
                _messages.tryEmit("Không thể tải cấu hình: ${e.message}")
            }
        }
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }
}
