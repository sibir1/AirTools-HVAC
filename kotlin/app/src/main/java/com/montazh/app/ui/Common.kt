package com.montazh.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.foundation.border
import androidx.compose.ui.unit.sp
import com.montazh.app.GroupCard
import com.montazh.app.L
import com.montazh.app.LocalAppColors
import com.montazh.app.Tone
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/* ------------------------------------------------------------------ даты */

fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

fun plusDays(n: Int, from: String = today()): String {
    val c = Calendar.getInstance()
    parseIso(from)?.let { c.time = it }
    c.add(Calendar.DAY_OF_MONTH, n)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
}

fun parseIso(iso: String): Date? = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso)
} catch (e: Exception) {
    null
}

/** «10 дек.» или «пт, 10 дек.» */
fun fmtDate(iso: String, weekday: Boolean = false): String {
    val d = parseIso(iso) ?: return iso
    val p = if (weekday) "EEE, d MMM" else "d MMM"
    return SimpleDateFormat(p, Locale(L.lang)).format(d)
}

fun fmtStamp(ms: Long): String = SimpleDateFormat("d MMM, HH:mm", Locale(L.lang)).format(Date(ms))

/* --------------------------------------------------------------- каркас */

@Composable
fun Page(
    title: String,
    backLabel: String? = null,
    onMenu: (() -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    bottomPad: Int = 40,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalAppColors.current
    // Фон рисует AppRoot (голубой градиент), страница прозрачная.
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomPad.dp)
        ) {
            val back = backLabel
            if (back != null || actions != null) {
                Row(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (back != null) {
                        Row(
                            Modifier.clip(RoundedCornerShape(8.dp))
                                .clickable { Nav.back() }
                                .padding(start = 2.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = L.t("back"), tint = c.accent, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = if (L.rtl) -1f else 1f })
                            Text(
                                back, color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 220.dp),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (actions != null) actions()
                }
            }
            if (title.isNotBlank()) {
                Text(
                    title, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = c.ink,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
                )
            }
            content()
        }
        if (overlay != null) overlay()
    }
}

/* ---------------------------------------------------------------- поиск */

@Composable
fun SearchField(value: String, hint: String, onChange: (String) -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface)
            .defaultMinSize(minHeight = 50.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = c.mut, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(hint, color = c.mut, fontSize = 16.sp, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = c.ink, fontSize = 16.sp),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onChange("") }) {
                Icon(Icons.Default.Close, contentDescription = L.t("reset"), tint = c.mut, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Ряд переключателей-«таблеток» для фильтра. */
@Composable
fun ChipRow(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = LocalAppColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { i, s ->
            val on = i == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (on) c.accent else c.surface)
                    .clickable { onSelect(i) }
                    .defaultMinSize(minHeight = 40.dp)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s, color = if (on) c.onAccent else c.ink, fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/* ------------------------------------------------------- кнопки связи */

@Composable
private fun SquareAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, dark: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Column(
        modifier.clip(RoundedCornerShape(8.dp))
            .background(if (dark) Color.White.copy(alpha = 0.08f) else c.surface)
            .then(if (dark) Modifier else Modifier.border(1.dp, c.line, RoundedCornerShape(8.dp)))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = if (dark) Color.White else c.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            color = if (dark) c.navyMut else c.mut, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Позвонить, WhatsApp, почта, Waze. Пустые данные — подсказка вместо действия. */
@Composable
fun ContactActions(phone: String, email: String, address: String, dark: Boolean = false) {
    val p = Platform.api
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SquareAction(com.montazh.app.Glyphs.Phone, L.t("call"), dark, Modifier.weight(1f)) {
            if (phone.isBlank()) p.toast(L.t("no_phone")) else p.dial(phone)
        }
        SquareAction(com.montazh.app.Glyphs.Chat, L.t("whatsapp"), dark, Modifier.weight(1f)) {
            if (phone.isBlank()) p.toast(L.t("no_phone")) else p.whatsapp(phone)
        }
        SquareAction(com.montazh.app.Glyphs.Mail, L.t("email"), dark, Modifier.weight(1f)) {
            if (email.isBlank()) p.toast(L.t("no_email")) else p.mail(email)
        }
        SquareAction(com.montazh.app.Glyphs.Pin, L.t("waze"), dark, Modifier.weight(1f)) {
            if (address.isBlank()) p.toast(L.t("no_address")) else p.waze(address)
        }
    }
}

/* -------------------------------------------------------------- диалоги */

@Composable
fun ConfirmDialog(
    title: String,
    body: String?,
    confirm: String = L.t("delete"),
    dismiss: String = L.t("cancel"),
    onDismissButton: (() -> Unit)? = null,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val c = LocalAppColors.current
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = if (body == null) null else ({ Text(body) }),
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismissButton ?: onCancel) { Text(dismiss) } },
        containerColor = c.surface,
        titleContentColor = c.ink,
        textContentColor = c.ink,
    )
}

/** Выбор одного варианта из списка в диалоге. */
@Composable
fun ChoiceDialog(title: String, options: List<String>, onCancel: () -> Unit, onPick: (Int) -> Unit) {
    val c = LocalAppColors.current
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column {
                options.forEachIndexed { i, o ->
                    Text(
                        o,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable { onPick(i) }.padding(vertical = 14.dp, horizontal = 8.dp),
                        fontSize = 16.sp, color = c.ink,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text(L.t("cancel")) } },
        containerColor = c.surface,
        titleContentColor = c.ink,
        textContentColor = c.ink,
    )
}

@Composable
fun BusyOverlay(text: String) {
    val c = LocalAppColors.current
    Box(
        Modifier.fillMaxSize().background(Color(0x99070C12)).clickable(enabled = false) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.clip(RoundedCornerShape(18.dp)).background(c.surface).padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(color = c.accent)
            Spacer(Modifier.height(14.dp))
            Text(text, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** Боковое меню: выбор языка. */
/** Боковое меню: выезжает слева (на иврите — справа), разделы и настройки. */
@Composable
fun SideMenu(visible: Boolean, onClose: () -> Unit) {
    val c = LocalAppColors.current
    androidx.compose.animation.AnimatedVisibility(
        visible, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut(),
    ) {
        Box(Modifier.fillMaxSize().background(Color(0x99070C12)).clickable { onClose() })
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
        androidx.compose.animation.AnimatedVisibility(
            visible,
            enter = androidx.compose.animation.slideInHorizontally { if (L.rtl) it else -it },
            exit = androidx.compose.animation.slideOutHorizontally { if (L.rtl) it else -it },
        ) {
            Column(
                Modifier.fillMaxHeight().width(290.dp).background(c.surface).clickable(enabled = false) { },
            ) {
                Column(Modifier.fillMaxWidth().background(c.navy).padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("AirTools", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = c.onNavy, modifier = Modifier.weight(1f))
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = L.t("close"), tint = c.onNavy)
                        }
                    }
                    Text(L.t("brand_sub"), fontSize = 13.sp, color = c.navyMut)
                }
                Spacer(Modifier.height(8.dp))
                fun go(s: Screen) { onClose(); Nav.root(s) }
                MenuItem(com.montazh.app.Glyphs.Home, L.t("today"), Nav.current == Screen.Today) { go(Screen.Today) }
                MenuItem(com.montazh.app.Glyphs.ListIc, L.t("projects"), Nav.current == Screen.Projects) { go(Screen.Projects) }
                MenuItem(com.montazh.app.Glyphs.Calendar, L.t("calendar"), Nav.current == Screen.Calendar) { go(Screen.Calendar) }
                MenuItem(com.montazh.app.Glyphs.People, L.t("clients"), Nav.current == Screen.Clients) { go(Screen.Clients) }
                Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().height(1.dp).background(c.line))
                MenuItem(com.montazh.app.Glyphs.Box, L.t("bring_title"), Nav.current == Screen.AllMaterials) { onClose(); Nav.go(Screen.AllMaterials) }
                MenuItem(com.montazh.app.Glyphs.Settings, L.t("settings"), Nav.current == Screen.Settings) { onClose(); Nav.go(Screen.Settings) }
            }
        }
    }
}

@Composable
private fun MenuItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp).clip(RoundedCornerShape(8.dp))
            .background(if (on) c.accentTone.bg else Color.Transparent)
            .clickable { onClick() }.padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (on) c.accent else c.mut, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, fontSize = 16.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) c.accent else c.ink)
    }
}

/** Настройки: пока язык интерфейса. */
@Composable
fun SettingsScreen(onLanguage: (String) -> Unit) {
    val c = LocalAppColors.current
    Page(title = L.t("settings"), backLabel = L.t("back")) {
        com.montazh.app.SectionLabel(L.t("language"))
        GroupCard {
            L.codes.forEachIndexed { i, code ->
                if (i > 0) com.montazh.app.Divider1()
                com.montazh.app.AppRow(
                    title = L.names[i],
                    trailing = {
                        if (L.lang == code) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                        }
                    },
                    onClick = { onLanguage(code) },
                )
            }
        }
    }
}

/** Таблица «нужно / привезено / осталось» и подобные пары чисел в одну строку. */
@Composable
fun StatLine(items: List<Pair<String, String>>, tone: Tone? = null) {
    val c = LocalAppColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items.forEach { (label, value) ->
            Column {
                Text(label, fontSize = 11.sp, color = c.mut)
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = tone?.fg ?: c.ink)
            }
        }
    }
}
