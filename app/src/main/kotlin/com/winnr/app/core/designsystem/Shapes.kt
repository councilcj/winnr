package com.winnr.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Cubic
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

val WinnrShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(42.dp),
)

/** Builds a Compose Path from cubics, fitted into [width] x [height] using the supplied source bounds. */
internal fun List<Cubic>.toFittedPath(bounds: FloatArray, width: Float, height: Float): Path {
    val left = bounds[0]
    val top = bounds[1]
    val bw = (bounds[2] - bounds[0]).coerceAtLeast(1e-4f)
    val bh = (bounds[3] - bounds[1]).coerceAtLeast(1e-4f)
    val sx = width / bw
    val sy = height / bh
    val path = Path()
    if (isEmpty()) return path
    path.moveTo((first().anchor0X - left) * sx, (first().anchor0Y - top) * sy)
    for (c in this) {
        path.cubicTo(
            (c.control0X - left) * sx, (c.control0Y - top) * sy,
            (c.control1X - left) * sx, (c.control1Y - top) * sy,
            (c.anchor1X - left) * sx, (c.anchor1Y - top) * sy,
        )
    }
    path.close()
    return path
}

/** Compose [Shape] backed by an M3E [RoundedPolygon] (any MaterialShapes entry). */
class PolygonShape(private val polygon: RoundedPolygon) : Shape {
    private val bounds: FloatArray = polygon.calculateBounds()
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(polygon.cubics.toFittedPath(bounds, size.width, size.height))
}

/** Shape for a live [Morph] at [progress] 0..1 (e.g. SoftBoom <-> Circle breathing pacer). */
class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    private val bounds: FloatArray = morph.calculateBounds()
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(morph.asCubics(progress).toFittedPath(bounds, size.width, size.height))
}

/** Hero-goal-card container shapes selectable in the Card Customization Studio. */
enum class HeroShape(val label: String, private val polygonProvider: (() -> RoundedPolygon)?) {
    SQUIRCLE("Squircle", null),
    PILL("Pill", { MaterialShapes.Pill }),
    COOKIE9("Cookie 9", { MaterialShapes.Cookie9Sided }),
    COOKIE12("Cookie 12", { MaterialShapes.Cookie12Sided }),
    CLOVER("Clover", { MaterialShapes.Clover4Leaf }),
    BURST("Burst", { MaterialShapes.Burst }),
    SOFT_BURST("Soft Burst", { MaterialShapes.SoftBurst }),
    SOFT_BOOM("Soft Boom", { MaterialShapes.SoftBoom }),
    GEM("Gem", { MaterialShapes.Gem }),
    PUFFY("Puffy", { MaterialShapes.Puffy }),
    FLOWER("Flower", { MaterialShapes.Flower }),
    ARCH("Arch", { MaterialShapes.Arch });

    val polygon: RoundedPolygon? get() = polygonProvider?.invoke()
    val shape: Shape get() = polygon?.let { PolygonShape(it) } ?: RoundedCornerShape(36.dp)

    companion object {
        fun fromKey(key: String): HeroShape = entries.firstOrNull { it.name == key } ?: SQUIRCLE
    }
}

/** 14 rank crests, index-aligned with the sobriety rank ladder (Initiate .. Legend). */
object RankCrests {
    val polygons: List<RoundedPolygon> by lazy {
        listOf(
            MaterialShapes.Circle, MaterialShapes.Triangle, MaterialShapes.Diamond, MaterialShapes.Pentagon,
            MaterialShapes.Cookie4Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Cookie7Sided,
            MaterialShapes.Cookie9Sided, MaterialShapes.Cookie12Sided, MaterialShapes.Clover4Leaf,
            MaterialShapes.Clover8Leaf, MaterialShapes.Burst, MaterialShapes.SoftBurst, MaterialShapes.VerySunny,
        )
    }
    fun shapeFor(rankIndex: Int): Shape = PolygonShape(polygons[rankIndex.coerceIn(0, polygons.lastIndex)])
}

/** Corner radius that springs between resting and pressed states (kinetic shape morphing). */
@Composable
fun rememberPressMorphShape(pressed: Boolean, restingCorner: Dp = 28.dp, pressedCorner: Dp = 12.dp): Shape {
    val radius by animateDpAsState(
        targetValue = if (pressed) pressedCorner else restingCorner,
        animationSpec = WinnrMotion.bouncy(),
        label = "pressCorner",
    )
    return RoundedCornerShape(radius.coerceAtLeast(0.dp))
}
