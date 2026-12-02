package ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import data.profile.UserProfile
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import panelreader.composeapp.generated.resources.Res
import panelreader.composeapp.generated.resources.avatar_cat
import panelreader.composeapp.generated.resources.avatar_dragon
import panelreader.composeapp.generated.resources.avatar_kitsune
import panelreader.composeapp.generated.resources.avatar_knight
import panelreader.composeapp.generated.resources.avatar_mage
import panelreader.composeapp.generated.resources.avatar_mecha
import panelreader.composeapp.generated.resources.avatar_ronin
import panelreader.composeapp.generated.resources.avatar_shinobi

enum class PixelAvatarPreset(
    val id: String,
    val label: String,
    val drawable: DrawableResource? = null
) {
    INITIALS("initials", "Initials", null),
    KNIGHT("pixel_knight", "Knight", Res.drawable.avatar_knight),
    RONIN("pixel_ronin", "Ronin", Res.drawable.avatar_ronin),
    KITSUNE("pixel_kitsune", "Kitsune", Res.drawable.avatar_kitsune),
    MAGE("pixel_mage", "Mage", Res.drawable.avatar_mage),
    CAT("pixel_cat", "Cat", Res.drawable.avatar_cat),
    SHINOBI("pixel_shinobi", "Shinobi", Res.drawable.avatar_shinobi),
    DRAGON("pixel_dragon", "Dragon", Res.drawable.avatar_dragon),
    MECHA("pixel_mecha", "Mecha", Res.drawable.avatar_mecha);

    companion object {
        fun fromId(id: String): PixelAvatarPreset =
            entries.firstOrNull { it.id == id } ?: INITIALS
    }
}

/**
 * Renders either the user's initials or a 16-bit pixel-art avatar over [profile.avatarColorHex].
 */
@Composable
fun ProfileAvatarContent(
    profile: UserProfile,
    initialsFontSize: TextUnit = 28.sp,
    modifier: Modifier = Modifier
) {
    val preset = PixelAvatarPreset.fromId(profile.avatarId)
    Box(
        modifier = modifier.background(Color(profile.avatarColorHex)),
        contentAlignment = Alignment.Center
    ) {
        val drawable = preset.drawable
        if (drawable == null) {
            Text(
                text = profile.initials,
                fontSize = initialsFontSize,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        } else {
            Image(
                painter = painterResource(drawable),
                contentDescription = preset.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(0.86f)
            )
        }
    }
}
