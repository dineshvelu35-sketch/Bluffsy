package com.bluffsy.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun Btn(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    bg: Color = pal().pri,
    fg: Color = pal().onPri,
    tall: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier.alpha(if (enabled) 1f else 0.42f).heightIn(min = if (tall) 66.dp else 58.dp).clip(RoundedCornerShape(16.dp)).background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp))
        }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun OutlineBtn(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val p = pal()
    Row(
        modifier.heightIn(min = 54.dp).clip(RoundedCornerShape(16.dp)).border(BorderStroke(2.dp, p.line), RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = p.ink, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
        }
        Text(text, color = p.ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun TopBar(title: String, close: Boolean = false, onBack: (() -> Unit)?) {
    val p = pal()
    Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            Box(
                Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onBack)
                    .semantics { contentDescription = if (close) "Leave game" else "Back" },
                contentAlignment = Alignment.Center,
            ) { Icon(if (close) Ic.close else Ic.back, null, tint = p.ink) }
        } else Spacer(Modifier.width(12.dp))
        Text(
            title, style = if (close) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            color = if (close) p.mute else p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ListRow(icon: ImageVector?, title: String, sub: String? = null, chevron: Boolean = true, trailing: (@Composable RowScope.() -> Unit)? = null, onClick: (() -> Unit)?) {
    val p = pal()
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 66.dp).let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = p.ink, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = p.mute)
            }
            if (trailing != null) trailing(this)
            else if (chevron && onClick != null) Icon(Ic.chev, null, tint = p.mute, modifier = Modifier.size(22.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
    }
}

@Composable
fun Label(text: String, small: String? = null) {
    val p = pal()
    Row(Modifier.padding(top = 26.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text(text, style = MaterialTheme.typography.titleLarge, color = p.ink)
        if (small != null) {
            Spacer(Modifier.width(8.dp)); Text(small, style = MaterialTheme.typography.bodyMedium, color = p.mute, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier, center: Boolean = false) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = pal().mute,
        textAlign = if (center) TextAlign.Center else TextAlign.Start, modifier = modifier.padding(vertical = 6.dp),
    )
}

/** Segmented control: one row, equal parts. */
@Composable
fun <T> Seg(options: List<Pair<T, String>>, value: T, enabled: (T) -> Boolean = { true }, onPick: (T) -> Unit) {
    val p = pal()
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.ice).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (v, label) ->
            val on = v == value
            val ok = enabled(v)
            Box(
                Modifier.weight(1f).alpha(if (ok) 1f else 0.35f).heightIn(min = 48.dp).clip(RoundedCornerShape(11.dp)).background(if (on) p.card else Color.Transparent).clickable(enabled = ok) { onPick(v) }.semantics { selected = on }.padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, maxLines = 2) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(options: List<Pair<String, String>>, isOn: (String) -> Boolean, onTap: (String) -> Unit) {
    val p = pal()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (id, label) ->
            val on = isOn(id)
            Box(
                Modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp)).background(if (on) p.pri else p.card)
                    .border(2.dp, if (on) p.pri else p.line, RoundedCornerShape(12.dp)).clickable { onTap(id) }
                    .semantics { selected = on }.padding(horizontal = 13.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize), color = if (on) p.onPri else p.ink) }
        }
    }
}

@Composable
fun Field(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, onDone: (() -> Unit)? = null, max: Int = 24) {
    val p = pal()
    BasicTextField(
        value = value,
        onValueChange = { if (it.length <= max) onChange(it.replace("\n", "")) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = p.ink),
        cursorBrush = SolidColor(p.ink),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(p.card).border(2.dp, p.line, RoundedCornerShape(12.dp))
            .semantics { contentDescription = hint },
        decorationBox = { inner ->
            Box(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyLarge, color = p.mute)
                inner()
            }
        },
    )
}

@Composable
fun SquareIconBtn(icon: ImageVector, desc: String, filled: Boolean = false, onClick: () -> Unit) {
    val p = pal()
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(if (filled) p.pri else Color.Transparent)
            .clickable(onClick = onClick).semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (filled) p.onPri else p.ink, modifier = Modifier.size(22.dp)) }
}

@Composable
fun ToggleRow(icon: ImageVector, title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val p = pal()
    ListRow(icon, title, sub, chevron = false, trailing = {
        Switch(
            checked = on, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = p.pri, checkedThumbColor = p.onPri, uncheckedTrackColor = p.ice, uncheckedBorderColor = p.line, uncheckedThumbColor = p.mute),
        )
    }) { onChange(!on) }
}

/** Where a banner ad will go (Result and History only, never during play). Draws nothing until ads are set up. */
@Composable
fun AdSlot() {
}
