package com.nuvio.app.features.player.desktop

import androidx.compose.ui.window.WindowPlacement
import java.awt.Frame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopAppFullscreenTest {
    @Test
    fun `native fullscreen exit lets the window listener restore placement`() {
        val updates = mutableListOf<String>()

        applyMacosComposeFullscreenExit(
            restorePlacement = WindowPlacement.Maximized,
            requestNativeFullscreenExit = {
                updates += "native"
                true
            },
            clearComposeFullscreen = { updates += "compose" },
            setStatePlacement = { updates += "state:$it" },
        )

        assertEquals(listOf("native"), updates)
    }

    @Test
    fun `compose fallback clears fullscreen before restoring maximized placement`() {
        val updates = mutableListOf<Pair<String, WindowPlacement>>()

        applyMacosComposeFullscreenExit(
            restorePlacement = WindowPlacement.Maximized,
            requestNativeFullscreenExit = { false },
            clearComposeFullscreen = { updates += "compose" to WindowPlacement.Floating },
            setStatePlacement = { updates += "state" to it },
        )

        assertEquals(
            listOf(
                "compose" to WindowPlacement.Floating,
                "state" to WindowPlacement.Maximized,
            ),
            updates,
        )
    }

    @Test
    fun `fullscreen cannot be restored as its own exit placement`() {
        val updates = mutableListOf<Pair<String, WindowPlacement>>()

        applyMacosComposeFullscreenExit(
            restorePlacement = WindowPlacement.Fullscreen,
            requestNativeFullscreenExit = { false },
            clearComposeFullscreen = { updates += "compose" to WindowPlacement.Floating },
            setStatePlacement = { updates += "state" to it },
        )

        assertEquals(
            listOf(
                "compose" to WindowPlacement.Floating,
                "state" to WindowPlacement.Floating,
            ),
            updates,
        )
    }

    @Test
    fun `windows fullscreen exit from maximized restores MAXIMIZED_BOTH directly without NORMAL bounce`() {
        val extendedStates = mutableListOf<Int>()
        val placements = mutableListOf<WindowPlacement>()

        applyWindowsFullscreenExit(
            wasMaximized = true,
            setExtendedState = { extendedStates += it },
            setStatePlacement = { placements += it },
        )

        assertEquals(listOf(java.awt.Frame.MAXIMIZED_BOTH), extendedStates)
        assertEquals(listOf(WindowPlacement.Maximized), placements)
    }

    @Test
    fun `windows fullscreen exit from floating restores NORMAL and Floating`() {
        val extendedStates = mutableListOf<Int>()
        val placements = mutableListOf<WindowPlacement>()

        applyWindowsFullscreenExit(
            wasMaximized = false,
            setExtendedState = { extendedStates += it },
            setStatePlacement = { placements += it },
        )

        assertEquals(listOf(java.awt.Frame.NORMAL), extendedStates)
        assertEquals(listOf(WindowPlacement.Floating), placements)
    }

    @Test
    fun `windows maximized check recognizes MAXIMIZED_BOTH bitmask even with other state bits`() {
        assertTrue(
            isWindowsWindowMaximized(
                extendedState = Frame.MAXIMIZED_BOTH or Frame.ICONIFIED,
                placement = WindowPlacement.Floating,
            ),
        )
        assertTrue(
            isWindowsWindowMaximized(
                extendedState = Frame.NORMAL,
                placement = WindowPlacement.Maximized,
            ),
        )
        assertFalse(
            isWindowsWindowMaximized(
                extendedState = Frame.MAXIMIZED_HORIZ,
                placement = WindowPlacement.Floating,
            ),
        )
    }
}
