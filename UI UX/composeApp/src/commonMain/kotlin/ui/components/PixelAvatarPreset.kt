package ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import data.profile.UserProfile
import kotlin.math.floor

enum class PixelAvatarPreset(val id: String, val label: String) {
    INITIALS("initials", "Initials"),
    RONIN("pixel_ronin", "Ronin"),
    KITSUNE("pixel_kitsune", "Kitsune"),
    MAGE("pixel_mage", "Mage"),
    CAT("pixel_cat", "Cat"),
    KNIGHT("pixel_knight", "Knight");

    companion object {
        fun fromId(id: String): PixelAvatarPreset =
            entries.firstOrNull { it.id == id } ?: INITIALS
    }
}

/**
 * Renders either the user's initials or a crisp 12x12 pixel-art sprite over [profile.avatarColorHex].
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
        if (preset == PixelAvatarPreset.INITIALS) {
            Text(
                text = profile.initials,
                fontSize = initialsFontSize,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        } else {
            PixelSpriteCanvas(
                preset = preset,
                modifier = Modifier.fillMaxSize(0.76f)
            )
        }
    }
}

@Composable
fun PixelSpriteCanvas(
    preset: PixelAvatarPreset,
    modifier: Modifier = Modifier
) {
    val grid = spriteGridFor(preset)
    val palette = spritePaletteFor(preset)

    Canvas(modifier = modifier) {
        val rows = grid.size
        val cols = grid.firstOrNull()?.length ?: return@Canvas
        val cellW = floor(size.width / cols).coerceAtLeast(1f)
        val cellH = floor(size.height / rows).coerceAtLeast(1f)
        val cell = minOf(cellW, cellH)
        val offsetX = (size.width - cell * cols) * 0.5f
        val offsetY = (size.height - cell * rows) * 0.5f

        for (r in 0 until rows) {
            val row = grid[r]
            for (c in 0 until cols) {
                val ch = row[c]
                val color = palette[ch] ?: continue
                drawRect(
                    color = color,
                    topLeft = Offset(offsetX + c * cell, offsetY + r * cell),
                    size = Size(cell + 0.5f, cell + 0.5f)
                )
            }
        }
    }
}

private fun spriteGridFor(preset: PixelAvatarPreset): List<String> = when (preset) {
    PixelAvatarPreset.RONIN -> listOf(
        "....OOOO....",
        "..OOBBBBOO..",
        ".OBBBBBBBBO.",
        "OOBBBBBBBBOO",
        "..OSSSSSSO..",
        "..OSWKKWSO..",
        "..OSSSSSSO..",
        "...OSSSSO...",
        "..OORRRROO..",
        ".OORRRRRROO.",
        ".OORRRRRROO.",
        "..OOOOOOOO.."
    )
    PixelAvatarPreset.KITSUNE -> listOf(
        ".OO......OO.",
        ".OWO....OWO.",
        ".OWWO..OWWO.",
        "..OWWWWWWO..",
        ".OWWWWWWWWO.",
        ".OWRWWWWWR0.".replace('0', 'O'),
        ".OWKWWWWKWO.",
        ".OWWWKKWWWO.",
        "..OWWWWWWO..",
        "...OWWWWO...",
        "..OORRRROO..",
        "..OOOOOOOO.."
    )
    PixelAvatarPreset.MAGE -> listOf(
        ".....OO.....",
        "....OPPO....",
        "...OPPPPO...",
        "..OPPPPPPO..",
        ".OYYYYYYYYO.",
        "OOPPPPPPPPOO",
        "..OOKKKKOO..",
        "..OKYKKYKO..",
        "..OOKKKKOO..",
        "...OPPPPO...",
        "..OPPPPPPO..",
        "..OOOOOOOO.."
    )
    PixelAvatarPreset.CAT -> listOf(
        ".OO......OO.",
        ".OPO....OPO.",
        ".OPPO..OPPO.",
        "..OKKKKKKO..",
        ".OKKKKKKKKO.",
        ".OKGKKKKGKO.",
        ".OKKKKKKKKO.",
        ".OKKWPPWKKO.",
        "..OKKKKKKO..",
        "..OKKKKKKO..",
        "..OKKKKKKO..",
        "...OOOOOO..."
    )
    PixelAvatarPreset.KNIGHT -> listOf(
        "....OOOO....",
        "...ORRRRO...",
        "..OSSSSSSO..",
        ".OSSSSSSSSO.",
        ".OSKKKKKKSO.",
        ".OSKWWWWKSO.",
        ".OSKKKKKKSO.",
        ".OSSSSSSSSO.",
        "..OSSSSSSO..",
        ".OSSSSSSSSO.",
        ".OSSSSSSSSO.",
        "..OOOOOOOO.."
    )
    PixelAvatarPreset.INITIALS -> emptyList()
}

private fun spritePaletteFor(preset: PixelAvatarPreset): Map<Char, Color> = when (preset) {
    PixelAvatarPreset.RONIN -> mapOf(
        'O' to Color(0xFF0F172A),
        'B' to Color(0xFF94A3B8),
        'S' to Color(0xFFFDE68A),
        'W' to Color(0xFFFFFFFF),
        'K' to Color(0xFF1E293B),
        'R' to Color(0xFFEF4444)
    )
    PixelAvatarPreset.KITSUNE -> mapOf(
        'O' to Color(0xFF1E1B4B),
        'W' to Color(0xFFF8FAFC),
        'R' to Color(0xFFEF4444),
        'K' to Color(0xFF0F172A)
    )
    PixelAvatarPreset.MAGE -> mapOf(
        'O' to Color(0xFF1E1B4B),
        'P' to Color(0xFF7C3AED),
        'Y' to Color(0xFFFACC15),
        'K' to Color(0xFF0F172A)
    )
    PixelAvatarPreset.CAT -> mapOf(
        'O' to Color(0xFF09090B),
        'K' to Color(0xFF27272A),
        'P' to Color(0xFFF472B6),
        'G' to Color(0xFF4ADE80),
        'W' to Color(0xFFE4E4E7)
    )
    PixelAvatarPreset.KNIGHT -> mapOf(
        'O' to Color(0xFF0F172A),
        'S' to Color(0xFFCBD5E1),
        'R' to Color(0xFF38BDF8),
        'K' to Color(0xFF1E293B),
        'W' to Color(0xFFF8FAFC)
    )
    PixelAvatarPreset.INITIALS -> emptyMap()
}
