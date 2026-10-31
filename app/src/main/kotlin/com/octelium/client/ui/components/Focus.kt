package com.octelium.client.ui.components

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.octelium.client.ui.theme.OcteliumTheme
import kotlinx.coroutines.launch

class FocusRingIndication(
    private val shape: Shape,
    private val color: Color,
    private val width: Dp = 2.dp,
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        FocusRingNode(interactionSource, shape, color, width)

    override fun equals(other: Any?): Boolean =
        other is FocusRingIndication && other.shape == shape && other.color == color && other.width == width

    override fun hashCode(): Int = (shape.hashCode() * 31 + color.hashCode()) * 31 + width.hashCode()
}

private class FocusRingNode(
    private val interactionSource: InteractionSource,
    private val shape: Shape,
    private val color: Color,
    private val width: Dp,
) : Modifier.Node(), DrawModifierNode {

    private var isFocused = false

    override fun onAttach() {
        coroutineScope.launch {
            val focused = mutableSetOf<FocusInteraction.Focus>()

            interactionSource.interactions.collect { itm ->
                when (itm) {
                    is FocusInteraction.Focus -> focused.add(itm)
                    is FocusInteraction.Unfocus -> focused.remove(itm.focus)
                }

                val next = focused.isNotEmpty()
                if (next != isFocused) {
                    isFocused = next
                    invalidateDraw()
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()

        if (!isFocused) {
            return
        }

        val stroke = width.toPx()
        val outline = shape.createOutline(Size(size.width - stroke, size.height - stroke), layoutDirection, this)

        translate(stroke / 2, stroke / 2) {
            drawOutline(outline, color, style = Stroke(stroke))
        }
    }
}

@Composable
fun rememberFocusRing(shape: Shape): FocusRingIndication {
    val color = OcteliumTheme.colors.focus
    return remember(shape, color) { FocusRingIndication(shape, color) }
}
