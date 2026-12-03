package com.nuvio.app.features.settings

import com.nuvio.app.core.ui.Slider
import com.nuvio.app.core.build.AppFeaturePolicy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.items
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogOption
import com.nuvio.app.core.ui.DialogSurface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.isDesktop
import com.nuvio.app.features.usenet.BUILT_IN_USENET_GROUP_NAME
import com.nuvio.app.features.usenet.UsenetRepository
import com.nuvio.app.isIos
import com.nuvio.app.features.player.PlayerSettingsRepository
import com.nuvio.app.features.player.SOURCE_FALLBACK_MAX_SOURCES_RANGE
import com.nuvio.app.features.player.SOURCE_STARTUP_TIMEOUT_SECONDS_RANGE
import com.nuvio.app.features.player.SOURCE_STARTUP_TIMEOUT_SECONDS_STEP
import com.nuvio.app.features.player.STREAM_AUTO_PLAY_TIMEOUT_VALUES
import com.nuvio.app.features.plugins.PluginsUiState
import com.nuvio.app.features.plugins.PluginRepository
import com.nuvio.app.features.streams.StreamAutoPlayMode
import com.nuvio.app.features.streams.StreamAutoPlaySource
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.nuvio.app.features.player.PlayerSettingsUiState

@Composable
internal fun PlaybackStreamSettings(
    isTablet: Boolean,
    settings: PlayerSettingsUiState,
) {
    var showReuseCacheDurationDialog by remember { mutableStateOf(false) }
    var showAutoPlayModeDialog by remember { mutableStateOf(false) }
    var showAutoPlaySourceDialog by remember { mutableStateOf(false) }
    var showAutoPlayAddonSelectionDialog by remember { mutableStateOf(false) }
    var showAutoPlayPluginSelectionDialog by remember { mutableStateOf(false) }
    var showAutoPlayRegexDialog by remember { mutableStateOf(false) }
    val pluginsEnabled = AppFeaturePolicy.pluginsEnabled
    val addonUiState by AddonRepository.uiState.collectAsStateWithLifecycle()
    val pluginUiState = if (pluginsEnabled) {
        val state by PluginRepository.uiState.collectAsStateWithLifecycle()
        state
    } else {
        PluginsUiState(pluginsEnabled = false)
    }
    val hapticFeedback = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(if (isTablet) 18.dp else 12.dp)) {
        SettingsSection(
            title = stringResource(Res.string.settings_playback_section_stream_selection),
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_playback_reuse_last_link),
                    description = stringResource(Res.string.settings_playback_reuse_last_link_description),
                    checked = settings.streamReuseLastLinkEnabled,
                    isTablet = isTablet,
                    onCheckedChange = PlayerSettingsRepository::setStreamReuseLastLinkEnabled,
                )
                if (settings.streamReuseLastLinkEnabled) {
                    SettingsGroupDivider(isTablet = isTablet)
                    val cacheDurationLabel = formatReuseCacheDuration(settings.streamReuseLastLinkCacheHours)
                    if (isDesktop) {
                        val durationOptions = ReuseCacheDurationOptions.map { hours ->
                            DesktopDropdownOption(
                                value = hours,
                                label = formatReuseCacheDuration(hours),
                            )
                        }
                        DesktopSettingRow(
                            title = stringResource(Res.string.settings_playback_last_link_cache_duration),
                        ) {
                            DesktopDropdownSelect(
                                label = cacheDurationLabel,
                                options = durationOptions,
                                selectedValue = settings.streamReuseLastLinkCacheHours,
                                onSelected = PlayerSettingsRepository::setStreamReuseLastLinkCacheHours,
                            )
                        }
                    } else {
                        SettingsNavigationRow(
                            title = stringResource(Res.string.settings_playback_last_link_cache_duration),
                            description = cacheDurationLabel,
                            isTablet = isTablet,
                            valueLabel = cacheDurationLabel,
                            onClick = { showReuseCacheDurationDialog = true },
                        )
                    }
                }
            }
        }

        SettingsSection(
            title = stringResource(Res.string.settings_playback_section_stream_auto_play),
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                val streamSelectionModeLabel = stringResource(settings.streamAutoPlayMode.labelRes)
                if (isDesktop) {
                    val modeOptions = StreamAutoPlayMode.entries.map { mode ->
                        DesktopDropdownOption(
                            value = mode,
                            label = stringResource(mode.labelRes),
                            description = stringResource(mode.descriptionRes),
                        )
                    }
                    DesktopSettingRow(
                        title = stringResource(Res.string.settings_playback_stream_selection_mode),
                        description = stringResource(settings.streamAutoPlayMode.descriptionRes),
                    ) {
                        DesktopDropdownSelect(
                            label = streamSelectionModeLabel,
                            options = modeOptions,
                            selectedValue = settings.streamAutoPlayMode,
                            onSelected = PlayerSettingsRepository::setStreamAutoPlayMode,
                        )
                    }
                } else {
                    SettingsNavigationRow(
                        title = stringResource(Res.string.settings_playback_stream_selection_mode),
                        description = streamSelectionModeLabel,
                        isTablet = isTablet,
                        valueLabel = streamSelectionModeLabel,
                        onClick = { showAutoPlayModeDialog = true },
                    )
                }
                if (settings.streamAutoPlayMode == StreamAutoPlayMode.REGEX_MATCH) {
                    SettingsGroupDivider(isTablet = isTablet)
                    val notSetLabel = stringResource(Res.string.settings_playback_not_set)
                    val regexLabel = settings.streamAutoPlayRegex.ifBlank { notSetLabel }
                    SettingsNavigationRow(
                        title = stringResource(Res.string.settings_playback_regex_pattern),
                        description = regexLabel,
                        isTablet = isTablet,
                        valueLabel = regexLabel,
                        showValueChevron = false,
                        onClick = { showAutoPlayRegexDialog = true },
                    )
                }
                if (settings.streamAutoPlayMode != StreamAutoPlayMode.MANUAL) {
                    // Excludes the engine switch on error (Android only): both react to the same failure.
                    // Only the switch that is off is locked, so both stay reachable if both ended up on.
                    val blockedByEngineSwitch = !isIos && !isDesktop && settings.autoSwitchPlaybackEngineOnError &&
                        !settings.streamAutoPlayFallbackOnFailure
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_playback_fallback_next_source),
                        description = stringResource(
                            if (blockedByEngineSwitch) {
                                Res.string.settings_playback_fallback_next_source_blocked_by_engine_switch
                            } else {
                                Res.string.settings_playback_fallback_next_source_description
                            },
                        ),
                        checked = settings.streamAutoPlayFallbackOnFailure,
                        enabled = !settings.externalPlayerEnabled && !blockedByEngineSwitch,
                        isTablet = isTablet,
                        onCheckedChange = PlayerSettingsRepository::setStreamAutoPlayFallbackOnFailure,
                    )
                    if (settings.streamAutoPlayFallbackOnFailure && !blockedByEngineSwitch) {
                        SettingsGroupDivider(isTablet = isTablet)
                        SettingsSliderRow(
                            title = stringResource(Res.string.settings_playback_fallback_max_sources),
                            value = settings.streamAutoPlayFallbackMaxSources,
                            valueText = { count -> count.toString() },
                            valueRange = SOURCE_FALLBACK_MAX_SOURCES_RANGE,
                            step = 1,
                            isTablet = isTablet,
                            enabled = !settings.externalPlayerEnabled,
                            onValueChange = PlayerSettingsRepository::setStreamAutoPlayFallbackMaxSources,
                        )
                        SettingsGroupDivider(isTablet = isTablet)
                        SettingsSliderRow(
                            title = stringResource(Res.string.settings_playback_fallback_startup_timeout),
                            value = settings.streamAutoPlayFallbackStartupTimeoutSeconds,
                            valueText = { seconds -> stringResource(Res.string.settings_playback_timeout_seconds, seconds) },
                            valueRange = SOURCE_STARTUP_TIMEOUT_SECONDS_RANGE,
                            step = SOURCE_STARTUP_TIMEOUT_SECONDS_STEP,
                            isTablet = isTablet,
                            enabled = !settings.externalPlayerEnabled,
                            onValueChange = PlayerSettingsRepository::setStreamAutoPlayFallbackStartupTimeoutSeconds,
                        )
                    }
                }
                SettingsGroupDivider(isTablet = isTablet)
                val timeoutSec = settings.streamAutoPlayTimeoutSeconds
                val timeoutLabel = when (timeoutSec) {
                    0 -> stringResource(Res.string.settings_playback_timeout_instant)
                    Int.MAX_VALUE -> stringResource(Res.string.settings_playback_timeout_unlimited)
                    else -> stringResource(Res.string.settings_playback_timeout_seconds, timeoutSec)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isDesktop) 0.dp else if (isTablet) 18.dp else 16.dp,
                            vertical = 10.dp,
                        ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(Res.string.settings_playback_stream_timeout),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.settings_playback_stream_timeout_description),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ValueBox(text = timeoutLabel, modifier = Modifier.wrapContentWidth())
                    }
                    val timeoutIndex = STREAM_AUTO_PLAY_TIMEOUT_VALUES.indexOf(timeoutSec)
                        .coerceAtLeast(0)
                    val maxIndex = (STREAM_AUTO_PLAY_TIMEOUT_VALUES.size - 1).toFloat()
                    var sliderValue by remember(timeoutIndex) { mutableFloatStateOf(timeoutIndex.toFloat()) }
                    var lastHapticStep by remember(timeoutIndex) { mutableStateOf(timeoutIndex.toFloat()) }
                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            val snapped = snapToStep(it, 1f)
                            sliderValue = snapped

                            if (snapped != lastHapticStep) {
                                lastHapticStep = snapped
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onValueChangeFinished = {
                            val index = sliderValue.toInt().coerceIn(0, STREAM_AUTO_PLAY_TIMEOUT_VALUES.size - 1)
                            PlayerSettingsRepository.setStreamAutoPlayTimeoutSeconds(STREAM_AUTO_PLAY_TIMEOUT_VALUES[index])
                        },
                        valueRange = 0f..maxIndex,
                        steps = calculateSteps(0f, maxIndex, 1f),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                SettingsGroupDivider(isTablet = isTablet)
                if (isDesktop) {
                    val sourceScopeOptions = buildList {
                        add(StreamAutoPlaySource.ALL_SOURCES)
                        add(StreamAutoPlaySource.INSTALLED_ADDONS_ONLY)
                        if (pluginsEnabled) {
                            add(StreamAutoPlaySource.ENABLED_PLUGINS_ONLY)
                        }
                    }
                    DesktopSettingRow(
                        title = stringResource(Res.string.settings_playback_source_scope),
                        description = stringResource(settings.streamAutoPlaySource.descriptionRes(pluginsEnabled)),
                    ) {
                        DesktopSegmentedControl(
                            options = sourceScopeOptions.map { source ->
                                DesktopSegmentedOption(
                                    value = source,
                                    label = stringResource(source.labelRes(pluginsEnabled)),
                                )
                            },
                            selected = settings.streamAutoPlaySource,
                            onSelected = PlayerSettingsRepository::setStreamAutoPlaySource,
                        )
                    }
                } else {
                    SettingsNavigationRow(
                        title = stringResource(Res.string.settings_playback_source_scope),
                        description = stringResource(settings.streamAutoPlaySource.labelRes(pluginsEnabled)),
                        isTablet = isTablet,
                        onClick = { showAutoPlaySourceDialog = true },
                    )
                }
                if (settings.streamAutoPlaySource != StreamAutoPlaySource.ENABLED_PLUGINS_ONLY) {
                    SettingsGroupDivider(isTablet = isTablet)
                    if (isDesktop) {
                        val addonNames = addonUiState.addons
                            .enabledAddons()
                            .mapNotNull { it.manifest }
                            .filter { manifest -> manifest.resources.any { resource -> resource.name == "stream" } }
                            .map { it.name }
                            .distinct()
                            .sorted()
                        val activeSelectedAddons = settings.streamAutoPlaySelectedAddons.intersect(addonNames.toSet())
                        val allAddonsLabel = stringResource(Res.string.settings_playback_all_addons)
                        val addonLabel = if (activeSelectedAddons.isEmpty()) {
                            allAddonsLabel
                        } else {
                            stringResource(Res.string.settings_playback_selected_count, activeSelectedAddons.size)
                        }
                        val addonOptions = buildList<DesktopDropdownOption<ProviderSelectionKey>> {
                            add(DesktopDropdownOption(value = ProviderSelectionKey.All, label = allAddonsLabel))
                            if (addonNames.isEmpty()) {
                                add(
                                    DesktopDropdownOption(
                                        value = ProviderSelectionKey.EmptyPlaceholder,
                                        label = stringResource(Res.string.settings_playback_no_items_available),
                                        enabled = false,
                                    ),
                                )
                            } else {
                                addonNames.forEach { name ->
                                    add(DesktopDropdownOption(value = ProviderSelectionKey.Item(name), label = name))
                                }
                            }
                        }
                        val selectedKeys: Set<ProviderSelectionKey> = if (activeSelectedAddons.isEmpty()) {
                            setOf(ProviderSelectionKey.All)
                        } else {
                            activeSelectedAddons.map { ProviderSelectionKey.Item(it) }.toSet()
                        }
                        DesktopSettingRow(
                            title = stringResource(Res.string.settings_playback_allowed_addons),
                        ) {
                            DesktopDropdownMultiSelect(
                                label = addonLabel,
                                options = addonOptions,
                                selectedValues = selectedKeys,
                                onToggle = { key ->
                                    when (key) {
                                        ProviderSelectionKey.All -> {
                                            PlayerSettingsRepository.setStreamAutoPlaySelectedAddons(emptySet())
                                        }
                                        is ProviderSelectionKey.Item -> {
                                            val updated = if (key.name in activeSelectedAddons) {
                                                activeSelectedAddons - key.name
                                            } else {
                                                activeSelectedAddons + key.name
                                            }
                                            PlayerSettingsRepository.setStreamAutoPlaySelectedAddons(updated)
                                        }
                                        ProviderSelectionKey.EmptyPlaceholder -> Unit
                                    }
                                },
                            )
                        }
                    } else {
                        val addonSubtitle = if (settings.streamAutoPlaySelectedAddons.isEmpty()) {
                            stringResource(Res.string.settings_playback_all_addons)
                        } else {
                            stringResource(
                                Res.string.settings_playback_selected_count,
                                settings.streamAutoPlaySelectedAddons.size,
                            )
                        }
                        SettingsNavigationRow(
                            title = stringResource(Res.string.settings_playback_allowed_addons),
                            description = addonSubtitle,
                            isTablet = isTablet,
                            valueLabel = addonSubtitle,
                            onClick = { showAutoPlayAddonSelectionDialog = true },
                        )
                    }
                }
                if (pluginsEnabled && settings.streamAutoPlaySource != StreamAutoPlaySource.INSTALLED_ADDONS_ONLY) {
                    SettingsGroupDivider(isTablet = isTablet)
                    if (isDesktop) {
                        val pluginNames = pluginUiState.scrapers
                            .filter { it.enabled }
                            .map { it.name }
                            .distinct()
                            .sorted()
                        val activeSelectedPlugins = settings.streamAutoPlaySelectedPlugins.intersect(pluginNames.toSet())
                        val allPluginsLabel = stringResource(Res.string.settings_playback_all_plugins)
                        val pluginLabel = if (activeSelectedPlugins.isEmpty()) {
                            allPluginsLabel
                        } else {
                            stringResource(Res.string.settings_playback_selected_count, activeSelectedPlugins.size)
                        }
                        val pluginOptions = buildList<DesktopDropdownOption<ProviderSelectionKey>> {
                            add(DesktopDropdownOption(value = ProviderSelectionKey.All, label = allPluginsLabel))
                            if (pluginNames.isEmpty()) {
                                add(
                                    DesktopDropdownOption(
                                        value = ProviderSelectionKey.EmptyPlaceholder,
                                        label = stringResource(Res.string.settings_playback_no_items_available),
                                        enabled = false,
                                    ),
                                )
                            } else {
                                pluginNames.forEach { name ->
                                    add(DesktopDropdownOption(value = ProviderSelectionKey.Item(name), label = name))
                                }
                            }
                        }
                        val selectedKeys: Set<ProviderSelectionKey> = if (activeSelectedPlugins.isEmpty()) {
                            setOf(ProviderSelectionKey.All)
                        } else {
                            activeSelectedPlugins.map { ProviderSelectionKey.Item(it) }.toSet()
                        }
                        DesktopSettingRow(
                            title = stringResource(Res.string.settings_playback_allowed_plugins),
                        ) {
                            DesktopDropdownMultiSelect(
                                label = pluginLabel,
                                options = pluginOptions,
                                selectedValues = selectedKeys,
                                onToggle = { key ->
                                    when (key) {
                                        ProviderSelectionKey.All -> {
                                            PlayerSettingsRepository.setStreamAutoPlaySelectedPlugins(emptySet())
                                        }
                                        is ProviderSelectionKey.Item -> {
                                            val updated = if (key.name in activeSelectedPlugins) {
                                                activeSelectedPlugins - key.name
                                            } else {
                                                activeSelectedPlugins + key.name
                                            }
                                            PlayerSettingsRepository.setStreamAutoPlaySelectedPlugins(updated)
                                        }
                                        ProviderSelectionKey.EmptyPlaceholder -> Unit
                                    }
                                },
                            )
                        }
                    } else {
                        val pluginSubtitle = if (settings.streamAutoPlaySelectedPlugins.isEmpty()) {
                            stringResource(Res.string.settings_playback_all_plugins)
                        } else {
                            stringResource(
                                Res.string.settings_playback_selected_count,
                                settings.streamAutoPlaySelectedPlugins.size,
                            )
                        }
                        SettingsNavigationRow(
                            title = stringResource(Res.string.settings_playback_allowed_plugins),
                            description = pluginSubtitle,
                            isTablet = isTablet,
                            valueLabel = pluginSubtitle,
                            onClick = { showAutoPlayPluginSelectionDialog = true },
                        )
                    }
                }
            }
        }
    }

    if (!isDesktop && showReuseCacheDurationDialog) {
        ReuseCacheDurationDialog(
            selectedHours = settings.streamReuseLastLinkCacheHours,
            onDurationSelected = { hours ->
                PlayerSettingsRepository.setStreamReuseLastLinkCacheHours(hours)
                showReuseCacheDurationDialog = false
            },
            onDismiss = { showReuseCacheDurationDialog = false },
        )
    }

    if (!isDesktop && showAutoPlayModeDialog) {
        StreamAutoPlayModeDialog(
            selectedMode = settings.streamAutoPlayMode,
            onModeSelected = {
                PlayerSettingsRepository.setStreamAutoPlayMode(it)
                showAutoPlayModeDialog = false
            },
            onDismiss = { showAutoPlayModeDialog = false },
        )
    }

    if (!isDesktop && showAutoPlaySourceDialog) {
        StreamAutoPlaySourceDialog(
            pluginsEnabled = pluginsEnabled,
            selectedSource = settings.streamAutoPlaySource,
            onSourceSelected = {
                PlayerSettingsRepository.setStreamAutoPlaySource(it)
                showAutoPlaySourceDialog = false
            },
            onDismiss = { showAutoPlaySourceDialog = false },
        )
    }

    if (!isDesktop && showAutoPlayAddonSelectionDialog) {
        val usenetEnabled = if (UsenetRepository.isSupported) {
            val usenetState by remember {
                UsenetRepository.ensureLoaded()
                UsenetRepository.uiState
            }.collectAsStateWithLifecycle()
            usenetState.sources.enabled
        } else {
            false
        }
        val addonNames = addonUiState.addons
            .enabledAddons()
            .mapNotNull { it.manifest }
            .filter { manifest -> manifest.resources.any { resource -> resource.name == "stream" } }
            .map { it.name }
            // Auto-play counts built-in Usenet among the addons, so it can be allowed like one.
            .plus(listOfNotNull(BUILT_IN_USENET_GROUP_NAME.takeIf { usenetEnabled }))
            .distinct()
            .sorted()
        StreamAutoPlayProviderSelectionDialog(
            title = stringResource(Res.string.settings_playback_allowed_addons),
            allLabel = stringResource(Res.string.settings_playback_all_addons),
            items = addonNames,
            selectedItems = settings.streamAutoPlaySelectedAddons,
            onSelectionSaved = {
                PlayerSettingsRepository.setStreamAutoPlaySelectedAddons(it)
                showAutoPlayAddonSelectionDialog = false
            },
            onDismiss = { showAutoPlayAddonSelectionDialog = false },
        )
    }

    if (!isDesktop && pluginsEnabled && showAutoPlayPluginSelectionDialog) {
        val pluginNames = pluginUiState.scrapers
            .filter { it.enabled }
            .map { it.name }
            .distinct()
            .sorted()
        StreamAutoPlayProviderSelectionDialog(
            title = stringResource(Res.string.settings_playback_allowed_plugins),
            allLabel = stringResource(Res.string.settings_playback_all_plugins),
            items = pluginNames,
            selectedItems = settings.streamAutoPlaySelectedPlugins,
            onSelectionSaved = {
                PlayerSettingsRepository.setStreamAutoPlaySelectedPlugins(it)
                showAutoPlayPluginSelectionDialog = false
            },
            onDismiss = { showAutoPlayPluginSelectionDialog = false },
        )
    }

    if (showAutoPlayRegexDialog) {
        StreamAutoPlayRegexDialog(
            initialRegex = settings.streamAutoPlayRegex,
            onSave = {
                PlayerSettingsRepository.setStreamAutoPlayRegex(it)
                showAutoPlayRegexDialog = false
            },
            onDismiss = { showAutoPlayRegexDialog = false },
        )
    }
}

private val ReuseCacheDurationOptions = listOf(1, 2, 3, 6, 12, 24, 48, 72, 168)

private sealed interface ProviderSelectionKey {
    data object All : ProviderSelectionKey
    data object EmptyPlaceholder : ProviderSelectionKey
    data class Item(val name: String) : ProviderSelectionKey
}

@Composable
private fun formatReuseCacheDuration(hours: Int): String = when {
    hours < 24 && hours == 1 -> stringResource(Res.string.settings_playback_duration_hour_one, hours)
    hours < 24 -> stringResource(Res.string.settings_playback_duration_hours, hours)
    hours % 24 == 0 -> {
        val days = hours / 24
        if (days == 1) stringResource(Res.string.settings_playback_duration_day_one, days)
        else stringResource(Res.string.settings_playback_duration_days, days)
    }
    else -> stringResource(Res.string.settings_playback_duration_hours, hours)
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ReuseCacheDurationDialog(
    selectedHours: Int,
    onDurationSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    DialogSurface(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.settings_playback_last_link_cache_duration),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReuseCacheDurationOptions.forEach { hours ->
                val isSelected = hours == selectedHours
                DialogOption(
                    text = formatReuseCacheDuration(hours),
                    selected = isSelected,
                    onClick = { onDurationSelected(hours) },
                )
            }
        }

        DialogButtons {
            DialogButton(
                text = stringResource(Res.string.action_done),
                onClick = onDismiss,
            )
        }
    }
}

internal fun StreamAutoPlaySource.labelRes(pluginsEnabled: Boolean): StringResource = when (this) {
    StreamAutoPlaySource.ALL_SOURCES ->
        if (pluginsEnabled) Res.string.settings_playback_source_scope_all_sources
        else Res.string.settings_playback_source_scope_all_addons
    StreamAutoPlaySource.INSTALLED_ADDONS_ONLY -> Res.string.settings_playback_source_scope_installed_addons_only
    StreamAutoPlaySource.ENABLED_PLUGINS_ONLY -> Res.string.settings_playback_source_scope_enabled_plugins_only
}

private fun StreamAutoPlaySource.descriptionRes(pluginsEnabled: Boolean): StringResource = when (this) {
    StreamAutoPlaySource.ALL_SOURCES ->
        if (pluginsEnabled) Res.string.settings_playback_source_scope_all_sources_description
        else Res.string.settings_playback_source_scope_all_addons_description
    StreamAutoPlaySource.INSTALLED_ADDONS_ONLY ->
        Res.string.settings_playback_source_scope_installed_addons_only_description
    StreamAutoPlaySource.ENABLED_PLUGINS_ONLY ->
        Res.string.settings_playback_source_scope_enabled_plugins_only_description
}

internal val StreamAutoPlayMode.labelRes: StringResource
    get() = when (this) {
        StreamAutoPlayMode.MANUAL -> Res.string.settings_playback_stream_selection_mode_manual
        StreamAutoPlayMode.FIRST_STREAM -> Res.string.settings_playback_stream_selection_mode_first_stream
        StreamAutoPlayMode.REGEX_MATCH -> Res.string.settings_playback_stream_selection_mode_regex
    }

private val StreamAutoPlayMode.descriptionRes: StringResource
    get() = when (this) {
        StreamAutoPlayMode.MANUAL -> Res.string.settings_playback_stream_selection_mode_manual_description
        StreamAutoPlayMode.FIRST_STREAM -> Res.string.settings_playback_stream_selection_mode_first_stream_description
        StreamAutoPlayMode.REGEX_MATCH -> Res.string.settings_playback_stream_selection_mode_regex_description
    }
