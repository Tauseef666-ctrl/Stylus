package app.stylus.core.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.stylus.core.ui.utils.roundedShape

enum class ThumbnailRoundness(val dp: Dp) {
    None(0.dp),
    Light(2.dp),
    Medium(8.dp),
    Heavy(12.dp),
    Heavier(16.dp),
    Heaviest(18.dp);

    val shape get() = dp.roundedShape
}

enum class ColorSource {
    Spotify,
    Auto,
    Default,
    Dynamic,
    MaterialYou,
    Midnight,
    Amber,
    Ocean,
    Rose,
    Graphite,
    Crimson,
    Violet,
    Sunset,
    Lime
}

enum class ColorMode {
    System,
    Light,
    Dark
}

enum class Darkness {
    Normal,
    AMOLED,
    PureBlack
}
