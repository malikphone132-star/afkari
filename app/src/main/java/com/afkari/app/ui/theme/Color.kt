package com.afkari.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

@Immutable
data class AfkariPalette(
    val isDark: Boolean,
    val canvasTop: Color,
    val canvasBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardFlat: Color,
    val cardOverdueTop: Color,
    val cardOverdueBottom: Color,
    val wellTop: Color,
    val wellMid: Color,
    val wellBottom: Color,
    val dockTop: Color,
    val dockBottom: Color,
    val shadowWarm: Color,
    val shadowSoft: Color,
    val highlightLight: Color,
    val borderWarm: Color,
    val sageStart: Color,
    val sageDeep: Color,
    val sageMid: Color,
    val peachEnd: Color,
    val audioSage: Color,
    val audioMid: Color,
    val audioTerracotta: Color,
    val honeyTop: Color,
    val honeyBottom: Color,
    val honeyAccent: Color,
    val honeyInk: Color,
    val honeyButtonTop: Color,
    val honeyButtonBottom: Color,
    val offlinePillBg: Color,
    val offlinePillBottom: Color,
    val offlinePillInk: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val notificationRed: Color,
    val dangerBg: Color,
    val dangerInk: Color,
    val tagChipBg: Color,
    val tagChipInk: Color,
    val recorderTop: Color,
    val recorderBottom: Color
)

val LightAfkariPalette = AfkariPalette(
    isDark = false,
    canvasTop = Color(0xFFFAF4EC),
    canvasBottom = Color(0xFFF3E7D8),
    cardTop = Color(0xFFFEFAF5),
    cardBottom = Color(0xFFF5ECE0),
    cardFlat = Color(0xFFFAF4EC),
    cardOverdueTop = Color(0xFFFFFBF4),
    cardOverdueBottom = Color(0xFFF8E8CE),
    wellTop = Color(0xFFE7DBC9),
    wellMid = Color(0xFFEFE5D7),
    wellBottom = Color(0xFFF6EFE6),
    dockTop = Color(0xFFFDF8F1),
    dockBottom = Color(0xFFF2E6D6),
    shadowWarm = Color(0xFFCCB59B),
    shadowSoft = Color(0xFFDCC9B2),
    highlightLight = Color(0xFFFFFFFF),
    borderWarm = Color(0xFFE6D9C7),
    sageStart = Color(0xFF81B598),
    sageDeep = Color(0xFF5D9275),
    sageMid = Color(0xFFBEC09A),
    peachEnd = Color(0xFFE3AF80),
    audioSage = Color(0xFF85B298),
    audioMid = Color(0xFFB5A78A),
    audioTerracotta = Color(0xFFCC9171),
    honeyTop = Color(0xFFFDEBD0),
    honeyBottom = Color(0xFFF7DAB0),
    honeyAccent = Color(0xFFE09336),
    honeyInk = Color(0xFF5A3D17),
    honeyButtonTop = Color(0xFFFFF5E4),
    honeyButtonBottom = Color(0xFFF6DFB7),
    offlinePillBg = Color(0xFFF5E5CC),
    offlinePillBottom = Color(0xFFEFDAB7),
    offlinePillInk = Color(0xFF7B5D38),
    inkPrimary = Color(0xFF2D251E),
    inkSecondary = Color(0xFF74665A),
    inkTertiary = Color(0xFF9E8F81),
    notificationRed = Color(0xFFE05D50),
    dangerBg = Color(0xFFFAE4E0),
    dangerInk = Color(0xFFC45143),
    tagChipBg = Color(0xFFF1E4D1),
    tagChipInk = Color(0xFF735737),
    recorderTop = Color(0xFFFFF5EE),
    recorderBottom = Color(0xFFF6E0D3)
)

val DarkAfkariPalette = AfkariPalette(
    isDark = true,
    canvasTop = Color(0xFF1D1814),
    canvasBottom = Color(0xFF14100D),
    cardTop = Color(0xFF2B231D),
    cardBottom = Color(0xFF221C17),
    cardFlat = Color(0xFF261F1A),
    cardOverdueTop = Color(0xFF352A1D),
    cardOverdueBottom = Color(0xFF292016),
    wellTop = Color(0xFF14100D),
    wellMid = Color(0xFF1A1511),
    wellBottom = Color(0xFF241E19),
    dockTop = Color(0xFF2E2620),
    dockBottom = Color(0xFF211B16),
    shadowWarm = Color(0xFF090705),
    shadowSoft = Color(0xFF0E0B08),
    highlightLight = Color(0xFF473A2F),
    borderWarm = Color(0xFF3E3228),
    sageStart = Color(0xFF6B9E83),
    sageDeep = Color(0xFF8BC4A5),
    sageMid = Color(0xFF9AA37F),
    peachEnd = Color(0xFFC9946A),
    audioSage = Color(0xFF5D8A72),
    audioMid = Color(0xFF7B735E),
    audioTerracotta = Color(0xFFA06B50),
    honeyTop = Color(0xFF42321B),
    honeyBottom = Color(0xFF332614),
    honeyAccent = Color(0xFFF0AD4E),
    honeyInk = Color(0xFFFBE3B8),
    honeyButtonTop = Color(0xFF594222),
    honeyButtonBottom = Color(0xFF463319),
    offlinePillBg = Color(0xFF382D20),
    offlinePillBottom = Color(0xFF2E2419),
    offlinePillInk = Color(0xFFE7C798),
    inkPrimary = Color(0xFFF3EBE1),
    inkSecondary = Color(0xFFBBAEA0),
    inkTertiary = Color(0xFF8E8072),
    notificationRed = Color(0xFFFF7265),
    dangerBg = Color(0xFF442521),
    dangerInk = Color(0xFFF28B7F),
    tagChipBg = Color(0xFF3A3026),
    tagChipInk = Color(0xFFE0C59E),
    recorderTop = Color(0xFF3A2821),
    recorderBottom = Color(0xFF2B1D17)
)

/**
 * Snapshot-observable active palette so toggling Light/Dark mode recomposes every
 * surface, shadow, and text color immediately without restarting the app.
 */
object AfkariColors {
    var activePalette by mutableStateOf(LightAfkariPalette)

    val isDark: Boolean get() = activePalette.isDark
    val CanvasTop: Color get() = activePalette.canvasTop
    val CanvasBottom: Color get() = activePalette.canvasBottom
    val CardTop: Color get() = activePalette.cardTop
    val CardBottom: Color get() = activePalette.cardBottom
    val CardFlat: Color get() = activePalette.cardFlat
    val CardOverdueTop: Color get() = activePalette.cardOverdueTop
    val CardOverdueBottom: Color get() = activePalette.cardOverdueBottom
    val WellTop: Color get() = activePalette.wellTop
    val WellBackground: Color get() = activePalette.wellMid
    val WellBottom: Color get() = activePalette.wellBottom
    val DockTop: Color get() = activePalette.dockTop
    val DockBottom: Color get() = activePalette.dockBottom
    val DockBackground: Color get() = activePalette.dockTop

    val ShadowWarm: Color get() = activePalette.shadowWarm
    val ShadowSoft: Color get() = activePalette.shadowSoft
    val HighlightLight: Color get() = activePalette.highlightLight
    val BorderWarm: Color get() = activePalette.borderWarm

    val SageStart: Color get() = activePalette.sageStart
    val SageDeep: Color get() = activePalette.sageDeep
    val SageMid: Color get() = activePalette.sageMid
    val PeachEnd: Color get() = activePalette.peachEnd

    val AudioSage: Color get() = activePalette.audioSage
    val AudioMid: Color get() = activePalette.audioMid
    val AudioTerracotta: Color get() = activePalette.audioTerracotta

    val HoneyTop: Color get() = activePalette.honeyTop
    val HoneyBottom: Color get() = activePalette.honeyBottom
    val HoneyAccent: Color get() = activePalette.honeyAccent
    val HoneyInk: Color get() = activePalette.honeyInk
    val HoneyButtonTop: Color get() = activePalette.honeyButtonTop
    val HoneyButtonBottom: Color get() = activePalette.honeyButtonBottom

    val OfflinePillBg: Color get() = activePalette.offlinePillBg
    val OfflinePillBottom: Color get() = activePalette.offlinePillBottom
    val OfflinePillInk: Color get() = activePalette.offlinePillInk

    val InkPrimary: Color get() = activePalette.inkPrimary
    val InkSecondary: Color get() = activePalette.inkSecondary
    val InkTertiary: Color get() = activePalette.inkTertiary

    val NotificationRed: Color get() = activePalette.notificationRed
    val DangerBg: Color get() = activePalette.dangerBg
    val DangerInk: Color get() = activePalette.dangerInk
    val TagChipBg: Color get() = activePalette.tagChipBg
    val TagChipInk: Color get() = activePalette.tagChipInk
    val RecorderTop: Color get() = activePalette.recorderTop
    val RecorderBottom: Color get() = activePalette.recorderBottom
}
