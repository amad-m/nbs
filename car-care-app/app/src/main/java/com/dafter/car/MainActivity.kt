package com.dafter.car

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.UUID

private val BG = Color(0xFF0B1220)
private val CARD = Color(0xFF151E30)
private val CARD2 = Color(0xFF1C2740)
private val LINE = Color(0xFF27324C)
private val TXT = Color(0xFFE8EEFC)
private val MUT = Color(0xFF93A2C0)
private val ACC = Color(0xFF60A5FA)
private val OK = Color(0xFF34D399)
private val WARN = Color(0xFFFBBF24)
private val BAD = Color(0xFFF87171)

private fun n(v: Number) = String.format("%,d", v.toLong())
private fun today() = LocalDate.now().toString()
private fun uid() = UUID.randomUUID().toString().take(8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = ACC, surface = CARD, background = BG,
                    onPrimary = Color(0xFF06142B), onSurface = TXT, onBackground = TXT
                )
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { App() }
            }
        }
    }
}

private sealed interface Dlg {
    data class Exp(val e: Expense?) : Dlg
    data class Mnt(val m: MntItem?) : Dlg
    data class Done(val m: MntItem) : Dlg
    data object Odo : Dlg
}

@Composable
fun App() {
    val ctx = LocalContext.current
    var data by remember { mutableStateOf(Store.load(ctx)) }
    var tab by remember { mutableIntStateOf(0) }
    var dlg by remember { mutableStateOf<Dlg?>(null) }
    val put: (AppData) -> Unit = { data = it; Store.save(ctx, it) }
    val cur = data.vehicle.cur

    Scaffold(
        containerColor = BG,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF101A2C)) {
                listOf("🏠" to "الرئيسية", "💰" to "المصاريف", "🔧" to "الصيانة", "⚙️" to "إعدادات")
                    .forEachIndexed { i, (ic, lbl) ->
                        NavigationBarItem(
                            selected = tab == i, onClick = { tab = i },
                            icon = { Text(ic, fontSize = 18.sp) },
                            label = { Text(lbl, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ACC, selectedTextColor = ACC,
                                unselectedIconColor = MUT, unselectedTextColor = MUT,
                                indicatorColor = CARD2
                            )
                        )
                    }
            }
        },
        floatingActionButton = {
            if (tab != 3) FloatingActionButton(
                onClick = { dlg = if (tab == 2) Dlg.Mnt(null) else Dlg.Exp(null) },
                containerColor = ACC
            ) { Text("+", fontSize = 26.sp, color = Color(0xFF06142B)) }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF101A2C)).padding(16.dp, 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(data.vehicle.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TXT)
                    Text("العدّاد: ${n(data.vehicle.odo)} كم", fontSize = 12.sp, color = MUT)
                }
                OutlinedButton(onClick = { dlg = Dlg.Odo }) { Text("تحديث العدّاد", fontSize = 13.sp) }
            }
            when (tab) {
                0 -> HomeScreen(data)
                1 -> ExpensesScreen(data, { dlg = Dlg.Exp(it) }) { id ->
                    put(data.copy(expenses = data.expenses.filterNot { it.id == id }))
                }
                2 -> MntScreen(data, { dlg = Dlg.Done(it) }, { dlg = Dlg.Mnt(it) }) { id ->
                    put(data.copy(mnt = data.mnt.filterNot { it.id == id }))
                }
                else -> SettingsScreen(data, put)
            }
        }
    }

    when (val d = dlg) {
        is Dlg.Exp -> ExpenseDialog(d.e, cur, data.vehicle.odo, { dlg = null }) { e ->
            val list = if (d.e == null) data.expenses + e
            else data.expenses.map { if (it.id == e.id) e else it }
            put(data.copy(expenses = list, vehicle = data.vehicle.copy(odo = maxOf(data.vehicle.odo, e.odo))))
            dlg = null
        }
        is Dlg.Mnt -> MntDialog(d.m, data.vehicle.odo, { dlg = null }) { m ->
            val list = if (d.m == null) data.mnt + m else data.mnt.map { if (it.id == m.id) m else it }
            put(data.copy(mnt = list)); dlg = null
        }
        is Dlg.Done -> DoneDialog(d.m, cur, data.vehicle.odo, { dlg = null }) { odo, date, cost ->
            val m = d.m.copy(lastKm = odo, lastDate = date)
            val exp = if (cost > 0) data.expenses + Expense(
                uid(),
                if (d.m.name.contains("زيت")) "زيت محرك"
                else if (d.m.name.contains("فلتر")) "فلاتر" else "صيانة وأجور",
                cost, date, odo, d.m.name
            ) else data.expenses
            put(data.copy(
                mnt = data.mnt.map { if (it.id == m.id) m else it },
                expenses = exp,
                vehicle = data.vehicle.copy(odo = maxOf(data.vehicle.odo, odo))
            ))
            dlg = null
        }
        Dlg.Odo -> NumDialog("قراءة العدّاد (كم)", data.vehicle.odo.toString(), { dlg = null }) { v ->
            put(data.copy(vehicle = data.vehicle.copy(odo = v.toIntOrNull() ?: data.vehicle.odo)))
            dlg = null
        }
        null -> {}
    }
}

@Composable private fun Card2(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        shape = RoundedCornerShape(14.dp), color = CARD
    ) {
        Column(Modifier.padding(14.dp)) {
            if (title != null) Text(title, color = MUT, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
            content()
        }
    }
}

@Composable private fun Stat(label: String, value: String, mod: Modifier = Modifier) {
    Surface(mod, shape = RoundedCornerShape(12.dp), color = CARD2) {
        Column(Modifier.padding(12.dp)) {
            Text(label, color = MUT, fontSize = 12.sp)
            Text(value, color = TXT, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeScreen(d: AppData) {
    val cur = d.vehicle.cur
    val month = today().substring(0, 7)
    val total = d.expenses.sumOf { it.amt }
    val mon = d.expenses.filter { it.date.startsWith(month) }.sumOf { it.amt }
    val km = (d.vehicle.odo - d.vehicle.startOdo).coerceAtLeast(0)
    val perKm = if (km > 0) total / km else 0.0
    val fuel = d.expenses.filter { it.cat == "وقود" }.sumOf { it.amt }
    val due = d.mnt.map { it to dueInfo(it, d.vehicle.odo, LocalDate.now()) }
        .sortedByDescending { it.second.progress }.take(3)
    val byCat = d.expenses.filter { it.date.startsWith(month) }
        .groupBy { it.cat }.map { it.key to it.value.sumOf { e -> e.amt } }
        .sortedByDescending { it.second }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp)) {
        Card2("مصروف هذا الشهر") {
            Text("${n(mon)} $cur", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TXT)
            Text("الإجمالي الكلي: ${n(total)} $cur", color = MUT, fontSize = 12.sp)
        }
        Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("التكلفة لكل كم", if (perKm > 0) "${n(perKm)} $cur" else "—", Modifier.weight(1f))
            Stat("مسافة مقطوعة", "${n(km)} كم", Modifier.weight(1f))
        }
        Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("إجمالي الوقود", "${n(fuel)} $cur", Modifier.weight(1f))
            Stat("عدد العمليات", d.expenses.size.toString(), Modifier.weight(1f))
        }
        Card2("أقرب صيانة مستحقة") {
            if (due.isEmpty()) Text("لا عناصر", color = MUT, fontSize = 13.sp)
            due.forEach { (m, info) -> MntBody(m, info, compact = true) }
        }
        if (byCat.isNotEmpty()) Card2("توزيع مصاريف هذا الشهر") {
            byCat.forEach { (c, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Text(c, Modifier.weight(1f), color = TXT, fontSize = 13.sp)
                    Text("${n(v)} $cur", color = TXT, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(70.dp))
    }
}

@Composable
private fun ExpensesScreen(d: AppData, onEdit: (Expense) -> Unit, onDelete: (String) -> Unit) {
    val list = d.expenses.sortedByDescending { it.date + it.id }
    if (list.isEmpty()) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text("لا مصاريف بعد — اضغط + للإضافة", color = MUT, fontSize = 14.sp)
        }
        return
    }
    LazyColumn(Modifier.padding(horizontal = 14.dp), contentPadding = PaddingValues(top = 14.dp, bottom = 90.dp)) {
        items(list, key = { it.id }) { e ->
            Card2 {
                Row {
                    Column(Modifier.weight(1f)) {
                        Text(e.cat, fontWeight = FontWeight.Bold, color = TXT, fontSize = 15.sp)
                        Text(
                            e.date + (if (e.odo > 0) " • ${n(e.odo)} كم" else "") +
                                (if (e.note.isNotBlank()) "\n${e.note}" else ""),
                            color = MUT, fontSize = 12.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${n(e.amt)} ${d.vehicle.cur}", fontWeight = FontWeight.Bold, color = TXT)
                        Row {
                            TextButton(onClick = { onEdit(e) }) { Text("تعديل", fontSize = 12.sp) }
                            TextButton(onClick = { onDelete(e.id) }) { Text("حذف", fontSize = 12.sp, color = BAD) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MntBody(m: MntItem, info: Due, compact: Boolean = false) {
    val col = when (info.state) { DueState.OVERDUE -> BAD; DueState.SOON -> WARN; else -> OK }
    val label = when (info.state) { DueState.OVERDUE -> "مستحقة الآن"; DueState.SOON -> "قريباً"; else -> "سليم" }
    val parts = buildList {
        info.remKm?.let { add(if (it > 0) "باقي ${n(it)} كم" else "متأخر ${n(-it)} كم") }
        info.remDays?.let { add(if (it > 0) "باقي $it يوم" else "متأخر ${-it} يوم") }
    }
    Column(Modifier.padding(vertical = if (compact) 6.dp else 0.dp)) {
        Row {
            Column(Modifier.weight(1f)) {
                Text(m.name, fontWeight = FontWeight.Bold, color = TXT, fontSize = 15.sp)
                Text(parts.joinToString(" • "), color = MUT, fontSize = 12.sp)
                Text(
                    "كل " + (if (m.km > 0) "${n(m.km)} كم" else "") +
                        (if (m.km > 0 && m.mo > 0) " أو " else "") +
                        (if (m.mo > 0) "${m.mo} شهر" else "") +
                        " • آخر مرة: ${n(m.lastKm)} كم (${m.lastDate})",
                    color = MUT, fontSize = 11.sp
                )
            }
            Text(label, color = col, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { info.progress },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            color = col, trackColor = Color(0xFF0F1829)
        )
    }
}

@Composable
private fun MntScreen(
    d: AppData, onDone: (MntItem) -> Unit, onEdit: (MntItem) -> Unit, onDelete: (String) -> Unit
) {
    val rows = d.mnt.map { it to dueInfo(it, d.vehicle.odo, LocalDate.now()) }
        .sortedByDescending { it.second.progress }
    LazyColumn(Modifier.padding(horizontal = 14.dp), contentPadding = PaddingValues(top = 14.dp, bottom = 90.dp)) {
        items(rows, key = { it.first.id }) { (m, info) ->
            Card2 {
                MntBody(m, info)
                Row(Modifier.padding(top = 6.dp)) {
                    Button(onClick = { onDone(m) }, contentPadding = PaddingValues(12.dp, 6.dp)) {
                        Text("تمت الصيانة", fontSize = 13.sp)
                    }
                    TextButton(onClick = { onEdit(m) }) { Text("تعديل", fontSize = 13.sp) }
                    TextButton(onClick = { onDelete(m.id) }) { Text("حذف", fontSize = 13.sp, color = BAD) }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(d: AppData, put: (AppData) -> Unit) {
    var name by remember { mutableStateOf(d.vehicle.name) }
    var odo by remember { mutableStateOf(d.vehicle.odo.toString()) }
    var start by remember { mutableStateOf(d.vehicle.startOdo.toString()) }
    var cur by remember { mutableStateOf(d.vehicle.cur) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp)) {
        Card2("بيانات السيارة") {
            Field("اسم السيارة", name) { name = it }
            Field("العدّاد الحالي (كم)", odo, true) { odo = it }
            Field("عدّاد البداية (لحساب التكلفة لكل كم)", start, true) { start = it }
            Field("رمز العملة", cur) { cur = it }
            Button(
                onClick = {
                    put(d.copy(vehicle = Vehicle(
                        name.ifBlank { "سيارتي" }, odo.toIntOrNull() ?: 0,
                        start.toIntOrNull() ?: 0, cur.ifBlank { "ل.س" }
                    )))
                },
                modifier = Modifier.padding(top = 12.dp)
            ) { Text("حفظ") }
        }
        Card2("معلومات") {
            Text(
                "البيانات محفوظة داخل الجهاز. عند تغيير الهاتف انسخ بيانات التطبيق قبل الحذف.",
                color = MUT, fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(70.dp))
    }
}

@Composable
private fun Field(label: String, value: String, num: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = if (num) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
}

@Composable
private fun ExpenseDialog(
    e: Expense?, cur: String, odoNow: Int, onClose: () -> Unit, onSave: (Expense) -> Unit
) {
    var cat by remember { mutableStateOf(e?.cat ?: CATS[0]) }
    var amt by remember { mutableStateOf(e?.amt?.let { n(it) } ?: "") }
    var date by remember { mutableStateOf(e?.date ?: today()) }
    var odo by remember { mutableStateOf((e?.odo ?: odoNow).toString()) }
    var note by remember { mutableStateOf(e?.note ?: "") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CARD,
        title = { Text(if (e == null) "مصروف جديد" else "تعديل مصروف") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("النوع", color = MUT, fontSize = 12.sp)
                Column {
                    CATS.chunked(3).forEach { row ->
                        Row {
                            row.forEach { c ->
                                FilterChip(
                                    selected = cat == c, onClick = { cat = c },
                                    label = { Text(c, fontSize = 11.sp) },
                                    modifier = Modifier.padding(2.dp)
                                )
                            }
                        }
                    }
                }
                Field("المبلغ ($cur)", amt, true) { amt = it.filter { ch -> ch.isDigit() || ch == '.' } }
                Field("التاريخ (YYYY-MM-DD)", date) { date = it }
                Field("قراءة العدّاد (كم)", odo, true) { odo = it.filter { ch -> ch.isDigit() } }
                Field("ملاحظة", note) { note = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                val a = amt.replace(",", "").toDoubleOrNull() ?: return@Button
                onSave(Expense(e?.id ?: uid(), cat, a, date.ifBlank { today() }, odo.toIntOrNull() ?: 0, note.trim()))
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("إلغاء") } }
    )
}

@Composable
private fun MntDialog(m: MntItem?, odoNow: Int, onClose: () -> Unit, onSave: (MntItem) -> Unit) {
    var name by remember { mutableStateOf(m?.name ?: "") }
    var km by remember { mutableStateOf((m?.km ?: 5000).toString()) }
    var mo by remember { mutableStateOf((m?.mo ?: 0).toString()) }
    var lastKm by remember { mutableStateOf((m?.lastKm ?: odoNow).toString()) }
    var lastDate by remember { mutableStateOf(m?.lastDate ?: today()) }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CARD,
        title = { Text(if (m == null) "عنصر صيانة جديد" else "تعديل عنصر") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Field("الاسم", name) { name = it }
                Field("كل كم (0 للتجاهل)", km, true) { km = it.filter { c -> c.isDigit() } }
                Field("أو كل شهر (0 للتجاهل)", mo, true) { mo = it.filter { c -> c.isDigit() } }
                Field("عدّاد آخر صيانة", lastKm, true) { lastKm = it.filter { c -> c.isDigit() } }
                Field("تاريخ آخر صيانة (YYYY-MM-DD)", lastDate) { lastDate = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                val k = km.toIntOrNull() ?: 0
                val o = mo.toIntOrNull() ?: 0
                if (name.isBlank() || (k == 0 && o == 0)) return@Button
                onSave(MntItem(m?.id ?: uid(), name.trim(), k, o, lastKm.toIntOrNull() ?: 0, lastDate.ifBlank { today() }))
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("إلغاء") } }
    )
}

@Composable
private fun DoneDialog(
    m: MntItem, cur: String, odoNow: Int, onClose: () -> Unit,
    onSave: (Int, String, Double) -> Unit
) {
    var odo by remember { mutableStateOf(odoNow.toString()) }
    var date by remember { mutableStateOf(today()) }
    var cost by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CARD,
        title = { Text("تمت صيانة: ${m.name}", fontSize = 16.sp) },
        text = {
            Column {
                Field("قراءة العدّاد الآن (كم)", odo, true) { odo = it.filter { c -> c.isDigit() } }
                Field("التاريخ (YYYY-MM-DD)", date) { date = it }
                Field("التكلفة ($cur) — اختياري", cost, true) { cost = it.filter { c -> c.isDigit() || c == '.' } }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(odo.toIntOrNull() ?: odoNow, date.ifBlank { today() }, cost.toDoubleOrNull() ?: 0.0)
            }) { Text("تأكيد") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("إلغاء") } }
    )
}

@Composable
private fun NumDialog(label: String, initial: String, onClose: () -> Unit, onSave: (String) -> Unit) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CARD,
        title = { Text(label, fontSize = 16.sp) },
        text = { Field(label, v, true) { v = it.filter { c -> c.isDigit() } } },
        confirmButton = { Button(onClick = { onSave(v) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onClose) { Text("إلغاء") } }
    )
}
