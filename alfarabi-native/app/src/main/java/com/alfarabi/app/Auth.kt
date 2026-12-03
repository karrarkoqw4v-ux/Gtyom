package com.alfarabi.app

import android.content.Context
import org.json.JSONObject

/** الدخول: نفس قواعد التحقق بالتطبيق الحالي، ويوصل لنفس الحساب (نفس البريد الداخلي) حتى تبقى المحادثات والبيانات */
object Auth {
    class Res(val acc: Account? = null, val err: String = "")

    private fun school(c: Context): School? {
        if (Store.school == null || Store.school!!.students.isEmpty()) Store.refreshSchool(c)
        return Store.school
    }

    /** يبحث عن الحساب بالبريد الداخلي، وإذا ما موجود ينشئه بنفس شكل الويب */
    private fun enter(c: Context, p: JSONObject): Res {
        val em = Match.emailFor(p.optString("role"), p.optString("name"), p.optString("grade"), p.optString("subject"), p.optString("child"))
        /* البحث المفهرس بالبريد؛ القاعدة الحقيقية ما بيها فهرس للبريد فنرجع لقائمة الحسابات كاملة */
        val t = Net.get(c, "accounts", "?orderBy=%22email%22&equalTo=" + Net.q("\"$em\""))
            ?: Net.get(c, "accounts", timeout = 30000)
            ?: return Res(err = "تعذّر الاتصال بقاعدة المدرسة، تأكد من الإنترنت")
        val found = Net.obj(t)?.let { o -> o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.firstOrNull { it.optString("email") == em } }
        val acc: JSONObject
        if (found != null) {
            if (found.optBoolean("kicked")) return Res(err = "هذا الحساب موقوف")
            acc = found
            if (p.optString("role") == "parent" && p.optString("phone").isNotEmpty() && acc.optString("phone") != p.optString("phone")) {
                acc.put("phone", p.optString("phone")); Net.put(c, "accounts/a" + Net.okKey(acc.opt("createdAt").toString()), acc.toString())
            }
        } else {
            acc = JSONObject(p.toString())
            val now = System.currentTimeMillis()
            acc.put("email", em).put("fuid", "").put("pass", "").put("photo", "").put("createdAt", now)
            if (!Net.put(c, "accounts/a$now", acc.toString())) return Res(err = "تعذّر إنشاء الحساب، حاول مرة ثانية")
        }
        val a = Account(acc); Store.saveSession(c, a); return Res(a)
    }

    /** الباركود: نفس منطق الويب (المعرّف أو كلمة السر، أو المعرّف داخل نص أطول) */
    fun byCode(c: Context, raw: String): Student? {
        val t = raw.trim().uppercase().map { ch -> if (ch in '٠'..'٩') ('0' + (ch - '٠')) else ch }.joinToString("")
        if (t.isEmpty()) return null
        fun find(s: School?): Student? {
            val r = s?.students ?: return null
            return r.firstOrNull { it.accountId.uppercase() == t || it.password.uppercase() == t }
                ?: r.firstOrNull { val i = it.accountId.uppercase(); i.isNotEmpty() && Regex("(^|[^A-Z0-9])" + Regex.escape(i) + "($|[^A-Z0-9])").containsMatchIn(t) }
        }
        return find(school(c)) ?: (if (Store.refreshSchool(c)) find(Store.school) else null)
    }
    fun enterStudent(c: Context, st: Student): Res =
        if (st.stopped) Res(err = "نعتذر منك، تم إيقاف حسابك من إدارة المدرسة. يرجى التواصل مع الإدارة.") else enter(c, JSONObject().put("role", "student").put("name", st.name).put("accountId", st.accountId).put("password", st.password).put("grade", st.grade))

    fun student(c: Context, name: String, id0: String, pw0: String, grade: String): Res {
        val id = id0.trim().uppercase(); val pw = pw0.trim()
        /* الاسم الثلاثي مطلوب، إلا إذا الإدارة مسجلته بأقل من ثلاثة وكتبه نفسه بالضبط */
        val exactShort = Store.school?.students?.any { it.accountId.uppercase() == id && Match.norm(it.name) == Match.norm(name) } == true
        if (!exactShort && Match.norm(name).split(" ").filter { it.isNotEmpty() }.size < 3) return Res(err = "يرجى كتابة الاسم الثلاثي كاملاً")
        if (id.isEmpty()) return Res(err = "يرجى إدخال معرّف الطالب")
        if (pw.isEmpty()) return Res(err = "يرجى إدخال كلمة السر")
        if (grade.isEmpty()) return Res(err = "يرجى اختيار الصف")
        var sc = school(c) ?: return Res(err = "تعذّر الاتصال بقاعدة المدرسة، تأكد من الإنترنت")
        fun idMatch(s: School) = s.students.filter { it.accountId.uppercase() == id }
        var ids = idMatch(sc)
        var st = ids.firstOrNull { Match.gradeEq(it.grade, grade) && it.password.uppercase() == pw.uppercase() && (Match.sameStudentName(it.name, name) || Match.norm(it.name) == Match.norm(name)) }
        if (st == null && Store.refreshSchool(c)) { sc = Store.school!!; ids = idMatch(sc); st = ids.firstOrNull { Match.gradeEq(it.grade, grade) && it.password.uppercase() == pw.uppercase() && (Match.sameStudentName(it.name, name) || Match.norm(it.name) == Match.norm(name)) } }
        if (st == null) {
            val r = when {
                ids.isEmpty() -> "المعرّف غير موجود في قائمة الطلاب. راجع المعرّف المكتوب."
                ids.none { it.password.uppercase() == pw.uppercase() } -> "كلمة السر غير صحيحة لهذا المعرّف."
                ids.none { Match.gradeEq(it.grade, grade) } -> "الصف المختار لا يطابق صف هذا المعرّف."
                else -> "الاسم لا يطابق الاسم المسجل لهذا المعرّف."
            }
            return Res(err = r)
        }
        if (st.stopped) return Res(err = "نعتذر منك، تم إيقاف حسابك من إدارة المدرسة. يرجى التواصل مع الإدارة.")
        return enter(c, JSONObject().put("role", "student").put("name", st.name).put("accountId", st.accountId).put("password", st.password).put("grade", st.grade))
    }

    fun teacher(c: Context, name: String, id0: String, grade: String, subject: String): Res {
        val id = id0.trim().uppercase()
        if (!Regex("^[A-Z][A-Z0-9]{3,7}$").matches(id)) return Res(err = "اكتب معرّف حسابك الصحيح كما أعطته لك الإدارة")
        if (Match.norm(name).split(" ").filter { it.isNotEmpty() }.size < 3) return Res(err = "يرجى كتابة الاسم الثلاثي كاملاً")
        if (grade.isEmpty()) return Res(err = "يرجى اختيار الصف")
        if (subject.isEmpty()) return Res(err = "يرجى اختيار المادة الدراسية")
        fun ok(s: School?) = s?.teachers?.any { Match.norm(it.name) == Match.norm(name) && Match.gradeEq(it.grade, grade) && Match.subjKey(it.subject) == Match.subjKey(subject) && it.accountId.uppercase() == id } == true
        if (!ok(school(c)) && !(Store.refreshSchool(c) && ok(Store.school))) return Res(err = "البيانات غير مطابقة لسجل المدرّسين، راجع الإدارة")
        if (Store.school?.teachers?.any { it.accountId.uppercase() == id && it.stopped } == true) return Res(err = "نعتذر منك، تم إيقاف حسابك من إدارة المدرسة. يرجى التواصل مع الإدارة.")
        return enter(c, JSONObject().put("role", "teacher").put("name", name.trim()).put("accountId", id).put("grade", grade).put("subject", subject))
    }

    private fun codeNorm(x: String) = x.trim().uppercase().replace(Regex("\\s+"), "")
    private fun digits(x: String) = x.replace(Regex("\\D"), "").trimStart('0')

    fun parentNew(c: Context, parent: String, child: String, grade: String, phone0: String, code: String): Res {
        val phone = phone0.replace(Regex("[^0-9]"), "").trimStart('0')
        if (Match.norm(parent).split(" ").filter { it.isNotEmpty() }.size < 2) return Res(err = "يرجى كتابة اسمك")
        if (Match.norm(child).split(" ").filter { it.isNotEmpty() }.size < 3) return Res(err = "يرجى كتابة اسم الابن الثلاثي كاملاً")
        if (grade.isEmpty()) return Res(err = "يرجى اختيار صف الابن")
        if (!Regex("^7[0-9]{9}$").matches(phone)) return Res(err = "رقم الهاتف غير صحيح، أكمل الرقم بعد 964+")
        if (codeNorm(code).isEmpty()) return Res(err = "يرجى إدخال معرّف الابن أو كلمة السر")
        val nchild = Match.norm(child)
        fun named(s: School?) = s?.students?.any { Match.norm(it.name) == nchild && Match.gradeEq(it.grade, grade) } == true
        fun match(st: Student) = Match.norm(st.name) == nchild && Match.gradeEq(st.grade, grade) && (
            (st.password.isNotEmpty() && codeNorm(st.password) == codeNorm(code)) ||
            (st.accountId.isNotEmpty() && (codeNorm(st.accountId) == codeNorm(code) || (digits(code).length >= 2 && Regex("^[A-Za-z]{0,2}\\s?\\d+$").matches(code.trim()) && digits(st.accountId) == digits(code)))))
        if (!named(school(c)) && !(Store.refreshSchool(c) && named(Store.school))) return Res(err = "لم يتم العثور على اسم الابن، تواصل مع الإدارة")
        if (Store.school?.students?.any { match(it) } != true) return Res(err = "معرّف الابن أو كلمة السر غير صحيحة")
        return enter(c, JSONObject().put("role", "parent").put("name", parent.trim()).put("child", child.trim()).put("grade", grade).put("phone", "+964$phone"))
    }

    fun parentPrev(c: Context, child: String, pass: String, me: String = ""): Res {
        if (Match.norm(child).split(" ").filter { it.isNotEmpty() }.size < 3) return Res(err = "يرجى كتابة اسم الابن الثلاثي كاملاً")
        if (pass.trim().isEmpty()) return Res(err = "يرجى إدخال كلمة السر")
        fun find(s: School?) = s?.students?.firstOrNull { Match.sameStudentName(it.name, child) && it.password.trim().uppercase() == pass.trim().uppercase() }
        val st = find(school(c)) ?: (if (Store.refreshSchool(c)) find(Store.school) else null)
            ?: return Res(err = if (Store.school?.students?.any { Match.sameStudentName(it.name, child) } == true) "كلمة السر غير صحيحة" else "لم يتم العثور على اسم الابن")
        val gr = listOf("1", "2", "3", "4", "5").firstOrNull { Match.gradeEq(st.grade, it) } ?: st.grade
        val t = Net.get(c, "accounts", "?orderBy=%22role%22&equalTo=%22parent%22") ?: Net.get(c, "accounts")
            ?: return Res(err = "تعذّر الاتصال بقاعدة المدرسة")
        val o = Net.obj(t) ?: JSONObject()
        val all = o.keys().asSequence().mapNotNull { o.optJSONObject(it) }.filter { it.optString("role") == "parent" && Match.norm(it.optString("child")) == Match.norm(st.name) && Match.gradeEq(it.optString("grade"), gr) }.toList()
        if (all.isEmpty()) return Res(err = "لا يوجد تسجيل سابق لولي أمر هذا الطالب، اختر «تسجيل جديد»")
        /* الطالب له أكثر من ولي أمر (أب وأم مثلاً): نحدد الحساب باسم ولي الأمر */
        val ex = if (all.size == 1) all[0] else {
            val n = Match.norm(me)
            all.firstOrNull { n.isNotEmpty() && (Match.norm(it.optString("name")) == n || Match.norm(it.optString("name")).contains(n) || n.contains(Match.norm(it.optString("name")))) }
                ?: return Res(err = "هذا الطالب مسجّل له أكثر من ولي أمر. اكتب اسمك بالحقل الأخير حتى ندخلك لحسابك.")
        }
        return enter(c, JSONObject().put("role", "parent").put("name", ex.optString("name")).put("child", ex.optString("child")).put("grade", ex.optString("grade")).put("phone", ex.optString("phone")))
    }
}
