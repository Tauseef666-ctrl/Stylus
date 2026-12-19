package app.stylus.desktop.ui

import java.awt.Color
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.RenderingHints
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.geom.Area
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage

/**
 * Native tray controls for desktop. Returns null when the platform has no
 * system tray (headless CI, minimal Linux sessions), so the window then keeps
 * its normal close-to-exit behavior.
 */
internal fun installStylusTray(
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onShow: () -> Unit,
    onQuit: () -> Unit
): TrayIcon? {
    if (!SystemTray.isSupported()) return null

    val menu = PopupMenu().apply {
        add(MenuItem("Stylus").apply { isEnabled = false })
        addSeparator()
        add(MenuItem("Play / Pause").apply { addActionListener { onToggle() } })
        add(MenuItem("Next").apply { addActionListener { onNext() } })
        add(MenuItem("Previous").apply { addActionListener { onPrevious() } })
        addSeparator()
        add(MenuItem("Show Stylus").apply { addActionListener { onShow() } })
        add(MenuItem("Quit").apply { addActionListener { onQuit() } })
    }

    val icon = TrayIcon(trayImage(), "Stylus", menu).apply {
        isImageAutoSize = true
        addActionListener { onShow() }
    }

    return runCatching {
        SystemTray.getSystemTray().add(icon)
        icon
    }.getOrNull()
}

private fun trayImage(): BufferedImage {
    val size = 64
    val scale = size / 246.0
    val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val graphics = image.createGraphics()
    try {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        graphics.color = Color.WHITE
        graphics.fill(
            RoundRectangle2D.Double(0.0, 0.0, size.toDouble(), size.toDouble(), 23.5, 23.5)
        )

        val mark = Area()
        trayRings.forEach { ring ->
            val outer = RoundRectangle2D.Double(
                ring[0] * scale,
                ring[1] * scale,
                ring[2] * scale,
                ring[3] * scale,
                ring[4] * 2 * scale,
                ring[4] * 2 * scale
            )
            val inner = RoundRectangle2D.Double(
                ring[5] * scale,
                ring[6] * scale,
                ring[7] * scale,
                ring[8] * scale,
                ring[9] * 2 * scale,
                ring[9] * 2 * scale
            )
            mark.add(Area(outer).apply { subtract(Area(inner)) })
        }
        graphics.color = Color.BLACK
        graphics.fill(mark)
    } finally {
        graphics.dispose()
    }
    return image
}

private val trayRings = listOf(
    doubleArrayOf(54.5, 56.5, 44.0, 45.0, 14.0, 65.5, 67.5, 22.0, 22.0, 4.0),
    doubleArrayOf(144.5, 19.5, 82.0, 82.0, 24.0, 158.5, 33.5, 54.0, 54.0, 10.0),
    doubleArrayOf(90.5, 89.5, 65.0, 67.0, 19.0, 102.5, 101.5, 41.0, 43.0, 8.0),
    doubleArrayOf(20.5, 143.5, 81.0, 81.0, 24.0, 34.5, 157.5, 53.0, 53.0, 10.0),
    doubleArrayOf(146.5, 143.5, 55.0, 57.0, 18.0, 157.5, 154.5, 33.0, 35.0, 8.0)
)
