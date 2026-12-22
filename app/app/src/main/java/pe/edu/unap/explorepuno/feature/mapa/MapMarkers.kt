package pe.edu.unap.explorepuno.feature.mapa

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import kotlin.math.hypot

/**
 * Junta los puntos que quedarían encimados en la pantalla. Cada punto entra al primer grupo que tenga
 * a menos de [radius] píxeles; el orden de entrada decide, así el resultado no cambia al redibujar.
 */
fun <T> groupNearby(items: List<T>, radius: Double, position: (T) -> Pair<Double, Double>): List<List<T>> {
    val groups = mutableListOf<Pair<Pair<Double, Double>, MutableList<T>>>()
    items.forEach { item ->
        val (x, y) = position(item)
        val near = groups.firstOrNull { (anchor, _) -> hypot(anchor.first - x, anchor.second - y) < radius }
        if (near != null) near.second += item else groups += (x to y) to mutableListOf(item)
    }
    return groups.map { it.second }
}

/** Dibuja los marcadores del mapa y los guarda, porque el mismo se repite en muchos lugares. */
class MarkerFactory(private val context: Context) {
    private val density = context.resources.displayMetrics.density
    private val cache = mutableMapOf<String, Drawable>()

    private fun dp(value: Float) = value * density

    /** Gota con el ícono de la categoría. La punta queda en el borde de abajo, sobre el lugar. */
    fun place(@DrawableRes icon: Int, color: Int, selected: Boolean): Drawable = cached("p$icon-$color-$selected") {
        val radius = dp(if (selected) 23f else 17f)
        val border = dp(2.5f)
        val margin = dp(3f)
        val tip = radius * 0.5f
        val side = (radius + margin) * 2
        draw(side, side + tip - margin) { canvas ->
            val center = side / 2
            val shape = Path().apply {
                addCircle(center, center, radius, Path.Direction.CW)
                val pointer = Path().apply {
                    moveTo(center - radius * 0.5f, center + radius * 0.8f)
                    lineTo(center, center + radius + tip)
                    lineTo(center + radius * 0.5f, center + radius * 0.8f)
                    close()
                }
                op(pointer, Path.Op.UNION)
            }
            canvas.drawPath(shape, paint(android.graphics.Color.WHITE).apply { setShadowLayer(dp(2f), 0f, dp(1f), SHADOW) })
            canvas.drawCircle(center, center, radius - border, paint(color))
            drawIcon(canvas, icon, center, center, radius * 1.15f)
        }
    }

    /** Varios lugares muy juntos: un círculo con la cantidad. */
    fun group(count: Int, color: Int): Drawable = cached("g$count-$color") {
        val radius = dp(20f)
        val side = (radius + dp(3f)) * 2
        draw(side, side) { canvas ->
            val center = side / 2
            canvas.drawCircle(center, center, radius, paint(color).apply { setShadowLayer(dp(2f), 0f, dp(1f), SHADOW) })
            canvas.drawCircle(center, center, radius - dp(2.5f), paint(android.graphics.Color.WHITE))
            val text = paint(color).apply {
                textSize = dp(16f)
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText(count.toString(), center, center - (text.ascent() + text.descent()) / 2, text)
        }
    }

    /** Parada de un recorrido: círculo del color de su categoría con el número en blanco. */
    fun stop(number: Int, color: Int, selected: Boolean): Drawable = cached("s$number-$color-$selected") {
        val radius = dp(if (selected) 21f else 16f)
        val side = (radius + dp(3f)) * 2
        draw(side, side) { canvas ->
            val center = side / 2
            canvas.drawCircle(center, center, radius, paint(android.graphics.Color.WHITE).apply { setShadowLayer(dp(2f), 0f, dp(1f), SHADOW) })
            canvas.drawCircle(center, center, radius - dp(2.5f), paint(color))
            val text = paint(android.graphics.Color.WHITE).apply {
                textSize = dp(if (selected) 18f else 15f)
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText(number.toString(), center, center - (text.ascent() + text.descent()) / 2, text)
        }
    }

    /** Posición de la persona: un punto azul con halo, que no se confunde con un lugar. */
    fun user(): Drawable = cached("u") {
        val side = dp(56f)
        draw(side, side) { canvas ->
            val center = side / 2
            canvas.drawCircle(center, center, center, paint(USER_BLUE).apply { alpha = 46 })
            canvas.drawCircle(center, center, dp(10f), paint(android.graphics.Color.WHITE).apply { setShadowLayer(dp(2f), 0f, dp(1f), SHADOW) })
            canvas.drawCircle(center, center, dp(7f), paint(USER_BLUE))
        }
    }

    private fun drawIcon(canvas: Canvas, @DrawableRes icon: Int, x: Float, y: Float, size: Float) {
        val drawable = ContextCompat.getDrawable(context, icon)?.mutate() ?: return
        val half = (size / 2).toInt()
        drawable.setTint(android.graphics.Color.WHITE)
        drawable.setBounds((x - half).toInt(), (y - half).toInt(), (x + half).toInt(), (y + half).toInt())
        drawable.draw(canvas)
    }

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun draw(width: Float, height: Float, block: (Canvas) -> Unit): BitmapDrawable {
        val bitmap: Bitmap = createBitmap(width.toInt(), height.toInt())
        block(Canvas(bitmap))
        return bitmap.toDrawable(context.resources)
    }

    private fun cached(key: String, create: () -> Drawable) = cache.getOrPut(key, create)

    private companion object {
        const val SHADOW = 0x55000000
        const val USER_BLUE = 0xFF1E66C8.toInt()
    }
}
