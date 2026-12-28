package cn.com.qlutch.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import cn.com.qlutch.app.shell.DarkModeCenter

/**
 * Confirmed dark theme (2026-12-28). Used only when DarkModeCenter.active.
 * Light-theme PublicTone / ShellTone values stay unchanged.
 */
internal object QlutchDarkTheme {
    val page = Color(0xFF171D32)
    val border = Color(0xFF55628A)
    val ink = Color(0xFFF7F8FF)
    val muted = Color(0xFFC2C7E8)
    val primaryStroke = Color(0xFFC2C7E8)
    val scrim = Color(0xFF0B101C)
}

@Composable
internal fun qlutchDarkActive(): Boolean = DarkModeCenter.active

@Composable
internal fun qlutchPage(light: Color): Color =
    if (qlutchDarkActive()) QlutchDarkTheme.page else light

@Composable
internal fun qlutchSurface(light: Color = PublicTone.white): Color =
    if (qlutchDarkActive()) QlutchDarkTheme.page else light

@Composable
internal fun qlutchBorder(light: Color = PublicTone.line): Color =
    if (qlutchDarkActive()) QlutchDarkTheme.border else light

@Composable
internal fun qlutchInk(light: Color = PublicTone.ink): Color =
    if (qlutchDarkActive()) QlutchDarkTheme.ink else light

@Composable
internal fun qlutchMuted(light: Color = PublicTone.muted): Color =
    if (qlutchDarkActive()) QlutchDarkTheme.muted else light
