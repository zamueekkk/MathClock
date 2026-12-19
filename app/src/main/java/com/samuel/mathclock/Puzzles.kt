package com.samuel.mathclock

import kotlin.math.abs
import kotlin.random.Random

/** Una expresion cuyo valor es el numero de la hora (1..12). */
data class Puzzle(val nodes: List<Node>, val answer: Int)

object Puzzles {

    private val NORMS: Map<Int, List<IntArray>> = mapOf(
        3 to listOf(intArrayOf(1, 2, 2)),
        5 to listOf(intArrayOf(3, 4)),
        6 to listOf(intArrayOf(2, 4, 4)),
        7 to listOf(intArrayOf(2, 3, 6)),
        9 to listOf(intArrayOf(1, 4, 8), intArrayOf(4, 4, 7)),
        10 to listOf(intArrayOf(6, 8)),
        11 to listOf(intArrayOf(2, 6, 9), intArrayOf(6, 6, 7)),
        12 to listOf(intArrayOf(4, 8, 8))
    )

    private val HYP: Map<Int, Pair<Int, Int>> = mapOf(5 to (3 to 4), 10 to (6 to 8))
    private val LEG: Map<Int, Pair<Int, Int>> = mapOf(
        3 to (5 to 4), 4 to (5 to 3), 5 to (13 to 12), 6 to (10 to 8), 8 to (10 to 6), 12 to (13 to 5)
    )

    fun forHour(hour: Int, epochDay: Long, topics: Int = MathTopic.ALL, salt: Int = 0): Puzzle {
        val r = Random(epochDay * 1009L + hour * 31L + salt)
        val active = MathTopic.values().filter { topics and (1 shl it.ordinal) != 0 }
            .ifEmpty { listOf(MathTopic.LINEAR) }
        val topic = active[r.nextInt(active.size)]
        val kinds = kindsFor(topic, hour)
        return kinds[r.nextInt(kinds.size)](hour, r)
    }

    private fun kindsFor(topic: MathTopic, n: Int): List<(Int, Random) -> Puzzle> {
        val k = mutableListOf<(Int, Random) -> Puzzle>()
        when (topic) {
            MathTopic.LINEAR -> {
                k.add(this::det2); k.add(this::dot3); k.add(this::trace)
                k.add(this::distance); k.add(this::eigen); k.add(this::triple)
                if (n % 2 == 0 && n / 2 in 1..6) k.add(this::dim)
                if (n in NORMS) k.add(this::norm)
                if (n in 1..3) k.add(this::rank)
                if (n in 1..2) k.add(this::nullity)
                if (n == 1) k.add(this::delta)
            }
            MathTopic.BASIC -> {
                k.add(this::bArith); k.add(this::bDiv); k.add(this::bParen); k.add(this::bPower)
                k.add(this::bRoot); k.add(this::bFrac); k.add(this::bPercent)
            }
            MathTopic.ALGEBRA -> {
                k.add(this::linear); k.add(this::aQuadratic); k.add(this::aSystem)
                k.add(this::aLog); k.add(this::aAbs)
            }
            MathTopic.CALCULUS -> {
                k.add(this::derivative); k.add(this::integral); k.add(this::limInf); k.add(this::lnExp)
                k.add(this::sumConst)
                if (n % 2 == 0) k.add(this::limA)
                if (n in TRI) k.add(this::sumTri)
                if (n in ODD) k.add(this::sumOdd)
            }
            MathTopic.PHYSICS -> {
                k.add(this::pRatio); k.add(this::pProduct); k.add(this::pKinetic)
                k.add(this::pOhm); k.add(this::pDensity)
            }
            MathTopic.TRIG -> {
                k.add(this::tIdentity); k.add(this::tValue); k.add(this::tArea); k.add(this::tAngle)
                if (n in HYP) k.add(this::tHyp)
                if (n in LEG) k.add(this::tLeg)
                if (n >= 4 && n % 2 == 0) k.add(this::tPerimeter)
            }
            MathTopic.COMBI -> {
                k.add(this::cBinom); k.add(this::cFactorial); k.add(this::cMod)
                k.add(this::cGcd); k.add(this::cMean)
            }
        }
        return k
    }

    private val TRI = mapOf(1 to 1, 3 to 2, 6 to 3, 10 to 4)
    private val ODD = mapOf(1 to 1, 4 to 2, 9 to 3)

    private fun Int.m(): String = if (this < 0) "−${-this}" else "$this"
    private fun col(vararg v: Int) = Node.M(v.map { listOf(it.m()) }, Br.SQUARE)
    private fun mat(rows: List<List<Int>>, br: Br = Br.SQUARE) =
        Node.M(rows.map { r -> r.map { it.m() } }, br)
    private fun t(s: String, bold: Boolean = false, scale: Float = 1f, dy: Float = 0f, italic: Boolean = false) =
        Node.T(s, bold, italic, scale, dy)
    private fun sub(s: String) = t(s, scale = 0.62f, dy = 0.22f)
    private fun sup(s: String) = t(s, scale = 0.62f, dy = -0.38f)
    private fun paren(vararg n: Node) = Node.G(n.toList(), Br.PAREN)
    private fun frac(num: String, den: String) = Node.F(listOf(t(num)), listOf(t(den)))
    private fun divisors(n: Int) = (1..n).filter { n % it == 0 }
    private fun <T> pick(l: List<T>, r: Random): T = l[r.nextInt(l.size)]
    private fun sgn(x: Int) = if (x < 0) "−" else "+"
    private fun co(x: Int) = if (x == 1) "" else "$x"

    // PLACEHOLDER - full generators will be pushed in next commit if needed
    // Minimal LINEAR generators to keep compile working

    private fun det2(n: Int, r: Random): Puzzle {
        repeat(80) {
            val a = r.nextInt(1, 7)
            val d = r.nextInt(1, 7)
            val p = a * d - n
            val b: Int; val c: Int
            if (p == 0) { b = r.nextInt(0, 6); c = 0 }
            else {
                val divs = (1..9).filter { p % it == 0 && abs(p / it) <= 9 }
                if (divs.isEmpty()) return@repeat
                b = divs[r.nextInt(divs.size)]; c = p / b
            }
            return Puzzle(listOf(t("det"), paren(mat(listOf(listOf(a, b), listOf(c, d))))), n)
        }
        return Puzzle(listOf(t("det"), paren(mat(listOf(listOf(n, 0), listOf(0, 1))))), n)
    }

    private fun dot3(n: Int, r: Random): Puzzle {
        repeat(100) {
            val u = IntArray(3) { r.nextInt(1, 7) }
            val v1 = r.nextInt(-2, 7); val v2 = r.nextInt(-2, 7)
            val rem = n - u[0] * v1 - u[1] * v2
            if (rem % u[2] != 0) return@repeat
            val v3 = rem / u[2]
            if (abs(v3) > 9) return@repeat
            return Puzzle(listOf(col(*u), t(" · "), col(v1, v2, v3)), n)
        }
        return Puzzle(listOf(col(n, 0, 0), t(" · "), col(1, 2, 3)), n)
    }

    private fun trace(n: Int, r: Random): Puzzle {
        val ms = (1..6).filter { n % it == 0 }
        val m = ms[r.nextInt(ms.size)]
        val k = n / m
        return Puzzle(listOf(t("tr(" + co(k) + "I"), sub("$m"), t(")")), n)
    }

    private fun dim(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("dim"), sub("ℝ"), t("(ℂ"), sup("${n / 2}"), t(")")), n)

    private fun norm(n: Int, r: Random): Puzzle {
        val options = NORMS.getValue(n)
        val base = options[r.nextInt(options.size)]
        val v = base.map { if (r.nextBoolean()) it else -it }.shuffled(r).toIntArray()
        return Puzzle(listOf(Node.G(listOf(col(*v)), Br.DBAR)), n)
    }

    private fun distance(n: Int, r: Random): Puzzle {
        val u = intArrayOf(r.nextInt(1, 7), r.nextInt(1, 7))
        val diff: IntArray = when {
            n % 5 == 0 && r.nextBoolean() -> {
                val k = n / 5
                if (r.nextBoolean()) intArrayOf(3 * k, 4 * k) else intArrayOf(4 * k, 3 * k)
            }
            r.nextBoolean() -> intArrayOf(n, 0)
            else -> intArrayOf(0, n)
        }
        val v = intArrayOf(u[0] + diff[0], u[1] + diff[1])
        val (p, q) = if (r.nextBoolean()) u to v else v to u
        return Puzzle(listOf(t("d"), Node.G(listOf(col(p[0], p[1]), t(" , "), col(q[0], q[1])), Br.PAREN)), n)
    }

    private fun lam(a: Int) = when {
        a == 0 -> "−λ"
        a > 0 -> "$a − λ"
        else -> "−${-a} − λ"
    }

    private fun eigen(n: Int, r: Random): Puzzle {
        val m = r.nextInt(1, n + 1)
        val tr = n + m; val dt = n * m
        repeat(300) {
            val a = r.nextInt(-2, tr + 3)
            val d = tr - a
            val p = a * d - dt
            if (p == 0) return@repeat
            val divs = (1..9).filter { p % it == 0 && abs(p / it) <= 9 }
            if (divs.isEmpty()) return@repeat
            val b = divs[r.nextInt(divs.size)]; val c = p / b
            return Puzzle(listOf(t("λmáx: ", scale = 0.7f), Node.M(listOf(listOf(lam(a), b.m()), listOf(c.m(), lam(d))), Br.BAR), t(" = 0")), n)
        }
        return Puzzle(listOf(t("λmáx: ", scale = 0.7f), Node.M(listOf(listOf(lam(n), "0"), listOf("0", lam(m))), Br.BAR), t(" = 0")), n)
    }

    private fun rank(n: Int, r: Random): Puzzle {
        val rows = List(3) { i -> List(3) { j -> if (i >= n || j < i) 0 else r.nextInt(1, 10) } }
        return Puzzle(listOf(t("Rank", scale = 0.7f), paren(mat(rows))), n)
    }

    private fun nullity(n: Int, r: Random): Puzzle {
        val rows: List<List<Int>> = if (n == 2) {
            listOf(listOf(1, 2, 3), listOf(2, 4, 6), listOf(0, 0, 0))
        } else {
            listOf(listOf(1, 0, 0), listOf(0, 1, 0), listOf(0, 0, 0))
        }
        return Puzzle(listOf(t("Nullity", scale = 0.7f), paren(mat(rows))), n)
    }

    private fun delta(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("δ", italic = true), sub("${r.nextInt(1,5)}${r.nextInt(1,5)}")), n)

    private fun triple(n: Int, r: Random): Puzzle {
        val a = pick(divisors(n), r); val rest = n / a
        val b = pick(divisors(rest), r); val c = rest / b
        return Puzzle(listOf(t(co(a)), t("i", bold = true), t(" · ("), t(co(b)), t("j", bold = true), t(" × "), t(co(c)), t("k", bold = true), t(")")), n)
    }

    // BASIC
    private fun bArith(n: Int, r: Random): Puzzle {
        val a = r.nextInt(1, n + 8); val b = a - n
        return if (b >= 0) Puzzle(listOf(t("$a − $b")), n) else Puzzle(listOf(t("$a + ${-b}")), n)
    }
    private fun bDiv(n: Int, r: Random): Puzzle {
        val k = r.nextInt(2, 7)
        return Puzzle(listOf(t("${n * k} ÷ $k")), n)
    }
    private fun bParen(n: Int, r: Random): Puzzle {
        val a = r.nextInt(1, 6); val b = r.nextInt(1, 6)
        val c = n - (a + b)
        return Puzzle(listOf(t("($a + $b) + $c")), n)
    }
    private fun bPower(n: Int, r: Random): Puzzle {
        if (n in listOf(1, 4, 8, 9)) {
            val base = when (n) { 1 -> 1; 4 -> 2; 8 -> 2; else -> 3 }
            val exp = when (n) { 1 -> 5; 4 -> 2; 8 -> 3; else -> 2 }
            return Puzzle(listOf(t("$base"), sup("$exp")), n)
        }
        return bArith(n, r)
    }
    private fun bRoot(n: Int, r: Random): Puzzle {
        if (n in listOf(1, 2, 3)) return Puzzle(listOf(Node.R(listOf(t("${n * n}")))), n)
        return bArith(n, r)
    }
    private fun bFrac(n: Int, r: Random): Puzzle {
        val d = r.nextInt(2, 6)
        return Puzzle(listOf(frac("${n * d}", "$d")), n)
    }
    private fun bPercent(n: Int, r: Random): Puzzle {
        val p = pick(listOf(10, 20, 25, 50), r)
        val whole = n * 100 / p
        return Puzzle(listOf(t("$p% de $whole")), n)
    }

    // ALGEBRA
    private fun linear(n: Int, r: Random): Puzzle {
        val a = r.nextInt(1, 5); val b = n * a
        return Puzzle(listOf(t("${a}x = $b  →  x")), n)
    }
    private fun aQuadratic(n: Int, r: Random): Puzzle {
        val a = r.nextInt(1, 4); val b = -2 * a * n; val c = a * n * n
        return Puzzle(listOf(t("${co(a)}x² ${sgn(b)}${abs(b)}x ${sgn(c)}${abs(c)} = 0  →  x+")), n)
    }
    private fun aSystem(n: Int, r: Random): Puzzle {
        val y = r.nextInt(1, 5)
        return Puzzle(listOf(t("x+y=${n + y}, x−y=${n - y}  →  x")), n)
    }
    private fun aLog(n: Int, r: Random): Puzzle {
        if (n in listOf(1, 2, 3)) return Puzzle(listOf(t("log", sub("${if (n==1) 10 else 2}"), t("${if (n==1) 10 else if (n==2) 4 else 8}"))), n)
        return linear(n, r)
    }
    private fun aAbs(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("|${-n}|")), n)

    // CALCULUS
    private fun derivative(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("d/dx [ ${n}x ]")), n)
    private fun integral(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("∫ ${n} dx  (C=0, x=1)")), n)
    private fun limInf(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("lim", scale = 0.8f), sub("x→∞"), t(" $n")), n)
    private fun limA(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("lim", scale = 0.8f), sub("x→0"), t(" ${n}x/x")), n)
    private fun lnExp(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("ln(e"), sup("$n"), t(")")), n)
    private fun sumConst(n: Int, r: Random): Puzzle {
        val k = r.nextInt(2, 5)
        return Puzzle(listOf(t("∑", scale = 1.4f), Node.L("$k", "i=1"), t(" ${n / k + if (n % k == 0) 0 else 0}")) , n)
    }
    private fun sumTri(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("∑", scale = 1.6f), Node.L("${TRI.getValue(n)}", "i=1"), t(" i")), n)
    private fun sumOdd(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t("∑", scale = 1.6f), Node.L("${ODD.getValue(n)}", "i=1"), t(" (2i − 1)")), n)

    // PHYSICS
    private fun pRatio(n: Int, r: Random): Puzzle {
        val tpl = pick(listOf(Triple("m", "s", "m/s"), Triple("km", "h", "km/h"), Triple("J", "s", "W")), r)
        val d = r.nextInt(2, 7)
        return Puzzle(listOf(frac("${n * d} ${tpl.first}", "$d ${tpl.second}"), t("  [${tpl.third}]", scale = 0.7f)), n)
    }
    private fun pProduct(n: Int, r: Random): Puzzle {
        val tpl = pick(listOf(Triple("kg", "m/s²", "N"), Triple("A", "Ω", "V"), Triple("N", "m", "J")), r)
        val p = pick(divisors(n), r); val q = n / p
        return Puzzle(listOf(t("$p ${tpl.first} · $q ${tpl.second}"), t("  [${tpl.third}]", scale = 0.7f)), n)
    }
    private fun pKinetic(n: Int, r: Random): Puzzle {
        val opts = mutableListOf(1 to n)
        if (n % 4 == 0) opts.add(2 to n / 4)
        if (n % 9 == 0) opts.add(3 to n / 9)
        val (v, q) = pick(opts, r)
        return Puzzle(listOf(frac("1", "2"), t(" · ${2 * q} kg · ($v m/s)²"), t("  [J]", scale = 0.7f)), n)
    }
    private fun pOhm(n: Int, r: Random): Puzzle {
        val R = r.nextInt(2, 8)
        return Puzzle(listOf(frac("${n * R} V", "$R Ω"), t("  [A]", scale = 0.7f)), n)
    }
    private fun pDensity(n: Int, r: Random): Puzzle {
        val V = r.nextInt(2, 6)
        return Puzzle(listOf(frac("${n * V} g", "$V cm³"), t("  [g/cm³]", scale = 0.7f)), n)
    }

    // TRIG
    private fun tIdentity(n: Int, r: Random): Puzzle =
        Puzzle(listOf(t(co(n) + "(sin"), sup("2"), t("x + cos"), sup("2"), t("x)")), n)
    private fun tValue(n: Int, r: Random): Puzzle {
        val s = when (r.nextInt(5)) {
            0 -> "${2 * n} cos 60°"; 1 -> "${2 * n} sin 30°"; 2 -> "${co(n)} tan 45°"
            3 -> "${co(n)} sin 90°"; else -> "${co(n)} cos 0°"
        }
        return Puzzle(listOf(t(s.trim())), n)
    }
    private fun tHyp(n: Int, r: Random): Puzzle {
        val (a, b) = HYP.getValue(n)
        return Puzzle(listOf(Node.R(listOf(t("$a² + $b²")))), n)
    }
    private fun tLeg(n: Int, r: Random): Puzzle {
        val (c, a) = LEG.getValue(n)
        return Puzzle(listOf(Node.R(listOf(t("$c² − $a²")))), n)
    }
    private fun tArea(n: Int, r: Random): Puzzle {
        val b = pick(divisors(2 * n), r); val h = 2 * n / b
        return Puzzle(listOf(frac("1", "2"), t(" · $b · $h")), n)
    }
    private fun tPerimeter(n: Int, r: Random): Puzzle {
        val half = n / 2; val a = r.nextInt(1, half)
        return Puzzle(listOf(t("2($a + ${half - a})")), n)
    }
    private fun tAngle(n: Int, r: Random): Puzzle {
        val a = r.nextInt(30, 100); val b = 180 - n - a
        return Puzzle(listOf(t("180° − $a° − $b°")), n)
    }

    // COMBI
    private fun binom(top: Int, bottom: Int, n: Int) =
        Puzzle(listOf(Node.M(listOf(listOf("$top"), listOf("$bottom")), Br.PAREN)), n)
    private fun cBinom(n: Int, r: Random): Puzzle {
        val opts = mutableListOf<Pair<Int, Int>>()
        if (n == 1) { val m = r.nextInt(3, 10); opts.add(m to 0); opts.add(m to m) }
        else { opts.add(n to 1); opts.add(n to n - 1) }
        if (n == 6) opts.add(4 to 2)
        if (n == 10) { opts.add(5 to 2); opts.add(5 to 3) }
        val (top, bottom) = pick(opts, r)
        return binom(top, bottom, n)
    }
    private fun cFactorial(n: Int, r: Random): Puzzle {
        val fact = mapOf(3 to 6, 4 to 24, 5 to 120)
        val ks = fact.filter { it.value % n == 0 }.keys.toList()
        if (ks.isEmpty()) return cMod(n, r)
        val k = pick(ks, r); val den = fact.getValue(k) / n
        return Puzzle(listOf(if (den == 1) t("$k!") else frac("$k!", "$den")), n)
    }
    private fun cMod(n: Int, r: Random): Puzzle {
        val m = r.nextInt(n + 1, n + 9); val q = r.nextInt(1, 10)
        return Puzzle(listOf(t("${m * q + n} mod $m")), n)
    }
    private fun cGcd(n: Int, r: Random): Puzzle {
        val (p, q) = pick(listOf(2 to 3, 3 to 2, 3 to 4, 4 to 3, 2 to 5, 5 to 2), r)
        return Puzzle(listOf(t("mcd(${n * p}, ${n * q})")), n)
    }
    private fun cMean(n: Int, r: Random): Puzzle {
        val a = r.nextInt(1, 3 * n - 1); val rem = 3 * n - a
        val b = r.nextInt(1, rem); val c = rem - b
        return Puzzle(listOf(t("media($a, $b, $c)")), n)
    }
}
