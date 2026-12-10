package com.montazh.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.sp

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    // Подпись раздела с тонкой линией до края, как «גישה מהירה» в ClimaSnap.
    Row(
        modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 24.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.mut)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f).height(1.dp).background(c.line))
    }
}

/** Белая карточка с цветной полосой у начального края. */
@Composable
fun StripeCard(
    stripe: Color?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalAppColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = c.surface,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, c.line),
        shadowElevation = 3.dp,
    ) {
        Box(Modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)) {
            Column(Modifier.padding(start = if (stripe != null) 6.dp else 0.dp), content = content)
            if (stripe != null) {
                Box(Modifier.matchParentSize().padding(end = 0.dp)) {
                    Box(Modifier.width(6.dp).fillMaxHeight().background(stripe))
                }
            }
        }
    }
}

/** Цветной квадрат с эмодзи — иконки как в ClimaSnap. */
@Composable
fun EmojiChip(emoji: String, bg: Color, size: Int = 64) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.32).dp)).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = (size * 0.48).sp)
    }
}

@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalAppColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = c.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, c.line),
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
    ) {
        Column(content = content)
    }
}

@Composable
fun Divider1() {
    val c = LocalAppColors.current
    Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
}

@Composable
fun Pill(text: String, tone: Tone) {
    Text(
        text,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tone.bg)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        color = tone.fg,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
    )
}

@Composable
fun IconChip(icon: ImageVector, tone: Tone, size: Int = 38) {
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.32).dp))
            .background(tone.bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tone.fg, modifier = Modifier.size((size * 0.52).dp))
    }
}

/** Полукруглая шкала прогресса. */
@Composable
fun Gauge(percent: Int, width: Int = 74) {
    val c = LocalAppColors.current
    val h = (width * 0.62).toInt()
    Box(Modifier.width(width.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.width(width.dp).height(h.dp)) {
            val stroke = size.width * 0.085f
            val r = (size.width - stroke) / 2f
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            val arcSize = Size(r * 2f, r * 2f)
            drawArc(
                color = c.line,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (percent > 0) {
                drawArc(
                    color = c.accent,
                    startAngle = 180f,
                    sweepAngle = 180f * percent / 100f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "$percent",
                fontSize = (width * 0.26).sp,
                fontWeight = FontWeight.Bold,
                color = c.ink,
            )
            Text("%", fontSize = (width * 0.15).sp, color = c.mut, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun AppRow(
    title: String,
    sub: String? = null,
    sub2: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalAppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .defaultMinSize(minHeight = 68.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leading != null) leading()
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.ink)
            if (!sub.isNullOrBlank()) {
                Text(sub, fontSize = 14.sp, color = c.mut, overflow = TextOverflow.Ellipsis, maxLines = 2)
            }
            if (!sub2.isNullOrBlank()) {
                Text(sub2, fontSize = 14.sp, color = c.mut, maxLines = 1)
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Box(
        modifier
            .defaultMinSize(minHeight = 56.dp)
            .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = c.accent)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(c.accent, c.accent2)))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.onAccent, textAlign = TextAlign.Center) }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, danger: Boolean = false, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val fg = if (danger) c.blocked.fg else c.ink
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 56.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, if (danger) c.blocked.bg else c.line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = fg, containerColor = c.surface),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}

@Composable
fun Field(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    val c = LocalAppColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            capitalization = if (keyboard == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
        ),
        shape = RoundedCornerShape(16.dp),
        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Inter, fontSize = 17.sp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.surface,
            unfocusedContainerColor = c.surface,
            focusedTextColor = c.ink,
            unfocusedTextColor = c.ink,
            focusedLabelColor = c.accent,
            unfocusedLabelColor = c.mut,
            focusedIndicatorColor = c.accent,
            unfocusedIndicatorColor = c.line,
            cursorColor = c.accent,
        ),
    )
}

/** Выпадающий список, окрашенный под выбранное значение. */
@Composable
fun ToneDropdown(
    options: List<String>,
    selected: Int,
    tone: Tone,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    placeholder: String? = null,
    onSelect: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = options.getOrNull(selected) ?: placeholder ?: ""
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (big) 18.dp else 14.dp))
                .background(tone.bg)
                .clickable { open = true }
                .defaultMinSize(minHeight = if (big) 56.dp else 44.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                color = tone.fg,
                fontSize = if (big) 17.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(6.dp))
            Text("⌄", color = tone.fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { i, o ->
                DropdownMenuItem(text = { Text(o) }, onClick = { open = false; onSelect(i) })
            }
        }
    }
}

@Composable
fun Segmented(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.navy)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items.forEachIndexed { i, s ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) Color.White else Color.Transparent)
                    .clickable { onSelect(i) }
                    .defaultMinSize(minHeight = 44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s,
                    color = if (on) c.navy else c.navyMut,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun EmptyBox(text: String) {
    val c = LocalAppColors.current
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(c.surface.copy(alpha = 0.7f))
            .padding(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = c.mut, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}
