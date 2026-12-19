package app.stylus.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.stylus.desktop.ui.StylusApp

fun main(args: Array<String>) {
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
        val windowState = rememberWindowState(width = 1180.dp, height = 800.dp)

        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "Stylus"
        ) {
            StylusApp(
                smokeTest = smokeTest,
                onExit = ::exitApplication
            )
        }
    }
}
