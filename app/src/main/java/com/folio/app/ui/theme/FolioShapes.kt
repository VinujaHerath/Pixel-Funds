package com.folio.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Shapes
import androidx.compose.material3.toPath
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import java.util.EnumMap

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

object FolioExpressiveShapes {
    val HeroSquircle = RoundedCornerShape(36.dp)
    val BentoPrimaryShape = RoundedCornerShape(
        topStart = 32.dp,
        topEnd = 20.dp,
        bottomStart = 20.dp,
        bottomEnd = 32.dp
    )
    val BentoSecondaryShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 32.dp,
        bottomStart = 32.dp,
        bottomEnd = 20.dp
    )
    val BentoCompactShape = RoundedCornerShape(26.dp)
    val CategoryCardShape = RoundedCornerShape(28.dp)
    val CategoryExpandedShape = RoundedCornerShape(36.dp)
    val FloatingDockShape = CircleShape
}

enum class FolioPolygonKind {
    COOKIE_6,
    SOFT_BURST,
    FLOWER,
    DIAMOND,
    PUFFY_DIAMOND,
    ARCH,
    SUNNY,
    CIRCLE;

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun toRoundedPolygon(): RoundedPolygon = when (this) {
        COOKIE_6 -> MaterialShapes.Cookie6Sided
        SOFT_BURST -> MaterialShapes.SoftBurst
        FLOWER -> MaterialShapes.Flower
        DIAMOND -> MaterialShapes.Diamond
        PUFFY_DIAMOND -> MaterialShapes.PuffyDiamond
        ARCH -> MaterialShapes.Arch
        SUNNY -> MaterialShapes.Sunny
        CIRCLE -> MaterialShapes.Circle
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object FolioPolygonPathCache {
    private val unitPaths = EnumMap<FolioPolygonKind, Path>(FolioPolygonKind::class.java)

    fun unitPath(kind: FolioPolygonKind): Path = synchronized(unitPaths) {
        unitPaths.getOrPut(kind) {
            val poly = kind.toRoundedPolygon()
            Morph(poly, poly).toPath(progress = 0f, path = Path())
        }
    }

    fun scaledPath(
        kind: FolioPolygonKind,
        width: Float,
        height: Float,
        outPath: Path = Path()
    ): Path {
        val unit = unitPath(kind)
        outPath.rewind()
        outPath.addPath(unit)
        val matrix = Matrix()
        matrix.scale(width, height)
        outPath.transform(matrix)
        return outPath
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class FolioPolygonShape(
    private val polygon: RoundedPolygon
) : Shape {
    private val matrix = Matrix()
    private val morph = Morph(polygon, polygon)
    private var cachedSize: Size = Size.Unspecified
    private var cachedOutline: Outline? = null

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        cachedOutline?.let { existing ->
            if (size == cachedSize) return existing
        }
        val path = morph.toPath(progress = 0f, path = Path())
        matrix.reset()
        matrix.scale(size.width, size.height)
        path.transform(matrix)
        val outline = Outline.Generic(path)
        cachedSize = size
        cachedOutline = outline
        return outline
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class MorphingPolygonShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {
    private val matrix = Matrix()
    private var cachedSize: Size = Size.Unspecified
    private var cachedProgress: Float = Float.NaN
    private var cachedOutline: Outline? = null

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val clamped = progress.coerceIn(0f, 1f)
        cachedOutline?.let { existing ->
            if (size == cachedSize && clamped == cachedProgress) return existing
        }
        val path = morph.toPath(progress = clamped, path = Path())
        matrix.reset()
        matrix.scale(size.width, size.height)
        path.transform(matrix)
        val outline = Outline.Generic(path)
        cachedSize = size
        cachedProgress = clamped
        cachedOutline = outline
        return outline
    }
}
