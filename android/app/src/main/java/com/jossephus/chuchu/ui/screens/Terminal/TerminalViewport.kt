package com.jossephus.chuchu.ui.screens.Terminal

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.jossephus.chuchu.ui.terminal.codexDictation
import com.jossephus.chuchu.ui.terminal.ProjectVocabulary
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.jossephus.chuchu.R
import com.jossephus.chuchu.service.terminal.SessionStatus
import com.jossephus.chuchu.data.repository.SettingsRepository
import com.jossephus.chuchu.service.terminal.SessionState
import com.jossephus.chuchu.service.terminal.TabSession
import com.jossephus.chuchu.service.terminal.TerminalSnapshot
import com.jossephus.chuchu.ui.components.ChuButton
import com.jossephus.chuchu.ui.components.ChuButtonVariant
import com.jossephus.chuchu.ui.components.ChuText
import com.jossephus.chuchu.ui.terminal.ChuchuKeyBindings
import com.jossephus.chuchu.ui.terminal.CustomActionModifier
import com.jossephus.chuchu.ui.terminal.GhosttyKeyAction
import com.jossephus.chuchu.ui.terminal.ModifierState
import com.jossephus.chuchu.ui.terminal.TerminalCanvas
import com.jossephus.chuchu.ui.terminal.TerminalCustomAction
import com.jossephus.chuchu.ui.terminal.TerminalCustomKeyGroup
import com.jossephus.chuchu.ui.terminal.TerminalInputView
import com.jossephus.chuchu.ui.terminal.decodeCustomActionValue
import com.jossephus.chuchu.ui.terminal.modifierStateForCustomAction
import com.jossephus.chuchu.ui.theme.ChuColors
import com.jossephus.chuchu.ui.theme.ChuTypography
import com.jossephus.chuchu.ui.theme.GhosttyTheme

@Composable
private fun TerminalCustomActionsFab(
    groups: List<TerminalCustomKeyGroup>,
    onActionClick: (TerminalCustomAction) -> Unit,
    modifier: Modifier = Modifier,
    filteredActions: List<TerminalCustomAction>? = null,
    onClearFilter: () -> Unit = {},
) {
    val colors = ChuColors.current
    val typography = ChuTypography.current
    var expanded by remember { mutableStateOf(filteredActions != null) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    val selectedGroup =
        remember(selectedGroupKey, groups) {
            groups.firstOrNull { it.keyLabel == selectedGroupKey }
        }

    LaunchedEffect(filteredActions) {
        if (filteredActions != null) {
            expanded = true
            selectedGroupKey = null
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (filteredActions != null) {
                    filteredActions.forEach { action ->
                        ChuButton(
                            onClick = {
                                onActionClick(action)
                                expanded = false
                                onClearFilter()
                            },
                            variant = ChuButtonVariant.Outlined,
                            bracketed = true,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            ChuText(action.label, style = typography.label)
                        }
                    }
                    ChuButton(
                        onClick = {
                            expanded = false
                            onClearFilter()
                        },
                        variant = ChuButtonVariant.Ghost,
                        bracketed = true,
                        borderColor = colors.textMuted,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        ChuText("<", style = typography.label, color = colors.textMuted)
                    }
                } else if (selectedGroup == null) {
                    groups.forEach { group ->
                        ChuButton(
                            onClick = {
                                if (group.actions.size == 1) {
                                    onActionClick(group.actions.first())
                                    expanded = false
                                    selectedGroupKey = null
                                } else {
                                    selectedGroupKey = group.keyLabel
                                }
                            },
                            variant = ChuButtonVariant.Outlined,
                            bracketed = true,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            ChuText(group.keyLabel, style = typography.label)
                        }
                    }
                } else {
                    selectedGroup.actions.forEach { action ->
                        ChuButton(
                            onClick = {
                                onActionClick(action)
                                expanded = false
                                selectedGroupKey = null
                            },
                            variant = ChuButtonVariant.Outlined,
                            bracketed = true,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            ChuText(action.label, style = typography.label)
                        }
                    }
                    ChuButton(
                        onClick = { selectedGroupKey = null },
                        variant = ChuButtonVariant.Ghost,
                        bracketed = true,
                        borderColor = colors.textMuted,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        ChuText("<", style = typography.label, color = colors.textMuted)
                    }
                }
            }
        }

        ChuButton(
            onClick = {
                expanded = !expanded
                if (!expanded) {
                    selectedGroupKey = null
                    onClearFilter()
                }
            },
            variant = if (expanded) ChuButtonVariant.Ghost else ChuButtonVariant.Filled,
            bracketed = true,
            borderColor = if (expanded) colors.textMuted else null,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            ChuText(
                if (expanded) "x" else "+",
                style = typography.label,
                color = if (expanded) colors.textMuted else colors.onAccent,
            )
        }
    }
}

@Composable
internal fun TerminalViewport(
    vm: TerminalViewModel,
    ui: TerminalScreenUiState,
    sessionState: SessionState,
    ghosttyTheme: GhosttyTheme?,
    isReconnecting: Boolean,
    duplicateLoading: Boolean,
    tabs: List<TabSession>,
    tabsForHost: List<TabSession>,
    tabMode: TerminalTabMode,
    chuchuKeys: ChuchuKeyBindings,
    // Read on each event: several key or text events can arrive within one frame, before recomposition.
    currentModifierState: () -> ModifierState,
    onModifierUsed: () -> Unit,
    inputViewRef: MutableState<TerminalInputView?>,
    inputMethodManager: InputMethodManager?,
    disableAutocorrect: Boolean,
    menuSize: IntSize,
    onMenuSizeChange: (IntSize) -> Unit,
    hasClipboardText: Boolean,
    onCopySelection: () -> Unit,
    onPaste: () -> Unit,
    requestInputFocus: () -> Unit,
    customKeyGroups: List<TerminalCustomKeyGroup>,
    showCustomActionsFab: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ChuColors.current
    // Read here rather than by the screen, so a new frame of output recomposes only the viewport.
    val liveState by vm.sessionState.collectAsStateWithLifecycle()
    val snapshot = liveState.snapshot ?: return
    val sourceTab by vm.activeTab.collectAsStateWithLifecycle()
    val source = sourceTab
    var vocabulary by remember(source, liveState.status, liveState.handle) { mutableStateOf(ProjectVocabulary.empty) }
    val context = LocalContext.current
    LaunchedEffect(source, liveState.status, liveState.handle) {
        if (source == null || liveState.status != SessionStatus.Connected || !source.spec.transport.supportsSftp) return@LaunchedEffect
        val ime = android.provider.Settings.Secure.getString(context.contentResolver,
            android.provider.Settings.Secure.DEFAULT_INPUT_METHOD)
        if (ime?.substringBefore('/') != "ly.anoma.hex.holiday") return@LaunchedEffect
        // Never block a microphone request or construct a remote path from terminal text.
        while (source === vm.activeTab.value) {
            val state = source.sessionState.value
            if (state.status != SessionStatus.Connected) break
            if (state.snapshot?.codexDictation(state.title, state.pwd)?.projectPath == null) {
                delay(2000)
                continue
            }
            vocabulary = try {
                ProjectVocabulary.parse(source.engine.sftpReadFile(ProjectVocabulary.index, 65536))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ProjectVocabulary.empty
            }
            android.util.Log.d("HerdrDictation", "Loaded projects=${vocabulary.size}")
            delay(60000)
        }
    }
    var contextMenuPosition by remember(sessionState.handle) { mutableStateOf<Offset?>(null) }
    val mouseScope = rememberCoroutineScope()

    Box(modifier = modifier) {
        TerminalCanvas(
            snapshot = snapshot,
            fontSizeSp = ui.terminalFontSizeSp,
            minFontSizeSp = SettingsRepository.MIN_TERMINAL_FONT_SIZE,
            maxFontSizeSp = SettingsRepository.MAX_TERMINAL_FONT_SIZE,
            cursorColor =
                ghosttyTheme?.cursorColor
                    ?: Color.White.copy(alpha = 0.28f),
            cursorTextColor = ghosttyTheme?.cursorText,
            selectionBackgroundColor =
                ghosttyTheme?.selectionBackground
                    ?: colors.accent.copy(alpha = 0.45f),
            selectionForegroundColor =
                ghosttyTheme?.selectionForeground ?: colors.onAccent,
            selection = ui.selection,
            onSelectionChange = { ui.selection = it },
            terminalHandle = sessionState.handle,
            modifier = Modifier.fillMaxSize(),
            onResize = vm::onCanvasSizeChanged,
            onTap = {
                vm.onTerminalTap()
                requestInputFocus()
            },
            onOpenLink = { link ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addCategory(Intent.CATEGORY_BROWSABLE))
                    true
                } catch (_: ActivityNotFoundException) {
                    false
                }
            },
            onPrimaryClick = vm::onPrimaryMouseClick,
            onSecondaryClick = { position, forceLocalMenu ->
                mouseScope.launch {
                    if (forceLocalMenu || !vm.onSecondaryMouseClick(position.x, position.y)) {
                        contextMenuPosition = position
                    }
                }
            },
            onAppSelectionDrag = vm::onAppSelectionDrag,
            onScroll = vm::onScroll,
            onFontSizeChange = { sizeSp -> ui.terminalFontSizeSp = sizeSp },
            onSelectionChanged = { state -> ui.selectionState = state },
        )

        contextMenuPosition?.let { position ->
            TerminalMouseMenu(
                position = position,
                canCopy = ui.selectionState?.text?.isNotEmpty() == true,
                canPaste = hasClipboardText,
                onCopy = onCopySelection,
                onPaste = onPaste,
                onDismiss = {
                    contextMenuPosition = null
                    requestInputFocus()
                },
            )
        }

        TerminalStatusBadges(
            // A released tab reattaching keeps its last screen; say it is catching up.
            // The viewport only draws once there is a snapshot, so Connecting here means reattaching.
            isReattaching = liveState.status == SessionStatus.Connecting,
            isReconnecting = isReconnecting,
            reconnectAttempt = sessionState.reconnectAttempt,
            duplicateLoading = duplicateLoading,
            modifier = Modifier.align(Alignment.TopEnd),
        )

        val selState = ui.selectionState
        if (selState != null) {
            TerminalSelectionOverlay(
                selectionState = selState,
                selection = { ui.selection },
                onSelectionChange = { ui.selection = it },
                menuSize = menuSize,
                onMenuSizeChange = onMenuSizeChange,
                hasClipboardText = hasClipboardText,
                onCopy = onCopySelection,
                onPaste = onPaste,
            )
        }

        TerminalHiddenInput(
            contextForDictation = context@{
                if (ui.showTabSheet || ui.showGlobalTabManager) return@context null
                val tab = vm.activeTab.value ?: return@context null
                val state = tab.sessionState.value
                if (tab.id != vm.activeTabId.value || state.status != SessionStatus.Connected) return@context null
                val dictionary = if (source === tab && state.handle == liveState.handle) vocabulary else ProjectVocabulary.empty
                state.snapshot?.codexDictation(state.title, state.pwd, dictionary)
            },
            inputViewRef = inputViewRef,
            inputMethodManager = inputMethodManager,
            disableAutocorrect = disableAutocorrect,
            onPaste = onPaste,
            onFontZoom = { step ->
                ui.terminalFontSizeSp = (ui.terminalFontSizeSp + step).coerceIn(
                    SettingsRepository.MIN_TERMINAL_FONT_SIZE,
                    SettingsRepository.MAX_TERMINAL_FONT_SIZE,
                )
            },
            onText = { text ->
                if (!chuchuKeys.handleText(text)) {
                    if (text == "\u001b\u007f") {
                        // Write Alt+Backspace together so ESC cannot arrive as a separate key.
                        vm.onTextInput(text)
                    } else {
                        for ((run, runModifierState) in currentModifierState().textRuns(text)) {
                            vm.dispatchTextWithModifierState(run, runModifierState)
                        }
                    }
                    onModifierUsed()
                }
            },
            onKey = { key, codepoint, mods, action, charCode ->
                val forwarded =
                    handleTerminalKey(
                        key,
                        codepoint,
                        mods,
                        action,
                        charCode,
                        ui,
                        tabs,
                        tabsForHost,
                        tabMode,
                        chuchuKeys,
                        currentModifierState(),
                        vm,
                    )
                if (forwarded && action == GhosttyKeyAction.Press) {
                    onModifierUsed()
                }
            },
            onFocusChanged = vm::onFocusChanged,
            modifier = Modifier.align(Alignment.BottomStart).size(1.dp).alpha(0f),
        )

        if (customKeyGroups.isNotEmpty() &&
            (showCustomActionsFab || ui.fabFilteredActions != null)
        ) {
            TerminalCustomActionsFab(
                groups = customKeyGroups,
                onActionClick = { action ->
                    val decoded = decodeCustomActionValue(action.payload)
                    val rawText =
                        decoded.text +
                            if (
                                CustomActionModifier.Enter in
                                    decoded.modifiers
                            )
                                "\n"
                            else ""
                    val actionModifierState =
                        modifierStateForCustomAction(decoded.modifiers)
                    vm.dispatchTextWithModifierState(
                        rawText,
                        actionModifierState,
                    )
                    requestInputFocus()
                },
                modifier =
                    Modifier.align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 12.dp),
                filteredActions = ui.fabFilteredActions,
                onClearFilter = { ui.fabFilteredActions = null },
            )
        }

        ChuchuPrefixHints(
            chuchuKeys = chuchuKeys,
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
        )
    }
}

@Composable
internal fun TerminalStatusBadges(
    isReattaching: Boolean,
    isReconnecting: Boolean,
    reconnectAttempt: Int,
    duplicateLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ChuColors.current
    val typography = ChuTypography.current

    Row(
        modifier = modifier.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isReattaching) {
            ChuText(
                text = stringResource(R.string.session_status_connecting),
                style = typography.labelSmall,
                color = colors.textMuted,
            )
        }
        if (isReconnecting) {
            ChuText(
                text =
                    if (reconnectAttempt > 0) {
                        stringResource(
                            R.string.terminal_reconnecting_attempt,
                            reconnectAttempt,
                        )
                    } else {
                        stringResource(R.string.terminal_reconnecting)
                    },
                style = typography.labelSmall,
                color = colors.error,
            )
        }
        if (duplicateLoading) {
            ChuText(
                text = stringResource(R.string.terminal_preparing_mux),
                style = typography.labelSmall,
                color = colors.textMuted,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChuchuPrefixHints(
    chuchuKeys: ChuchuKeyBindings,
    modifier: Modifier = Modifier,
) {
    val colors = ChuColors.current
    val typography = ChuTypography.current

    androidx.compose.animation.AnimatedVisibility(
        visible = chuchuKeys.isPrefixActive,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .background(colors.surface)
                    .border(1.dp, colors.border)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChuText(
                "⌘",
                style = typography.label,
                color = colors.accent,
                modifier = Modifier.width(24.dp),
            )
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                chuchuKeys.hints().forEach { hint ->
                    ChuText(
                        "${hint.key}: ${hint.description}",
                        style = typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TerminalMouseMenu(
    position: Offset,
    canCopy: Boolean,
    canPaste: Boolean,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ChuColors.current
    val typography = ChuTypography.current
    val positionProvider = remember(position) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset = IntOffset(
                (anchorBounds.left + position.x.roundToInt()).coerceIn(
                    0, (windowSize.width - popupContentSize.width).coerceAtLeast(0),
                ),
                (anchorBounds.top + position.y.roundToInt()).coerceIn(
                    0, (windowSize.height - popupContentSize.height).coerceAtLeast(0),
                ),
            )
        }
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(Modifier.width(140.dp).background(colors.background).border(1.dp, colors.border).padding(4.dp)) {
            ChuButton(
                onClick = {
                    onCopy()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = canCopy,
                variant = ChuButtonVariant.Ghost,
            ) {
                ChuText(stringResource(R.string.action_copy), style = typography.label)
            }
            ChuButton(
                onClick = {
                    onPaste()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = canPaste,
                variant = ChuButtonVariant.Ghost,
            ) {
                ChuText(stringResource(R.string.action_paste), style = typography.label)
            }
        }
    }
}
