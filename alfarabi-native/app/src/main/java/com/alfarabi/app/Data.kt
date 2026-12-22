package com.alfarabi.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.text.Normalizer

val DAYS5 = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس")
val GN = mapOf("1" to "الأول متوسط", "2" to "الثاني متوسط", "3" to "الثالث متوسط", "4" to "الرابع العلمي", "5" to "الخامس العلمي")
fun gradeName(g: String) = GN[g] ?: g

data class Student(val name: String, val accountId: String, val password: String, val grade: String, val status: String = "") {
    val stopped get() = status == "disabled" || status == "inactive"
}
data class Teacher(val name: String, val accountId: String, val grade: String, val subject: String, val status: String = "", val ver: Boolean = false) {
    val stopped get() = status == "disabled" || status == "inactive"
}
data class Ann(val id: String, val title: String, val desc: String, val image: String, val target: String, val targetLabel: String, val ts: Long)
data class Rec(val o: JSONObject) {
    val k get() = o.optString("k"); val id get() = o.optString("id"); val ts get() = o.optLong("ts")
    fun s(n: String) = o.optString(n, "").let { if (it == "null") "" else it }
}

class School(
    val name: String, val logo: String, val students: List<Student>, val teachers: List<Teacher>,
    val schedule: Map<String, Map<String, List<String>>>, val anns: List<Ann>, val phones: List<String>,
    val phoneLabels: List<String> = emptyList(), val groups: Map<String, String> = emptyMap(), val days: Map<String, Pair<String, String>> = emptyMap(), val bio: String = "", val links: List<Pair<String, String>> = emptyList(),
    val groupImgs: Map<String, String> = emptyMap(), val cover: String = "", val loc: String = "",
    /** بيانات الكروب الكاملة: الوصف والأرقام والروابط (school/groups/<g>) */
    val groupInfo: Map<String, JSONObject> = emptyMap()
)

data class Account(val o: JSONObject) {
    val role get() = o.optString("role"); val name get() = o.optString("name"); val grade get() = o.optString("grade")
    val subject get() = o.optString("subject"); val child get() = o.optString("child"); val email get() = o.optString("email")
    val createdAt get() = o.opt("createdAt")?.toString() ?: ""
    /** نفس معرّف المستخدم بالويب: createdAt أو الاسم */
    val uid get() = createdAt.ifEmpty { name }
    val first get() = name.trim().split(Regex("\\s+")).firstOrNull() ?: ""
    val roleName get() = when (role) { "student" -> "طالب"; "teacher" -> "مدرّس"; "parent" -> "ولي أمر"; "admin" -> "الإدارة"; else -> "" }
}

object Store {
    fun prefs(c: Context): SharedPreferences = c.getSharedPreferences("afn", Context.MODE_PRIVATE)

    // ===== الجلسة =====
    fun session(c: Context): Account? = prefs(c).getString("acc", null)?.let { Net.obj(it) }?.let { Account(it) }
    fun saveSession(c: Context, a: Account) = prefs(c).edit().putString("acc", a.o.toString()).apply()
    fun logout(c: Context) = prefs(c).edit().remove("acc").apply()

    var dark: Boolean = false
    fun loadTheme(c: Context) { dark = prefs(c).getBoolean("dark2", true) }   // التصميم الجديد داكن افتراضياً، ويتغير من الإعدادات
    fun setDark(c: Context, v: Boolean) { dark = v; prefs(c).edit().putBoolean("dark2", v).apply() }

    // ===== بيانات المدرسة =====
    @Volatile var school: School? = null
    @Volatile var recs: List<Rec> = emptyList()

    fun loadCached(c: Context) {
        prefs(c).getString("school", null)?.let { Net.obj(it) }?.let { school = parseSchool(it) }
        prefs(c).getString("recs", null)?.let { Net.obj(it) }?.let { recs = parseRecs(it) }
    }

    /** يجلب بيانات المدرسة من القاعدة (قراءة فقط) */
    fun refreshSchool(c: Context): Boolean {
        val t = Net.get(c, "school") ?: return false
        val o = Net.obj(t) ?: return false
        school = parseSchool(o); prefs(c).edit().putString("school", t).apply(); return true
    }

    fun refreshRecs(c: Context): Boolean {
        val t = Net.get(c, "records", "?orderBy=%22%24key%22&limitToLast=600") ?: return false
        val o = Net.obj(t) ?: JSONObject()
        /* القنوات القديمة ممكن تكون خارج آخر 600 سجل: نجلبها بطلب خاص (إذا القاعدة تدعمه) */
        Net.get(c, "records", "?orderBy=%22k%22&equalTo=%22ch%22")?.let { Net.obj(it) }?.let { ch -> for (k in ch.keys()) if (!o.has(k)) o.put(k, ch.opt(k)) }
        recs = parseRecs(o); prefs(c).edit().putString("recs", o.toString()).apply(); return true
    }

    /** نشر سجل (درجة/غياب/تحضير/منشور قناة) بنفس مسار الويب records/r<id> */
    fun addRec(c: Context, r: JSONObject): Boolean {
        val ok = Net.put(c, "records/r" + Net.okKey(r.opt("id").toString()), r.toString())
        if (ok) recs = (listOf(Rec(r)) + recs.filter { it.id != r.opt("id").toString() }).sortedByDescending { it.ts }
        return ok
    }
    fun delRec(c: Context, id: String): Boolean {
        val ok = Net.put(c, "records/r" + Net.okKey(id), "null")
        if (ok) recs = recs.filter { it.id != id }
        return ok
    }
    fun setRec(c: Context, id: String, path: String, json: String): Boolean = Net.put(c, "records/r" + Net.okKey(id) + "/" + path, json)

    fun parseRecs(o: JSONObject): List<Rec> = o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.map { Rec(it) }.sortedByDescending { it.ts }.toList()

    fun parseSchool(o: JSONObject): School {
        val students = Net.objs(o.opt("students")).map {
            Student(it.optString("name"), (it.optString("accountId").ifEmpty { it.optString("accountID").ifEmpty { it.optString("id") } }).trim(), it.optString("password").trim(), it.optString("grade"), it.optString("status"))
        }
        val teachers = Net.objs(o.opt("teachers")).map {
            Teacher(it.optString("name"), (it.optString("accountId").ifEmpty { it.optString("account_id").ifEmpty { it.optString("id") } }).trim(), it.optString("grade"), it.optString("subject"), it.optString("status"),
                it.optInt("ver") == 1 && (it.optLong("vu") == 0L || it.optLong("vu") > System.currentTimeMillis()))
        }
        val sched = HashMap<String, Map<String, List<String>>>()
        /* الجدول بالقاعدة مصفوفة [null, {الأول}, {الثاني}...] أو كائن بمفاتيح الصفوف */
        val scRaw = o.opt("schedule")
        val sc = when (scRaw) { is JSONObject -> scRaw; is org.json.JSONArray -> JSONObject().also { j -> for (i in 0 until scRaw.length()) scRaw.optJSONObject(i)?.let { j.put(i.toString(), it) } }; else -> null }
        sc?.let { sc ->
            for (g in sc.keys()) {
                val days = sc.optJSONObject(g)?.optJSONObject("days") ?: continue
                val m = HashMap<String, List<String>>()
                for (d in days.keys()) m[d] = Net.list(days.opt(d)).map { it.toString().trim() }.filter { it.isNotEmpty() && it.lowercase() !in setOf("x", "-", "—", "null", "0") }   /* "x" بالقاعدة يعني ماكو حصة */
                sched[g] = m
            }
        }
        val info = o.optJSONObject("info") ?: JSONObject()
        val anns = Net.objs(info.opt("announcements")).map {
            Ann(it.optString("id"), it.optString("title"), it.optString("desc").ifEmpty { it.optString("description") }, it.optString("image"),
                it.optString("target", "all"), it.optString("targetLabel"), it.optLong("createdAt", it.optLong("ts")))
        }.sortedByDescending { it.ts }
        return School(o.optString("name").ifEmpty { "ثانوية الفارابي الأهلية للبنين" }, o.optString("logo"), students, teachers, sched, anns,
            Net.list(info.opt("phones")).map { if (it is JSONObject) it.optString("v") else it.toString() },
            Net.list(info.opt("phones")).map { if (it is JSONObject) it.optString("t") else "" },
            o.opt("groups").let { gr -> when (gr) { is org.json.JSONArray -> (0 until gr.length()).mapNotNull { i -> gr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { i.toString() to it } }.toMap()
                is JSONObject -> gr.keys().asSequence().mapNotNull { k -> gr.optJSONObject(k)?.optString("name")?.takeIf { it.isNotBlank() }?.let { k to it } }.toMap(); else -> emptyMap() } } +
                (o.optJSONObject("elearn")?.let { el -> el.keys().asSequence().mapNotNull { k -> el.optJSONObject(k)?.optString("name")?.takeIf { it.isNotBlank() }?.let { k to it } }.toMap() } ?: emptyMap()),
            info.optJSONObject("schoolDays")?.let { d -> d.keys().asSequence().associateWith { k -> (d.optJSONObject(k)?.optString("status") ?: "") to (d.optJSONObject(k)?.optString("note") ?: "") } } ?: emptyMap(),
            info.optString("bio"), Net.objs(info.opt("links")).map { it.optString("t") to it.optString("u") },
            o.opt("groups").let { gr -> when (gr) { is org.json.JSONArray -> (0 until gr.length()).mapNotNull { i -> gr.optJSONObject(i)?.optString("img")?.takeIf { it.length > 8 }?.let { i.toString() to it } }.toMap()
                is JSONObject -> gr.keys().asSequence().mapNotNull { k -> gr.optJSONObject(k)?.optString("img")?.takeIf { it.length > 8 }?.let { k to it } }.toMap(); else -> emptyMap() } } +
                (o.optJSONObject("elearn")?.let { el -> el.keys().asSequence().mapNotNull { k -> el.optJSONObject(k)?.optString("img")?.takeIf { it.length > 8 }?.let { k to it } }.toMap() } ?: emptyMap()),
            info.optString("cover"), info.optJSONObject("loc")?.optString("t") ?: "",
            o.opt("groups").let { gr -> when (gr) { is org.json.JSONArray -> (0 until gr.length()).mapNotNull { i -> gr.optJSONObject(i)?.let { i.toString() to it } }.toMap()
                is JSONObject -> gr.keys().asSequence().mapNotNull { k -> gr.optJSONObject(k)?.let { k to it } }.toMap(); else -> emptyMap() } } +
                (o.optJSONObject("elearn")?.let { el -> el.keys().asSequence().mapNotNull { k -> el.optJSONObject(k)?.let { k to it } }.toMap() } ?: emptyMap()))
    }
}

/** مطابقة الأسماء والهوية: منقولة حرفياً من منطق الدخول بالويب حتى تبقى نفس الحسابات */
object Match {
    fun norm(s: String?): String {
        var t = Normalizer.normalize(s ?: "", Normalizer.Form.NFKC)
        t = t.replace(Regex("[\\u064B-\\u065F\\u0640\\u0670]"), "")
            .replace(Regex("[أإآٱ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')
            .replace(Regex("\\s+"), " ").trim().lowercase()
        return t
    }
    /** djb2 بنفس طريقة الويب (32 بت ثم بدون إشارة، أساس 36) */
    fun sid(str: String): String {
        var h = 5381
        for (ch in str) h = (h shl 5) + h + ch.code
        return (h.toLong() and 0xffffffffL).toString(36)
    }
    fun gradeEq(v0: String?, g: String): Boolean {
        val v = v0 ?: ""
        return v == g || (g == "1" && Regex("(الأول|الاول|اول)").containsMatchIn(v)) || (g == "2" && v.contains("ثاني")) ||
            (g == "3" && v.contains("ثالث")) || (g == "4" && Regex("(الرابع|رابع)").containsMatchIn(v)) || (g == "5" && Regex("(الخامس|خامس)").containsMatchIn(v))
    }
    fun sameStudentName(a: String, b: String): Boolean {
        fun tok(v: String) = norm(v).replace(Regex("[ـ،؛,.!?؟\\-_/]+"), " ").split(Regex("\\s+")).filter { it.isNotEmpty() }.sorted()
        val aa = tok(a); val bb = tok(b)
        return aa.size >= 3 && aa == bb
    }
    fun subjKey(x: String): String {
        val n = norm(x)
        return when {
            n.contains("رياضيات") -> "math"; n.contains("عرب") -> "ar"; n.contains("انكليز") || n.contains("انجليز") -> "en"
            n.contains("اسلام") -> "is"; n.contains("اجتماع") -> "so"; n.contains("احياء") -> "bio"
            n.contains("فيزياء") -> "phy"; n.contains("كيمياء") -> "chem"; n.contains("اخلاق") -> "eth"; n.contains("رياض") -> "sport"
            else -> n
        }
    }
    /** مطابقة اسم الطالب بالسجلات (درجات/غيابات): نفس دالة same بالويب */
    private fun nm(s: String) = s.replace(Regex("[\\s\\u064B-\\u0652]"), "").replace(Regex("[أإآ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')
    fun same(a0: String, b0: String): Boolean { val a = nm(a0); val b = nm(b0); return a.length > 4 && b.length > 4 && (a == b || a.contains(b) || b.contains(a)) }

    fun emailFor(role: String, name: String, grade: String, subject: String, child: String): String {
        val key = listOf(role, norm(name), grade, subject, norm(child)).joinToString("|")
        return role + "." + sid(key) + "@alfarabi.local"
    }
}
