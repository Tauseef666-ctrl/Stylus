package app.stylus.desktop

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.stylus.desktop.ui.StylusApp

fun main(args: Array<String>) {
    if (handleVersion(args)) return
    if (handleSearch(args)) return
    if (handleRadio(args)) return
    if (handleRelated(args)) return
    if (handleLyrics(args)) return
    if (handleResolve(args)) return
    if (handleLibraryScan(args)) return
    if (handleDownload(args)) return
    if (handleTools(args)) return
    if (handleMprisSmoke(args)) return
    if (handleYtDlp(args)) return
    if (handleMprisPlay(args)) return
    if (handlePlay(args)) return

    startGui(smokeTest = args.contains("--smoke-test"))
}

private fun startGui(smokeTest: Boolean) {
    application {
        val windowState = rememberWindowState(width = 1320.dp, height = 840.dp)
        val windowRef = remember { mutableStateOf<ComposeWindow?>(null) }
        var trayAvailable by remember { mutableStateOf(false) }

        Window(
            onCloseRequest = {
                if (trayAvailable) {
                    windowRef.value?.isVisible = false
                } else {
                    exitApplication()
                }
            },
            state = windowState,
            title = "${DesktopInfo.APP_NAME} ${DesktopInfo.version}"
        ) {
            SideEffect { windowRef.value = window }

            StylusApp(
                smokeTest = smokeTest,
                onExit = ::exitApplication,
                onTrayAvailability = { trayAvailable = it },
                onShowWindow = {
                    window.isVisible = true
                    window.toFront()
                }
            )
        }
    }
}
