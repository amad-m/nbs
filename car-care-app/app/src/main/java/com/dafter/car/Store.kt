package com.dafter.car

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Expense(
    val id: String, val cat: String, val amt: Double,
    val date: String, val odo: Int, val note: String
)

data class MntItem(
    val id: String, val name: String, val km: Int, val mo: Int,
    val lastKm: Int, val lastDate: String
)

data class Vehicle(
    val name: String = "سيارتي", val odo: Int = 0,
    val startOdo: Int = 0, val cur: String = "ل.س"
)

data class AppData(
    val vehicle: Vehicle = Vehicle(),
    val expenses: List<Expense> = emptyList(),
    val mnt: List<MntItem> = emptyList()
)

enum class DueState { OK, SOON, OVERDUE }

data class Due(val progress: Float, val remKm: Int?, val remDays: Long?, val nextDate: String?, val state: DueState)

val CATS = listOf(
    "وقود", "زيت محرك", "فلاتر", "قطع غيار",
    "صيانة وأجور", "إطارات", "تأمين وأوراق", "غسيل", "أخرى"
)

/** الحالة والنسبة المتبقية لعنصر صيانة: يُعتمد الأقرب استحقاقاً بين المسافة والمدة. */
fun dueInfo(item: MntItem, odo: Int, today: LocalDate): Due {
    var pKm: Float? = null; var remKm: Int? = null
    if (item.km > 0) {
        remKm = (item.lastKm + item.km) - odo
        pKm = 1f - remKm.toFloat() / item.km
    }
    var pDay: Float? = null; var remDays: Long? = null; var next: String? = null
    if (item.mo > 0 && item.lastDate.isNotBlank()) {
        val nd = LocalDate.parse(item.lastDate).plusMonths(item.mo.toLong())
        next = nd.toString()
        remDays = ChronoUnit.DAYS.between(today, nd)
        pDay = 1f - remDays.toFloat() / (item.mo * 30.44f)
    }
    val p = maxOf(pKm ?: -9f, pDay ?: -9f)
    val over = (remKm != null && remKm <= 0) || (remDays != null && remDays <= 0)
    val soon = !over && ((remKm != null && remKm <= item.km * 0.15) || (remDays != null && remDays <= 15))
    return Due(
        p.coerceIn(0f, 1f), remKm, remDays, next,
        if (over) DueState.OVERDUE else if (soon) DueState.SOON else DueState.OK
    )
}

object Store {
    private const val PREF = "carcare"
    private const val KEY = "data"

    private val DEFAULT_MNT = listOf(
        Triple("زيت المحرك + فلتر الزيت", 5000, 6),
        Triple("فلتر الهواء", 10000, 12),
        Triple("فلتر البنزين", 20000, 24),
        Triple("فلتر المكيف", 15000, 12),
        Triple("البوجيهات (شمعات)", 30000, 0),
        Triple("فحمات الفرامل الأمامية", 25000, 0),
        Triple("سائل التبريد", 40000, 24),
        Triple("زيت غير السرعة (الجير)", 40000, 0),
        Triple("سير التيمنك", 80000, 0),
        Triple("دوران الإطارات", 10000, 0)
    )

    fun seed(): AppData {
        val t = LocalDate.now().toString()
        return AppData(
            Vehicle(),
            emptyList(),
            DEFAULT_MNT.mapIndexed { idx, (n, km, mo) -> MntItem("m$idx", n, km, mo, 0, t) }
        )
    }

    fun load(ctx: Context): AppData {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return seed()
        return try { fromJson(raw) } catch (e: Exception) { seed() }
    }

    fun save(ctx: Context, d: AppData) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY, toJson(d)).apply()
    }

    fun toJson(d: AppData): String {
        val v = JSONObject()
            .put("name", d.vehicle.name).put("odo", d.vehicle.odo)
            .put("startOdo", d.vehicle.startOdo).put("cur", d.vehicle.cur)
        val ex = JSONArray()
        d.expenses.forEach {
            ex.put(JSONObject().put("id", it.id).put("cat", it.cat).put("amt", it.amt)
                .put("date", it.date).put("odo", it.odo).put("note", it.note))
        }
        val mn = JSONArray()
        d.mnt.forEach {
            mn.put(JSONObject().put("id", it.id).put("name", it.name).put("km", it.km)
                .put("mo", it.mo).put("lastKm", it.lastKm).put("lastDate", it.lastDate))
        }
        return JSONObject().put("v", v).put("exp", ex).put("mnt", mn).toString()
    }

    fun fromJson(s: String): AppData {
        val o = JSONObject(s)
        val v = o.getJSONObject("v")
        val ex = o.getJSONArray("exp")
        val mn = o.getJSONArray("mnt")
        return AppData(
            Vehicle(
                v.optString("name", "سيارتي"), v.optInt("odo"),
                v.optInt("startOdo"), v.optString("cur", "ل.س")
            ),
            (0 until ex.length()).map {
                val e = ex.getJSONObject(it)
                Expense(e.getString("id"), e.getString("cat"), e.getDouble("amt"),
                    e.getString("date"), e.optInt("odo"), e.optString("note"))
            },
            (0 until mn.length()).map {
                val m = mn.getJSONObject(it)
                MntItem(m.getString("id"), m.getString("name"), m.optInt("km"),
                    m.optInt("mo"), m.optInt("lastKm"), m.optString("lastDate"))
            }
        )
    }
}
