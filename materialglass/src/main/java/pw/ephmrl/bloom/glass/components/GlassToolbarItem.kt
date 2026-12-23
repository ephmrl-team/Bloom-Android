package pw.ephmrl.bloom.glass.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.lerp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * One of the toolbar pill's buttons, for [GlassHorizontalFloatingToolbar]'s
 * content. The selected one sits on a solid pill (not glass) in
 * [selectedContainerColor], and the pill slides over to whichever item is
 * selected next, like navigation bars. Icons are in [contentColor], turning
 * [selectedContentColor] as the pill covers them. Touching down and dragging
 * across the items selects each one the finger crosses into.
 *
 * @param content the icon, usually an [Icon] without its own tint.
 */
@Composable
fun GlassToolbarItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    contentColor: Color = LocalContentColor.current,
    content: @Composable () -> Unit,
) {
    val d = GlassFloatingToolbarDefaults
    val selection = LocalToolbarSelection.current
    val width by animateDpAsState(if (selected) d.SelectedItemWidth else d.ItemWidth, d.ItemWidthSpec)
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val entry = remember { ToolbarItemEntry() }
    val currentOnClick by rememberUpdatedState(onClick)
    DisposableEffect(selection) {
        entry.onClick = { currentOnClick() }
        selection?.items?.add(entry)
        onDispose { selection?.items?.remove(entry) }
    }
    val wasSelected = remember { booleanArrayOf(false) }
    SideEffect {
        if (selected && selection != null) {
            selection.color = selectedContainerColor
            // Laid out as it was before the selection: right for telling
            // which way the pill has to go.
            val current = coordinates[0]?.let { selection.boundsOf(it) }
            if (!wasSelected[0] && current != null) {
                selection.rightward = current.center.x > (selection.left.value + selection.right.value) / 2f
            }
            // Also here: a selection change alone lays nothing out again.
            current?.let { selection.target = it }
        }
        wasSelected[0] = selected
    }
    // How much of this item the pill covers, 0 to 1.
    val coverage = if (selection == null || !selection.shown) {
        if (selected) 1f else 0f
    } else {
        bounds?.let { b ->
            val overlap = minOf(b.right, selection.right.value) - maxOf(b.left, selection.left.value)
            (overlap / b.width).coerceIn(0f, 1f)
        } ?: 0f
    }
    Box(
        modifier = modifier
            .size(width, d.ItemHeight)
            .onGloballyPositioned { item ->
                coordinates[0] = item
                val b = selection?.boundsOf(item) ?: return@onGloballyPositioned
                bounds = b
                entry.bounds = b
                if (selected) selection.target = b
            }
            .clip(CircleShape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = null,
                indication = ripple(),
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides lerp(contentColor, selectedContentColor, coverage),
            content = content,
        )
    }
}
