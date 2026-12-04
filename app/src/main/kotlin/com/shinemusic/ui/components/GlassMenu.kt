package com.shinemusic.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.shinemusic.ui.theme.isDark

// ------------------------------------------------------------------------------------------
//  Liquid-glass menus & dialogs
// ------------------------------------------------------------------------------------------

private class MenuPlacement { var up = false }

private class AnchoredMenuPosition(
    private val placement: MenuPlacement,
    private val marginPx: Int,
    private val gapPx: Int,
    private val padPx: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        // content has [pad] of transparent room around it for the shadow
        val visibleW = popupContentSize.width - padPx * 2
        val visibleH = popupContentSize.height - padPx * 2
        var x = anchorBounds.right - visibleW - padPx
        x = x.coerceIn(marginPx - padPx, maxOf(marginPx - padPx, windowSize.width - visibleW - marginPx - padPx))

        val below = anchorBounds.bottom + gapPx - padPx
        val above = anchorBounds.top - gapPx - visibleH - padPx
        val fitsBelow = below + padPx + visibleH <= windowSize.height - marginPx
        val up = !fitsBelow && above + padPx >= marginPx
        placement.up = up
        val y = if (up) above else below
        return IntOffset(x, y)
    }
}

/**
 * Drop-in replacement for DropdownMenu: a floating liquid-glass card that springs open from the
 * button, flips upward when there is no room below (e.g. the player's bottom row) and
 * dismisses on outside tap / back. Put it inside the same Box as the button that opens it.
 */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "glassMenu"
    )
    if (!expanded && progress < 0.01f) return

    val cs = MaterialTheme.colorScheme
    val dark = cs.isDark
    val density = LocalDensity.current
    val pad = 16.dp
    val placement = remember { MenuPlacement() }
    val provider = remember(density) {
        with(density) { AnchoredMenuPosition(placement, 12.dp.roundToPx(), 6.dp.roundToPx(), pad.roundToPx()) }
    }
    val shape = RoundedCornerShape(22.dp)

    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            Modifier
                .padding(pad)
                .graphicsLayer {
                    val s = 0.80f + 0.20f * progress
                    scaleX = s; scaleY = s
                    alpha = progress.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0.92f, if (placement.up) 1f else 0f)
                }
        ) {
            CompositionLocalProvider(LocalContentColor provides cs.onSurface) {
                Column(
                    modifier
                        .widthIn(min = 196.dp, max = 240.dp)
                        .width(IntrinsicSize.Max)
                        .shadow(
                            elevation = 22.dp, shape = shape, clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.55f),
                            spotColor = if (dark) cs.primary.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.40f)
                        )
                        .glass(
                            shape = shape,
                            strength = 1.1f,
                            ios = true,
                            scrim = if (dark) 0.66f else 0.50f,
                            wash = Brush.linearGradient(
                                listOf(cs.primary.copy(alpha = if (dark) 0.20f else 0.14f), Color.Transparent, cs.tertiary.copy(alpha = if (dark) 0.12f else 0.10f))
                            )
                        )
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    content = content
                )
            }
        }
    }
}

/** One row of a [GlassMenu]: tinted icon bubble + label, springy press feedback. */
@Composable
fun GlassMenuItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.96f else 1f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "itemPress"
    )
    val accent = if (destructive) cs.error else cs.primary
    val fg = if (destructive) cs.error else cs.onSurface
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(38.dp)
            .graphicsLayer { scaleX = s; scaleY = s; alpha = if (enabled) 1f else 0.45f }
            .clip(shape)
            .background(if (pressed) accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = accent)
        Spacer(Modifier.width(10.dp))
        Text(
            text, Modifier.weight(1f).padding(end = 8.dp),
            style = MaterialTheme.typography.titleSmall, color = fg,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassMenuDivider() {
    Box(
        Modifier.padding(horizontal = 12.dp, vertical = 2.dp).fillMaxWidth().height(0.5.dp)
            .background(Color.White.copy(alpha = if (MaterialTheme.colorScheme.isDark) 0.18f else 0.55f))
    )
}

// ------------------------------------------------------------------------------------------
//  Dialogs
// ------------------------------------------------------------------------------------------

/**
 * Call inside a Compose Dialog: dims the screen softly and (Android 12+) really blurs whatever
 * is behind the dialog window, so the glass card has something frosted to sit on.
 */
@Composable
fun GlassDialogWindowEffect(blurRadius: Int = 28, dim: Float = 0.30f) {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        try {
            window.setDimAmount(dim)
            if (Build.VERSION.SDK_INT >= 31) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                val lp = window.attributes
                lp.blurBehindRadius = blurRadius
                window.attributes = lp
            }
        } catch (_: Throwable) { }
    }
}

/** Liquid-glass AlertDialog with the same parameters as Material's AlertDialog. */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.isDark
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val p by animateFloatAsState(
        if (shown) 1f else 0f, spring(dampingRatio = 0.72f, stiffness = 380f), label = "dialogIn"
    )
    val shape = RoundedCornerShape(32.dp)

    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassDialogWindowEffect()
        Box(
            Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 380.dp)
                .graphicsLayer {
                    val s = 0.86f + 0.14f * p
                    scaleX = s; scaleY = s; alpha = p.coerceIn(0f, 1f)
                }
        ) {
            CompositionLocalProvider(LocalContentColor provides cs.onSurface) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                    Column(
                        modifier
                            .shadow(
                                28.dp, shape, clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.6f),
                                spotColor = if (dark) cs.primary.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.4f)
                            )
                            .glass(
                                shape = shape, strength = 1.1f,
                                scrim = if (dark) 0.70f else 0.55f,
                                wash = Brush.linearGradient(
                                    listOf(cs.primary.copy(alpha = if (dark) 0.22f else 0.14f), Color.Transparent, cs.tertiary.copy(alpha = if (dark) 0.14f else 0.10f))
                                )
                            )
                            .padding(start = 24.dp, end = 16.dp, top = 24.dp, bottom = 14.dp)
                    ) {
                        if (title != null) {
                            ProvideTextStyle(MaterialTheme.typography.titleLarge) {
                                Box(Modifier.padding(end = 8.dp)) { title() }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        if (text != null) {
                            CompositionLocalProvider(LocalContentColor provides cs.onSurfaceVariant) {
                                Box(Modifier.padding(end = 8.dp)) { text() }
                            }
                            Spacer(Modifier.height(14.dp))
                        } else Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            if (dismissButton != null) { dismissButton(); Spacer(Modifier.width(4.dp)) }
                            confirmButton()
                        }
                    }
                }
            }
        }
    }
}
