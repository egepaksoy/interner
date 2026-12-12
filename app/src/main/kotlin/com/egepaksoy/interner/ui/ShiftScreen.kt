package com.egepaksoy.interner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.egepaksoy.interner.data.LogEntry
import com.egepaksoy.interner.data.SHIFT_TYPES
import com.egepaksoy.interner.data.TR
import com.egepaksoy.interner.data.dayNumbers
import com.egepaksoy.interner.data.fullDate
import com.egepaksoy.interner.data.shiftLabel
import com.egepaksoy.interner.ui.theme.shiftColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val monthFmt = DateTimeFormatter.ofPattern("LLLL yyyy", TR)
private val upcomingFmt = DateTimeFormatter.ofPattern("d MMMM, EEEE", TR)
private val weekdays = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

/**
 * Vardiya takvimi: günlere vardiya girilir, seçilen günün vardiyası ve o gün yapılan işler
 * altta görünür. Bir güne vardiya seçilince seçim bir sonraki güne geçer; böylece art arda
 * günler hızlıca doldurulabilir.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftScreen(
    shifts: Map<Long, String>,
    entries: List<LogEntry>,
    pad: PaddingValues,
    onSetShift: (Long, String) -> Unit,
    onOpen: (Long) -> Unit,
    onNew: (Long) -> Unit,
) {
    val today = today()
    var selected by rememberSaveable { mutableLongStateOf(today) }
    var monthIndex by rememberSaveable {
        mutableIntStateOf(LocalDate.ofEpochDay(today).let { it.year * 12 + it.monthValue - 1 })
    }
    val month = YearMonth.of(monthIndex / 12, monthIndex % 12 + 1)
    val byDate = remember(entries) { entries.groupBy { it.date } }
    val numbers = remember(entries) { dayNumbers(entries) }

    fun select(day: Long) {
        selected = day
        val d = LocalDate.ofEpochDay(day)
        monthIndex = d.year * 12 + d.monthValue - 1
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // Kaydırma alanı üst ve alt çubukların arasında kalsın; bu sekmede "ekle" düğmesi yok.
            .padding(top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding())
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TodayCard(shifts, today)

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { monthIndex-- }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki ay")
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            month.format(monthFmt).replaceFirstChar { it.titlecase(TR) },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val first = month.atDay(1).toEpochDay()
                        val last = month.atEndOfMonth().toEpochDay()
                        val counts = shifts.filterKeys { it in first..last }.values.groupingBy { it }.eachCount()
                        Text(
                            if (counts.isEmpty()) "Bu ay vardiya girilmedi"
                            else SHIFT_TYPES.filter { it in counts }.joinToString(" · ") { "${counts[it]} $it" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { monthIndex++ }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki ay")
                    }
                }
                Row {
                    weekdays.forEach {
                        Text(
                            it,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                val lead = month.atDay(1).dayOfWeek.value - 1
                val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it).toEpochDay() }
                cells.chunked(7).forEach { week ->
                    Row {
                        week.forEach { day ->
                            Box(Modifier.weight(1f).aspectRatio(0.82f).padding(2.dp)) {
                                if (day != null) {
                                    ShiftCell(
                                        day = day,
                                        shift = shifts[day],
                                        hasEntry = byDate.containsKey(day),
                                        selected = day == selected,
                                        today = day == today,
                                        onClick = { selected = day },
                                    )
                                }
                            }
                        }
                        repeat(7 - week.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Seçilen gün: vardiya seçimi ve o gün yapılan işler.
        SectionTitle(fullDate(selected), Modifier.padding(top = 4.dp, start = 4.dp))
        val current = shifts[selected]
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SHIFT_TYPES.forEach { type ->
                val color = shiftColor(type)
                FilterChip(
                    selected = current == type,
                    onClick = {
                        if (current == type) {
                            onSetShift(selected, "")
                        } else {
                            onSetShift(selected, type)
                            select(selected + 1)
                        }
                    },
                    label = { Text(type) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = color.copy(alpha = 0.16f),
                        selectedLabelColor = color,
                    ),
                )
            }
        }
        Text(
            if (current == null) "Bu güne vardiya girmek için seç; ardından seçim bir sonraki güne geçer."
            else "${shiftLabel(current)} · kaldırmak için tekrar dokun",
            modifier = Modifier.padding(start = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val dayEntries = byDate[selected].orEmpty()
        SectionTitle(
            if (current != null && current != "İzin") "${shiftLabel(current)}nda yapılan işler" else "Bu gün yapılan işler",
            Modifier.padding(top = 8.dp, start = 4.dp),
        )
        if (dayEntries.isEmpty()) {
            Text(
                "Bu gün için kayıt yok.",
                modifier = Modifier.padding(start = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { onNew(selected) }, modifier = Modifier.fillMaxWidth()) {
                Text("Bu güne kayıt ekle")
            }
        } else {
            dayEntries.forEach { entry ->
                EntryCard(entry, numbers[entry.date] ?: 0, current) { onOpen(entry.id) }
            }
            TextButton(onClick = { onNew(selected) }) { Text("Bu güne bir kayıt daha ekle") }
        }

        Upcoming(shifts, today, onSelect = ::select)
    }
}

/** Bugünün vardiyası ve sıradaki vardiya. */
@Composable
private fun TodayCard(shifts: Map<Long, String>, today: Long) {
    val todayShift = shifts[today]
    val next = shifts.entries.filter { it.key > today && it.value != "İzin" }.minByOrNull { it.key }
    val accent = todayShift?.let { shiftColor(it) } ?: MaterialTheme.colorScheme.primary
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    todayShift?.take(1) ?: "–",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Bugün",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    todayShift?.let(::shiftLabel) ?: "Vardiya girilmedi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (next != null) {
                    val days = next.key - today
                    val whenText = if (days == 1L) "Yarın" else LocalDate.ofEpochDay(next.key).format(upcomingFmt)
                    Text(
                        "Sıradaki: $whenText · ${shiftLabel(next.value)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Bugünden sonraki ilk birkaç vardiya; dokununca o gün seçilir. */
@Composable
private fun Upcoming(shifts: Map<Long, String>, today: Long, onSelect: (Long) -> Unit) {
    val upcoming = shifts.entries.filter { it.key > today }.sortedBy { it.key }.take(7)
    if (upcoming.isEmpty()) return
    SectionTitle("Yaklaşan vardiyalar", Modifier.padding(top = 8.dp, start = 4.dp))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 6.dp)) {
            upcoming.forEach { (day, type) ->
                val color = shiftColor(type)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(day) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        LocalDate.ofEpochDay(day).format(upcomingFmt),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        shiftLabel(type),
                        style = MaterialTheme.typography.labelLarge,
                        color = color,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShiftCell(
    day: Long,
    shift: String?,
    hasEntry: Boolean,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val color = shift?.let { shiftColor(it) }
    val shape = RoundedCornerShape(10.dp)
    val border = when {
        selected -> Modifier.border(2.dp, scheme.primary, shape)
        today -> Modifier.border(1.dp, scheme.primary.copy(alpha = 0.6f), shape)
        else -> Modifier
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(color?.copy(alpha = 0.16f) ?: Color.Transparent)
            .then(border)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(fullDate(day))
                    if (shift != null) append(", ${shiftLabel(shift)}")
                    if (hasEntry) append(", kayıt var")
                }
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            LocalDate.ofEpochDay(day).dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (today || selected) FontWeight.Bold else null,
            color = if (selected) scheme.primary else scheme.onSurface,
        )
        if (shift != null) {
            Text(
                shift,
                style = MaterialTheme.typography.labelSmall,
                color = color ?: scheme.onSurface,
                maxLines = 1,
            )
        }
        // Kayıt yazılmış günlerde küçük nokta.
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (hasEntry) scheme.primary else Color.Transparent),
        )
    }
}
