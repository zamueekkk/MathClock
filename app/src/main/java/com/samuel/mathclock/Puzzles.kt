package com.samuel.mathclock

import kotlin.math.abs
import kotlin.random.Random

/** Una expresión cuyo valor es el número de la hora (1..12). */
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

    /**
     * Misma hora + mismo día => misma expresión (estable todo el día).
     * Cambia de día => expresión distinta. `salt` permite "barajar" otra vez.
     */
    fun forHour(hour: Int, epochDay: Long, salt: Int = 0): Puzzle {
        val r = Random(epochDay * 1009L + hour * 31L + salt)
        val kinds = mutableListOf<(Int, Random) -> Puzzle>(
            this::det2, this::dot3, this::linear, this::trace,
            this::distance, this::eigen, this::triple
        )
        if (hour % 2 == 0 && hour / 2 in 1..6) kinds += this::dim
        if (hour in NORMS) kinds += this::norm
        if (hour in 1..3) kinds += this::rank
        if (hour in 1..2) kinds += this::nullity
        if (hour == 1) kinds += this::delta
        return kinds[r.nextInt(kinds.size)](hour, r)
    }

    // ---------- helpers ----------

    private fun Int.m(): String = if (this < 0) "−${-this}" else "$this"
    private fun col(vararg v: Int) = Node.M(v.map { listOf(it.m()) }, Br.SQUARE)
    private fun mat(rows: List<List<Int>>, br: Br = Br.SQUARE) =
        Node.M(rows.map { r -> r.map { it.m() } }, br)

    private fun t(s: String, bold: Boolean = false, scale: Float = 1f, dy: Float = 0f, italic: Boolean = false) =
        Node.T(s, bold, italic, scale, dy)

    private fun sub(s: String) = t(s, scale = 0.62f, dy = 0.22f)
    private fun sup(s: String) = t(s, scale = 0.62f, dy = -0.38f)
    private fun paren(vararg n: Node) = Node.G(n.toList(), Br.PAREN)

    // ---------- generadores ----------

    /** det [[a b][c d]] = n */
    private fun det2(n: Int, r: Random): Puzzle {
        repeat(80) {
            val a = r.nextInt(1, 7)
            val d = r.nextInt(1, 7)
            val p = a * d - n                       // = b*c
            if (p == 0) {
                val b = r.nextInt(1, 6)
                return Puzzle(listOf(t("det", scale = 0.75f), mat(listOf(listOf(a, b), listOf(0, d)))), n)
            }
            val divs = (1..9).filter { p % it == 0 && abs(p / it) <= 9 }
            if (divs.isEmpty()) return@repeat
            val b = divs[r.nextInt(divs.size)]
            val c = p / b
            return Puzzle(listOf(t("det", scale = 0.75f), mat(listOf(listOf(a, b), listOf(c, d)))), n)
        }
        return Puzzle(listOf(t("det", scale = 0.75f), mat(listOf(listOf(n, 0), listOf(0, 1)))), n)
    }

    /** (a,b,c) · (d,e,f) = n */
    private fun dot3(n: Int, r: Random): Puzzle {
        val a = r.nextInt(1, 5)
        val b = r.nextInt(1, 5)
        val c = r.nextInt(0, 4)
        val d = r.nextInt(1, 5)
        val e = r.nextInt(1, 5)
        val f = if (c == 0) 0 else (n - a * d - b * e) / c
        if (c != 0 && a * d + b * e + c * f != n) {
            return Puzzle(listOf(col(a, b, 0), t(" · "), col(d, e, 0)), n)
        }
        return Puzzle(listOf(col(a, b, c), t(" · "), col(d, e, f)), n)
    }

    /** tr(diag) or simple linear */
    private fun linear(n: Int, r: Random): Puzzle {
        val a = r.nextInt(1, n + 1)
        val b = n - a
        return Puzzle(listOf(t("${a}x + ${b}", scale = 0.9f), t("  (x=1)", scale = 0.65f)), n)
    }

    private fun trace(n: Int, r: Random): Puzzle {
        val a = r.nextInt(0, n + 1)
        val b = n - a
        return Puzzle(listOf(t("tr", scale = 0.75f), mat(listOf(listOf(a, r.nextInt(0, 5)), listOf(r.nextInt(0, 5), b)))), n)
    }

    private fun distance(n: Int, r: Random): Puzzle {
        val pts = NORMS[n] ?: listOf(intArrayOf(n))
        val p = pts[r.nextInt(pts.size)]
        return Puzzle(listOf(t("‖", scale = 0.9f), col(*p.toList().toIntArray()), t("‖", scale = 0.9f)), n)
    }

    private fun norm(n: Int, r: Random): Puzzle = distance(n, r)

    private fun dim(n: Int, r: Random): Puzzle {
        val k = n / 2
        return Puzzle(listOf(t("dim", scale = 0.7f), sub("R"), t("(ℂ", scale = 0.9f), sup("$k"), t(")", scale = 0.9f)), n)
    }

    private fun eigen(n: Int, r: Random): Puzzle {
        fun lam(x: Int) = "λ−${x}"
        val m = r.nextInt(1, 5)
        repeat(40) {
            val a = r.nextInt(1, 8)
            val d = r.nextInt(1, 8)
            val dt = a * d - n
            val p = a * d - dt
            if (p == 0) return@repeat
            val divs = (1..9).filter { p % it == 0 && abs(p / it) <= 9 }
            if (divs.isEmpty()) return@repeat
            val b = divs[r.nextInt(divs.size)]
            val c = p / b
            return Puzzle(
                listOf(
                    t("λmáx: ", scale = 0.7f),
                    Node.M(listOf(listOf(lam(a), b.m()), listOf(c.m(), lam(d))), Br.BAR),
                    t(" = 0")
                ), n
            )
        }
        return Puzzle(
            listOf(
                t("λmáx: ", scale = 0.7f),
                Node.M(listOf(listOf(lam(n), "0"), listOf("0", lam(m))), Br.BAR),
                t(" = 0")
            ), n
        )
    }

    private fun rank(n: Int, r: Random): Puzzle {
        val rows = List(3) { i -> List(3) { j -> if (i >= n || j < i) 0 else r.nextInt(1, 10) } }
        return Puzzle(listOf(t("Rank", scale = 0.7f), paren(mat(rows))), n)
    }

    private fun nullity(n: Int, r: Random): Puzzle {
        val rows: List<List<Int>> = if (n == 2) {
            val u = IntArray(3) { r.nextInt(1, 5) }
            val v = IntArray(3) { r.nextInt(1, 5) }
            u.map { ui -> v.map { vj -> ui * vj } }
        } else {
            val r1 = listOf(1, r.nextInt(0, 5), r.nextInt(0, 5))
            val r2 = listOf(0, 1, r.nextInt(0, 5))
            val r3 = r1.zip(r2) { a, b -> a + b }
            listOf(r1, r2, r3).shuffled(r)
        }
        return Puzzle(listOf(t("Nullity", scale = 0.7f), paren(mat(rows))), n)
    }

    private fun delta(n: Int, r: Random): Puzzle {
        val k = r.nextInt(1, 6)
        return Puzzle(listOf(t("δ", italic = true), sub("$k$k")), n)
    }

    private fun triple(n: Int, r: Random): Puzzle {
        val da = (1..n).filter { n % it == 0 }
        val a = da[r.nextInt(da.size)]
        val rest = n / a
        val db = (1..rest).filter { rest % it == 0 }
        val b = db[r.nextInt(db.size)]
        val c = rest / b
        fun co(x: Int) = if (x == 1) "" else "$x"
        return Puzzle(
            listOf(
                t(co(a)), t("i", bold = true), t(" · ("),
                t(co(b)), t("j", bold = true), t(" × "),
                t(co(c)), t("k", bold = true), t(")")
            ), n
        )
    }
}
