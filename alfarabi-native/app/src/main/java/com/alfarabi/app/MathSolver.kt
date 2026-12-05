package com.alfarabi.app

import java.math.BigInteger

/** محلل رياضيات برمجي (بدون ذكاء صناعي): حساب، تبسيط، معادلات خطية وتربيعية وأعلى، وأنظمة معادلات — بخطوات عربية */
class Fr private constructor(val n: BigInteger, val d: BigInteger) : Comparable<Fr> {
    companion object {
        val ZERO = Fr(BigInteger.ZERO, BigInteger.ONE); val ONE = Fr(BigInteger.ONE, BigInteger.ONE)
        fun of(n: BigInteger, d: BigInteger = BigInteger.ONE): Fr {
            require(d.signum() != 0)
            var a = n; var b = d; if (b.signum() < 0) { a = a.negate(); b = b.negate() }
            val g = a.gcd(b); if (g.signum() != 0 && g != BigInteger.ONE) { a /= g; b /= g }
            return Fr(a, b)
        }
        fun of(i: Long) = of(BigInteger.valueOf(i))
        fun parse(s: String): Fr? = try {
            if (s.contains('.')) { val (a, b) = s.split('.'); of(BigInteger(a.ifEmpty { "0" } + b), BigInteger.TEN.pow(b.length)) } else of(BigInteger(s))
        } catch (_: Throwable) { null }
    }
    operator fun plus(o: Fr) = of(n * o.d + o.n * d, d * o.d)
    operator fun minus(o: Fr) = of(n * o.d - o.n * d, d * o.d)
    operator fun times(o: Fr) = of(n * o.n, d * o.d)
    operator fun div(o: Fr) = of(n * o.d, d * o.n)
    operator fun unaryMinus() = of(n.negate(), d)
    fun isZero() = n.signum() == 0
    fun isInt() = d == BigInteger.ONE
    override fun compareTo(other: Fr) = (n * other.d).compareTo(other.n * d)
    override fun equals(other: Any?) = other is Fr && n == other.n && d == other.d
    override fun hashCode() = n.hashCode() * 31 + d.hashCode()
    fun toDouble() = n.toDouble() / d.toDouble()
    fun pow(e: Int): Fr { var r = ONE; repeat(e) { r *= this }; return r }
    override fun toString() = if (isInt()) n.toString() else "$n/$d"
    fun dec(): String { val v = toDouble(); val s = String.format(java.util.Locale.US, "%.6f", v).trimEnd('0').trimEnd('.'); return s }
}

/** حدود متعددة بعدة متغيرات: المفتاح = خريطة مرتبة (متغير → أس) */
class MP(val t: Map<Map<Char, Int>, Fr>) {
    companion object {
        fun c(f: Fr) = MP(if (f.isZero()) emptyMap() else mapOf(emptyMap<Char, Int>() to f))
        fun v(ch: Char) = MP(mapOf(mapOf(ch to 1) to Fr.ONE))
    }
    operator fun plus(o: MP): MP { val m = t.toMutableMap(); for ((k, v) in o.t) { val s = (m[k] ?: Fr.ZERO) + v; if (s.isZero()) m.remove(k) else m[k] = s }; return MP(m) }
    operator fun unaryMinus() = MP(t.mapValues { -it.value })
    operator fun minus(o: MP) = this + (-o)
    operator fun times(o: MP): MP {
        val m = HashMap<Map<Char, Int>, Fr>()
        for ((k1, v1) in t) for ((k2, v2) in o.t) {
            val k = HashMap<Char, Int>(k1); for ((ch, e) in k2) k[ch] = (k[ch] ?: 0) + e
            val kk = k.toSortedMap().toMap(); val s = (m[kk] ?: Fr.ZERO) + v1 * v2
            if (s.isZero()) m.remove(kk) else m[kk] = s
        }
        return MP(m)
    }
    fun pow(e: Int): MP { var r = c(Fr.ONE); repeat(e) { r = r * this }; return r }
    fun isConst() = t.keys.all { it.isEmpty() }
    fun constVal(): Fr = t[emptyMap()] ?: Fr.ZERO
    fun vars(): Set<Char> = t.keys.flatMap { it.keys }.toSet()
    fun degIn(ch: Char) = t.keys.maxOfOrNull { it[ch] ?: 0 } ?: 0
    /** معاملات متغير واحد: الدرجة ← المعامل (ثابت فقط) */
    fun uni(ch: Char): Map<Int, Fr>? { val m = HashMap<Int, Fr>(); for ((k, v) in t) { if (k.keys.any { it != ch }) return null; val e = k[ch] ?: 0; m[e] = (m[e] ?: Fr.ZERO) + v }; return m }
}

private class MathErr(m: String) : Exception(m)

private class Parser(src: String) {
    val s = src; var i = 0
    fun fail(m: String): Nothing = throw MathErr(m)
    fun peek(): Char = if (i < s.length) s[i] else '\u0000'
    fun parse(): MP { val r = expr(); if (i < s.length) fail("رمز غير مفهوم: «${s[i]}»"); return r }
    fun expr(): MP {
        var r = term()
        while (true) { val ch = peek(); if (ch == '+') { i++; r += term() } else if (ch == '-') { i++; r -= term() } else break }
        return r
    }
    fun term(): MP {
        var r = unary()
        while (true) {
            val ch = peek()
            if (ch == '*') { i++; r *= unary() }
            else if (ch == '/') { i++; val d = unary(); if (!d.isConst() || d.constVal().isZero()) fail("القسمة على متغير أو صفر غير مدعومة"); r *= MP.c(Fr.ONE / d.constVal()) }
            else if (ch == '(' || ch.isLetter() || ch.isDigit() || ch == '.' || ch == '√') r *= unary()
            else break
        }
        return r
    }
    fun unary(): MP { val ch = peek(); if (ch == '-') { i++; return -unary() }; if (ch == '+') { i++; return unary() }; return power() }
    fun power(): MP {
        val b = atom()
        if (peek() == '^') {
            i++; var neg = false; if (peek() == '-') { neg = true; i++ }
            val e = atom(); if (!e.isConst() || !e.constVal().isInt()) fail("الأس لازم يكون عدداً صحيحاً")
            var n = e.constVal().n.toInt(); if (n > 12 || n < 0 && !b.isConst()) fail("الأس غير مدعوم"); if (neg) n = -n
            return if (n >= 0) b.pow(n) else { if (b.constVal().isZero()) fail("قسمة على صفر"); MP.c(Fr.ONE / b.constVal().pow(-n)) }
        }
        return b
    }
    fun atom(): MP {
        val ch = peek()
        if (ch == '(') { i++; val r = expr(); if (peek() != ')') fail("قوس ناقص"); i++; return r }
        if (ch == '√') {
            i++; val a = if (peek() == '(') { i++; val r = expr(); if (peek() != ')') fail("قوس ناقص"); i++; r } else atom()
            if (!a.isConst()) fail("الجذر لمتغير غير مدعوم")
            val f = a.constVal(); val sn = isqrt(f.n); val sd = isqrt(f.d)
            if (f.n.signum() < 0 || sn == null || sd == null) fail("الجذر ما يطلع عدد نسبي: ${f.dec()}")
            return MP.c(Fr.of(sn, sd))
        }
        if (ch.isDigit() || ch == '.') {
            val st = i; while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            return MP.c(Fr.parse(s.substring(st, i)) ?: fail("رقم غير صحيح"))
        }
        if (ch.isLetter()) { i++; return MP.v(ch) }
        fail(if (ch == '\u0000') "العبارة ناقصة" else "رمز غير مفهوم: «$ch»")
    }
    private fun isqrt(n: BigInteger): BigInteger? { if (n.signum() < 0) return null; val r = n.sqrt(); return if (r * r == n) r else null }
}

object MathSolver {
    private fun norm(src: String): String {
        var s = src
        val ar = "٠١٢٣٤٥٦٧٨٩"; ar.forEachIndexed { i, c -> s = s.replace(c, '0' + i) }
        s = s.replace("²", "^2").replace("³", "^3").replace("×", "*").replace("·", "*").replace("÷", "/").replace("−", "-").replace("–", "-").replace("—", "-")
            .replace("،", ",").replace("٫", ".").replace("{", "(").replace("}", ")").replace("[", "(").replace("]", ")").replace("：", ":")
            .replace(Regex("(\\d)\\s*[xX]\\s*(\\d)"), "$1*$2")
        return s.filter { !it.isWhitespace() }
    }
    private fun parse(e: String): MP = Parser(e).parse()
    private fun fmtPoly(p: MP, ch: Char? = null): String {
        if (p.t.isEmpty()) return "0"
        val items = p.t.entries.sortedWith(compareByDescending<Map.Entry<Map<Char, Int>, Fr>> { it.key.values.sum() }.thenBy { it.key.keys.joinToString("") })
        val sb = StringBuilder()
        items.forEachIndexed { idx, (k, v) ->
            val neg = v < Fr.ZERO; val a = if (neg) -v else v
            if (idx == 0) { if (neg) sb.append("-") } else sb.append(if (neg) " - " else " + ")
            val mon = k.entries.joinToString("") { (c, e) -> if (e == 1) "$c" else "$c^$e" }
            val at = if (a.isInt()) a.toString() else "(${a})"
            if (mon.isEmpty()) sb.append(at) else { if (a != Fr.ONE) sb.append(at); sb.append(mon) }
        }
        return sb.toString()
    }
    private fun num(f: Fr) = if (f.isInt()) f.toString() else "${f} (≈ ${f.dec()})"

    /** يحل النص كاملاً: كل سطر/مقطع معادلة أو عبارة. يرجّع شرحاً بالعربي أو null إذا ما فهم شي */
    fun solve(text: String): String {
        val lines = text.split('\n', ';', '،', ',').map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return "اكتب أو حدّد معادلة أو عملية حسابية."
        return try {
            val eqs = lines.filter { it.count { c -> c == '=' } == 1 }
            if (eqs.size >= 2 && eqs.size == lines.size) system(eqs)
            else lines.joinToString("\n\n──────\n\n") { one(it) }
        } catch (e: MathErr) { "ما قدرت أحلها: ${e.message}\nتأكد من كتابة المعادلة بالحقل (مثال: 2x + 5 = 11)" }
        catch (e: Throwable) { "ما قدرت أحلها، تأكد من كتابة المعادلة بالحقل." }
    }

    private fun one(line: String): String {
        val s = norm(line)
        if (s.count { it == '=' } > 1) throw MathErr("أكثر من علامة يساوي")
        if ('=' in s) {
            val (l, r) = s.split('=').let { it[0] to it[1] }
            if (l.isEmpty() || r.isEmpty()) throw MathErr("طرف المعادلة ناقص")
            val L = parse(l); val R = parse(r); val P = L - R
            val vs = P.vars()
            val sb = StringBuilder("المعادلة: ${fmtPoly(L)} = ${fmtPoly(R)}\n")
            if (vs.isEmpty()) return sb.append(if (P.constVal().isZero()) "الطرفان متساويان دائماً ✓" else "الطرفان غير متساويين، المعادلة خطأ").toString()
            if (vs.size > 1) throw MathErr("أكثر من مجهول: اكتب معادلتين أو أكثر بأسطر منفصلة لحل نظام")
            val x = vs.first(); val c = P.uni(x) ?: throw MathErr("صيغة غير مدعومة")
            val deg = c.keys.maxOrNull() ?: 0
            if (L.degIn(x) != 0 || R.degIn(x) != 0) { /* تبسيط عرض */ }
            sb.append("ننقل كل شي لطرف واحد: ${fmtPoly(P)} = 0\n")
            return sb.append(solveUni(x, c, deg)).toString()
        }
        val P = parse(s)
        return if (P.isConst()) "العملية: ${line.trim()}\nالناتج = ${num(P.constVal())}"
        else "العبارة بعد التبسيط والفك:\n${fmtPoly(P)}"
    }

    private fun solveUni(x: Char, c: Map<Int, Fr>, deg: Int): String {
        val sb = StringBuilder()
        fun co(i: Int) = c[i] ?: Fr.ZERO
        when (deg) {
            0 -> return "لا يوجد مجهول: " + if (co(0).isZero()) "المعادلة صحيحة لكل قيمة" else "المعادلة مستحيلة (لا يوجد حل)"
            1 -> {
                val a = co(1); val b = co(0)
                sb.append("${fmtPoly(MP.v(x) * MP.c(a))} = ${-b}\n")
                if (a != Fr.ONE) sb.append("نقسم الطرفين على $a\n")
                sb.append("$x = ${num(-b / a)}")
            }
            2 -> sb.append(quad(x, co(2), co(1), co(0)))
            else -> {
                val roots = ratRoots(c, deg)
                if (roots.isEmpty()) throw MathErr("معادلة من الدرجة $deg بدون جذور نسبية، غير مدعومة")
                sb.append("نجرّب الجذور النسبية ونقسّم (طريقة القسمة التركيبية)\n")
                var cur = (0..deg).map { co(it) }.toMutableList()
                val found = ArrayList<Fr>()
                for (r in roots) { while (cur.size > 1 && evalAt(cur, r).isZero()) { found.add(r); cur = synth(cur, r) } }
                sb.append("الجذور النسبية: " + found.joinToString("، ") { "$x = ${num(it)}" })
                if (cur.size == 3) sb.append("\nالباقي معادلة تربيعية:\n" + quad(x, cur[2], cur[1], cur[0]))
                else if (cur.size > 3) sb.append("\nيبقى جزء من الدرجة ${cur.size - 1} بدون جذور نسبية")
            }
        }
        return sb.toString()
    }
    private fun evalAt(cs: List<Fr>, r: Fr): Fr { var s = Fr.ZERO; for (i in cs.indices.reversed()) s = s * r + cs[i]; return s }
    private fun synth(cs: List<Fr>, r: Fr): MutableList<Fr> { // cs من الدرجة الصغرى للكبرى
        val hi = cs.reversed(); val out = ArrayList<Fr>(); var acc = Fr.ZERO
        for ((i, v) in hi.withIndex()) { acc = acc * r + v; if (i < hi.size - 1) out.add(acc) }
        return out.reversed().toMutableList()
    }
    private fun ratRoots(c: Map<Int, Fr>, deg: Int): List<Fr> {
        val cs = (0..deg).map { c[it] ?: Fr.ZERO }
        var lcm = BigInteger.ONE; for (f in cs) lcm = lcm * f.d / lcm.gcd(f.d)
        val ints = cs.map { (it * Fr.of(lcm)).n }
        var k = 0; while (k <= deg && ints[k].signum() == 0) k++
        val out = ArrayList<Fr>(); if (k > 0) out.add(Fr.ZERO)
        val a0 = ints[k].abs(); val an = ints[deg].abs()
        if (a0.bitLength() > 40 || an.bitLength() > 40) return out
        fun divs(n: BigInteger): List<BigInteger> { val l = ArrayList<BigInteger>(); var i = 1L; val nn = n.toLong(); while (i * i <= nn) { if (nn % i == 0L) { l.add(BigInteger.valueOf(i)); l.add(BigInteger.valueOf(nn / i)) }; i++ }; return l.distinct() }
        for (p in divs(a0)) for (q in divs(an)) for (sg in listOf(1, -1)) { val r = Fr.of(p * BigInteger.valueOf(sg.toLong()), q); if (evalAt(cs, r).isZero() && r !in out) out.add(r) }
        return out
    }
    private fun quad(x: Char, a: Fr, b: Fr, c: Fr): String {
        val sb = StringBuilder("نستخدم القانون العام: a = $a ، b = $b ، c = $c\n")
        val D = b * b - Fr.of(4) * a * c
        sb.append("المميّز Δ = b² − 4ac = ${D}\n")
        if (D < Fr.ZERO) return sb.append("Δ سالب، لا يوجد حل حقيقي").toString()
        val sn = D.n.sqrt(); val sd = D.d.sqrt()
        if (sn * sn == D.n && sd * sd == D.d) {
            val sq = Fr.of(sn, sd); val x1 = (-b + sq) / (Fr.of(2) * a); val x2 = (-b - sq) / (Fr.of(2) * a)
            return if (x1 == x2) sb.append("Δ = 0 ← حل واحد مكرر:\n$x = ${num(x1)}").toString()
            else sb.append("√Δ = ${sq}\n$x₁ = (−b + √Δ) / 2a = ${num(x1)}\n$x₂ = (−b − √Δ) / 2a = ${num(x2)}").toString()
        }
        val dd = D.toDouble(); val s = Math.sqrt(dd); val av = a.toDouble(); val bv = b.toDouble()
        val f = { v: Double -> String.format(java.util.Locale.US, "%.5f", v).trimEnd('0').trimEnd('.') }
        return sb.append("√Δ ليس عدداً نسبياً (≈ ${f(s)})\n$x₁ ≈ ${f((-bv + s) / (2 * av))}\n$x₂ ≈ ${f((-bv - s) / (2 * av))}").toString()
    }

    private fun system(eqs: List<String>): String {
        val ps = eqs.map { val s = norm(it); val (l, r) = s.split('=').let { p -> p[0] to p[1] }; parse(l) - parse(r) }
        val vars = ps.flatMap { it.vars() }.toSortedSet().toList()
        if (vars.isEmpty()) throw MathErr("لا يوجد مجهول")
        if (ps.size != vars.size) throw MathErr("عدد المعادلات (${ps.size}) لازم يساوي عدد المجهولات (${vars.size})")
        val m = ps.map { p ->
            for (k in p.t.keys) if (k.values.sum() > 1) throw MathErr("النظام لازم يكون خطياً")
            vars.map { v -> p.t[mapOf(v to 1)] ?: Fr.ZERO } + (-(p.t[emptyMap()] ?: Fr.ZERO))
        }.map { it.toMutableList() }.toMutableList()
        val sb = StringBuilder("نظام من ${ps.size} معادلات خطية، نحله بالحذف (غاوس):\n")
        val n = vars.size
        for (col in 0 until n) {
            val piv = (col until n).firstOrNull { !m[it][col].isZero() } ?: throw MathErr("النظام ما له حل وحيد")
            val t = m[piv]; m[piv] = m[col]; m[col] = t
            val pv = m[col][col]; for (j in 0..n) m[col][j] = m[col][j] / pv
            for (r in 0 until n) if (r != col && !m[r][col].isZero()) { val f = m[r][col]; for (j in 0..n) m[r][j] = m[r][j] - f * m[col][j] }
        }
        vars.forEachIndexed { i, v -> sb.append("$v = ${num(m[i][n])}\n") }
        return sb.toString().trim()
    }

    /** ينظّف نص الـOCR: يبقي الأسطر الرياضية فقط ويشيل الترقيم والكلمات */
    fun clean(raw: String): String {
        val out = ArrayList<String>()
        for (ln in raw.lines()) {
            var s = ln.trim().replace(Regex("^\\(?[0-9a-zA-Z][\\).:]\\s+"), "")
            s = s.replace(Regex("[™⌃ˆ]"), "^").replace("X", "x").replace(Regex("[A-Za-z]{2,}[:.,]?"), " ").replace(Regex("\\s+"), " ").trim()
            val hasMath = s.any { it.isDigit() } && s.any { it in "+-*/=^()×÷" || it.isLetter() }
            if (hasMath) out.add(s)
        }
        return out.joinToString("\n")
    }

    /** جواب مختصر للكتابة بجنب السؤال بالصورة */
    fun short(sol: String): String {
        if (sol.isBlank() || sol.startsWith("ما قدرت")) return ""
        val ls = sol.lines().map { it.trim() }
        ls.firstOrNull { it.startsWith("الناتج =") }?.let { return it.removePrefix("الناتج").trim() }
        val eq = ls.filter { Regex("^[A-Za-z\\u0600-\\u06FF][₁₂]? [=≈] .+").matches(it) && !it.startsWith("المعادلة") }
        if (eq.isNotEmpty()) return eq.map { x -> val p = x.split(" = "); if (p.size > 2) p.first() + " = " + p.last() else x }.joinToString("   ").replace(Regex(" \\(≈ [^)]*\\)"), "")
        ls.firstOrNull { it.contains("لا يوجد حل") || it.contains("مستحيلة") }?.let { return "لا يوجد حل" }
        return ls.lastOrNull().orEmpty().take(40)
    }
}
