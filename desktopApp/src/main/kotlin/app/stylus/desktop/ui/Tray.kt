package app.stylus.desktop.ui

import java.awt.Color
import java.awt.Font
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.RenderingHints
import java.awt.SystemTray
import java.awt.TrayIcon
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
    val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val graphics = image.createGraphics()
    try {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        graphics.color = Color(0x8A, 0xB4, 0xF8)
        graphics.fillRoundRect(0, 0, size, size, 18, 18)
        graphics.color = Color(0x0F, 0x12, 0x16)
        graphics.font = Font(Font.SANS_SERIF, Font.BOLD, 42)
        val metrics = graphics.fontMetrics
        graphics.drawString(
            "S",
            (size - metrics.stringWidth("S")) / 2,
            (size - metrics.height) / 2 + metrics.ascent
        )
    } finally {
        graphics.dispose()
    }
    return image
}
