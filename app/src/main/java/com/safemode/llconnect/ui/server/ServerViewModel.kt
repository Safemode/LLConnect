package com.safemode.llconnect.ui.server

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safemode.llconnect.Graph
import com.safemode.llconnect.data.remote.models.WhoAmI
import com.safemode.llconnect.data.settings.AuthMode
import com.safemode.llconnect.data.settings.ConnectionConfig
import com.safemode.llconnect.ui.common.ReloadJob
import com.safemode.llconnect.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ServerInfo(
    val user: WhoAmI?,
    val version: String?,
    /** True when connected via API key, where whoami returns the key's name, not a username. */
    val usingApiKey: Boolean,
)

class ServerViewModel : ViewModel() {
    private val repository = Graph.repository
    private val settings = Graph.settingsRepository

    /**
     * Editable connection form. Persisted only when the user taps Save & test. The API key and
     * password are edited in [apiKey] and [basicPassword] instead; see [withSecrets].
     */
    private val _form = MutableStateFlow(ConnectionConfig())
    val form: StateFlow<ConnectionConfig> = _form.asStateFlow()

    // Secure text fields edit a TextFieldState directly. Held here, not in a saveable on the
    // screen, so they survive rotation without the secrets being written to saved instance state.
    val apiKey = TextFieldState()
    val basicPassword = TextFieldState()

    private val _state = MutableStateFlow<UiState<ServerInfo>>(UiState.Loading)
    val state: StateFlow<UiState<ServerInfo>> = _state.asStateFlow()

    private val reloads = ReloadJob()
    val refreshing: StateFlow<Boolean> = reloads.refreshing

    init {
        viewModelScope.launch {
            val config = settings.config.first()
            _form.value = config
            apiKey.setTextAndPlaceCursorAtEnd(config.apiKey)
            basicPassword.setTextAndPlaceCursorAtEnd(config.basicPassword)
            reloads.launch(viewModelScope) { reload(config, showLoading = true) }
        }
    }

    /** Edits the connection form in memory; persisted on [saveAndTest]. */
    fun update(transform: (ConnectionConfig) -> ConnectionConfig) {
        _form.value = transform(_form.value)
    }

    /** [form] with the API key and password as currently typed. */
    fun withSecrets(form: ConnectionConfig): ConnectionConfig = form.copy(
        apiKey = apiKey.text.toString(),
        basicPassword = basicPassword.text.toString(),
    )

    /** Manual retry using the latest saved config. */
    fun load() {
        reloads.launch(viewModelScope) { reload(settings.config.first(), showLoading = true) }
    }

    /** Pull-to-refresh: re-query the currently saved connection. */
    fun refresh() {
        reloads.launch(viewModelScope, refresh = true) {
            reload(settings.config.first(), showLoading = false)
        }
    }

    /**
     * Persists the connection fields (merged onto the latest saved config so unrelated
     * preferences aren't clobbered), pushes them to the API provider, and re-queries the server.
     */
    fun saveAndTest() {
        viewModelScope.launch {
            val form = withSecrets(_form.value)
            val merged = settings.config.first().copy(
                scheme = form.scheme,
                host = form.host,
                port = form.port,
                authMode = form.authMode,
                apiKey = form.apiKey,
                basicUsername = form.basicUsername,
                basicPassword = form.basicPassword,
                cultureInvariant = form.cultureInvariant,
            )
            settings.save(merged)
            Graph.apiProvider.updateConfig(merged)
            _form.value = merged
            reloads.launch(viewModelScope) { reload(merged, showLoading = true) }
        }
    }

    private suspend fun reload(config: ConnectionConfig, showLoading: Boolean) {
        Graph.apiProvider.updateConfig(config)
        if (!config.isConfigured) {
            _state.value = UiState.NotConfigured
            return
        }
        if (showLoading) _state.value = UiState.Loading
        // The Server screen is where the user explicitly tests/retries the connection, so force a
        // real network probe (bypassing the cache short-circuit) and update reachability from it.
        val reachable = withContext(Dispatchers.IO) { Graph.apiProvider.probeReachable() }
        Graph.serverStatus.report(reachable)
        val who = repository.whoAmI()
        // With the server away, whoAmI is answered from the offline cache, which says nothing about
        // whether this connection works. Checked after the call too, in case it was lost in between.
        if (!reachable || !Graph.serverStatus.isReachable()) {
            _state.value = UiState.Error("Server unreachable. Check your connection and server address.")
            return
        }
        if (who.isFailure) {
            _state.value = UiState.Error(who.exceptionOrNull()?.message ?: "Failed to reach server.")
            return
        }
        val version = repository.version().getOrNull()
        _state.value = UiState.Success(
            ServerInfo(
                user = who.getOrNull(),
                version = version,
                usingApiKey = config.authMode == AuthMode.API_KEY,
            ),
        )
    }
}
