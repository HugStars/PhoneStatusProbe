package top.hugstars.phonestatus.ui

import android.graphics.Path as AndroidPath
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp

/**
 * 磨砂区域，使用屏幕坐标与圆角半径描述
 */
internal data class BlurRegion(
    val id: Any,
    val bounds: Rect,
    val radius: Float,
    val path: AndroidPath
)

/**
 * 毛玻璃背景状态，由标题栏、底部导航注册需要模糊的屏幕区域
 */
@Stable
class WashBackdropState {
    internal val regions = mutableStateListOf<BlurRegion>()

    /**
     * 更新或注册模糊区域
     * @param id 区域唯一标识
     * @param bounds 区域屏幕坐标
     * @param radius 圆角半径（像素）
     */
    fun update(id: Any, bounds: Rect, radius: Float) {
        if (bounds.width <= 0f || bounds.height <= 0f) {
            remove(id)
            return
        }
        val index = regions.indexOfFirst { it.id == id }
        val existing = regions.getOrNull(index)
        if (existing != null && existing.bounds == bounds && existing.radius == radius) return
        val safeRadius = radius.coerceIn(0f, minOf(bounds.width, bounds.height) / 2f)
        val path = AndroidPath().apply {
            if (safeRadius > 0f) {
                addRoundRect(
                    bounds.left,
                    bounds.top,
                    bounds.right,
                    bounds.bottom,
                    safeRadius,
                    safeRadius,
                    AndroidPath.Direction.CW
                )
            } else {
                addRect(
                    bounds.left,
                    bounds.top,
                    bounds.right,
                    bounds.bottom,
                    AndroidPath.Direction.CW
                )
            }
        }
        val region = BlurRegion(id = id, bounds = bounds, radius = safeRadius, path = path)
        if (index >= 0) {
            regions[index] = region
        } else {
            regions.add(region)
        }
    }

    /**
     * 移除模糊区域
     * @param id 区域唯一标识
     */
    fun remove(id: Any) {
        regions.removeAll { it.id == id }
    }
}

/** 向页面提供全局毛玻璃状态 */
val LocalWashBackdrop = staticCompositionLocalOf<WashBackdropState?> { null }

/**
 * 毛玻璃背景层：把自身内容绘制到 RenderNode，并在已注册区域重绘模糊副本
 * @param state 毛玻璃状态，为空或系统版本不支持时仅普通绘制
 * @param modifier 外层修饰
 * @param content 需要作为背景模糊源的页面内容
 */
@Composable
fun WashBlurLayer(
    state: WashBackdropState?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (state == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S_V2) {
        Box(modifier = modifier, content = content)
        return
    }
    val contentNode = remember { RenderNode("wash_backdrop_content") }
    val blurNodes = remember { mutableMapOf<Any, RenderNode>() }
    Box(
        modifier = modifier.drawWithContent {
            val targetCanvas = drawContext.canvas.nativeCanvas
            if (!targetCanvas.isHardwareAccelerated) {
                drawContent()
                return@drawWithContent
            }
            val activeRegions = state.regions.toList()
            if (activeRegions.isEmpty()) {
                drawContent()
                return@drawWithContent
            }
            val width = size.width.toInt().coerceAtLeast(1)
            val height = size.height.toInt().coerceAtLeast(1)
            contentNode.setPosition(0, 0, width, height)
            val contentCanvas = Canvas(contentNode.beginRecording())
            val scope = this
            draw(scope, layoutDirection, contentCanvas, size) {
                scope.drawContent()
            }
            contentNode.endRecording()
            val contentSave = targetCanvas.save()
            for (region in activeRegions) {
                targetCanvas.clipOutPath(region.path)
            }
            targetCanvas.drawRenderNode(contentNode)
            targetCanvas.restoreToCount(contentSave)

            val blurRadius = 16.dp.toPx()
            val pad = blurRadius * 2f
            val activeIds = HashSet<Any>()
            for (region in activeRegions) {
                activeIds.add(region.id)
                val node = blurNodes.getOrPut(region.id) { RenderNode("wash_backdrop_blur") }
                val left = region.bounds.left - pad
                val top = region.bounds.top - pad
                val recordWidth = (region.bounds.width + pad * 2f).toInt().coerceAtLeast(1)
                val recordHeight = (region.bounds.height + pad * 2f).toInt().coerceAtLeast(1)
                node.setPosition(0, 0, recordWidth, recordHeight)
                node.translationX = left
                node.translationY = top
                node.setRenderEffect(
                    RenderEffect.createBlurEffect(
                        blurRadius,
                        blurRadius,
                        Shader.TileMode.CLAMP
                    )
                )
                val blurCanvas = node.beginRecording()
                blurCanvas.save()
                blurCanvas.translate(-left, -top)
                blurCanvas.drawRenderNode(contentNode)
                blurCanvas.restore()
                node.endRecording()
                val saveCount = targetCanvas.save()
                targetCanvas.clipPath(region.path)
                targetCanvas.drawRenderNode(node)
                targetCanvas.restoreToCount(saveCount)
            }
            val staleIds = blurNodes.keys.filter { it !in activeIds }
            staleIds.forEach { blurNodes.remove(it) }
        },
        content = content
    )
}
