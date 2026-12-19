package app.stylus.desktop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.stylus.desktop.ui.theme.StylusTheme

internal enum class DesktopView(val label: String) {
    Search("Search"),
    Library("Library"),
    Playlists("Playlists")
}

@Composable
internal fun NavigationTabs(
    theme: StylusTheme,
    selectedView: DesktopView,
    onSelectView: (DesktopView) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DesktopView.entries.forEach { view ->
            val selected = view == selectedView
            Surface(
                color = if (selected) theme.accent else theme.panel,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.clickable { onSelectView(view) }
            ) {
                Text(
                    text = view.label,
                    color = if (selected) theme.background else theme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}
