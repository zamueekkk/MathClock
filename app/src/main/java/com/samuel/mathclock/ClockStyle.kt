package com.samuel.mathclock

import android.content.Context
import android.graphics.Typeface

enum class ClockTheme(val label: String, val defaultOpacity: Int) {
    PAPER("Papel (clásico)", 100),
    CHALK("Pizarra", 100),
    NEON("Neón", 100),
    VICTORIAN("Victoriano (sangre y negro)", 100),
    GHOST("Fantasma (transparente)", 0)
}

enum class MathTopic(val label: String) {
    BASIC("Básicas (aritmética)"),
    ALGEBRA("Álgebra"),
    LINEAR("Álgebra lineal"),
    CALCULUS("Cálculo"),
    TRIG("Trigonometría y geometría"),
    PHYSICS("Física"),
    COMBI("Combinatoria y números");

    companion object {
        val ALL: Int = (1 shl values().size) - 1
    }
}

enum class ClockShape(val label: String) {
    CIRCLE("Círculo"),
    ROUNDED_SQUARE("Cuadrado redondeado"),
    HEXAGON("Hexágono"),
    NONE("Sin marco")
}

data class ClockStyle(
    val theme: ClockTheme = ClockTheme.PAPER,
    val shape: ClockShape = ClockShape.CIRCLE,
    val faceOpacity: Int = 100,      // 0..100  (0 = fondo totalmente transparente)
    val textScale: Int = 100,        // 70..140 %
    val numbersMode: Boolean = false, // true = muestra 1..12 en vez de las expresiones
    val ticks: Boolean = true,
    val digital: Boolean = false,
    val date: Boolean = false,
    val longHands: Boolean = false,  // false = agujas cortas en el centro (no tapan fórmulas)
    val topics: Int = MathTopic.ALL  // máscara de bits de MathTopic activos
)

class Palette(
    val face: Int,
    val ring: Int,
    val text: Int,
    val accent: Int,
    val hand: Int,
    val minute: Int,
    val pill: Int,
    val typeface: Typeface,
    val shadow: Int = 0,
    val shadowR: Float = 0f
)

fun ClockTheme.palette(): Palette = when (this) {
    ClockTheme.PAPER -> Palette(
        face = 0xFFFFFFFF.toInt(), ring = 0xFF111111.toInt(), text = 0xFF111111.toInt(),
        accent = 0xFFC62828.toInt(), hand = 0xFF111111.toInt(), minute = 0xFF111111.toInt(),
        pill = 0xDDFFFFFF.toInt(), typeface = Typeface.SERIF
    )
    ClockTheme.CHALK -> Palette(
        face = 0xFF1E3B2F.toInt(), ring = 0xFF8D6E4A.toInt(), text = 0xFFF1EEDC.toInt(),
        accent = 0xFFF2C14E.toInt(), hand = 0xFFF1EEDC.toInt(), minute = 0xFFF1EEDC.toInt(),
        pill = 0xAA1E3B2F.toInt(), typeface = Typeface.create("casual", Typeface.NORMAL)
    )
    ClockTheme.NEON -> Palette(
        face = 0xFF0B0F1A.toInt(), ring = 0xFF00E5FF.toInt(), text = 0xFFE0F7FF.toInt(),
        accent = 0xFFFF2BD6.toInt(), hand = 0xFF00E5FF.toInt(), minute = 0xFFFF2BD6.toInt(),
        pill = 0xAA0B0F1A.toInt(), typeface = Typeface.MONOSPACE,
        shadow = 0x9900E5FF.toInt(), shadowR = 7f
    )
    ClockTheme.VICTORIAN -> Palette(
        face = 0xFF0A0708.toInt(), ring = 0xFF8B0000.toInt(), text = 0xFFE8DCC8.toInt(),
        accent = 0xFFE53935.toInt(), hand = 0xFFB71C1C.toInt(), minute = 0xFFE8DCC8.toInt(),
        pill = 0xCC0A0708.toInt(), typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    )
    ClockTheme.GHOST -> Palette(
        face = 0xFF000000.toInt(), ring = 0x66FFFFFF.toInt(), text = 0xFFFFFFFF.toInt(),
        accent = 0xFFFFD54F.toInt(), hand = 0xFFFFFFFF.toInt(), minute = 0xFFFFFFFF.toInt(),
        pill = 0x66000000.toInt(), typeface = Typeface.SERIF,
        shadow = 0xCC000000.toInt(), shadowR = 4f
    )
}

/** Estilo por widget (id) en SharedPreferences. El id 0 guarda el "último estilo usado". */
object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("mathclock", Context.MODE_PRIVATE)

    fun has(c: Context, id: Int) = sp(c).contains("w$id.theme")

    fun load(c: Context, id: Int): ClockStyle {
        val s = sp(c)
        val k = "w$id."
        val d = ClockStyle()
        return ClockStyle(
            theme = runCatching { ClockTheme.valueOf(s.getString(k + "theme", "")!!) }.getOrDefault(d.theme),
            shape = runCatching { ClockShape.valueOf(s.getString(k + "shape", "")!!) }.getOrDefault(d.shape),
            faceOpacity = s.getInt(k + "opacity", d.faceOpacity),
            textScale = s.getInt(k + "text", d.textScale),
            numbersMode = s.getBoolean(k + "numbers", d.numbersMode),
            ticks = s.getBoolean(k + "ticks", d.ticks),
            digital = s.getBoolean(k + "digital", d.digital),
            date = s.getBoolean(k + "date", d.date),
            longHands = s.getBoolean(k + "long", d.longHands),
            topics = s.getInt(k + "topics", d.topics)
        )
    }

    fun save(c: Context, id: Int, st: ClockStyle) {
        val k = "w$id."
        sp(c).edit()
            .putString(k + "theme", st.theme.name)
            .putString(k + "shape", st.shape.name)
            .putInt(k + "opacity", st.faceOpacity)
            .putInt(k + "text", st.textScale)
            .putBoolean(k + "numbers", st.numbersMode)
            .putBoolean(k + "ticks", st.ticks)
            .putBoolean(k + "digital", st.digital)
            .putBoolean(k + "date", st.date)
            .putBoolean(k + "long", st.longHands)
            .putInt(k + "topics", st.topics)
            .apply()
        // También guardar como estilo por defecto (id 0) para la próxima instalación
        if (id != 0) {
            sp(c).edit()
                .putString("w0.theme", st.theme.name)
                .putString("w0.shape", st.shape.name)
                .putInt("w0.opacity", st.faceOpacity)
                .putInt("w0.text", st.textScale)
                .putBoolean("w0.numbers", st.numbersMode)
                .putBoolean("w0.ticks", st.ticks)
                .putBoolean("w0.digital", st.digital)
                .putBoolean("w0.date", st.date)
                .putBoolean("w0.long", st.longHands)
                .putInt("w0.topics", st.topics)
                .apply()
        }
    }

    fun delete(c: Context, id: Int) {
        val k = "w$id."
        sp(c).edit()
            .remove(k + "theme").remove(k + "shape").remove(k + "opacity")
            .remove(k + "text").remove(k + "numbers").remove(k + "ticks")
            .remove(k + "digital").remove(k + "date").remove(k + "long")
            .remove(k + "topics").remove(k + "invertUntil")
            .apply()
    }

    fun invertUntil(c: Context, id: Int): Long = sp(c).getLong("w$id.invertUntil", 0L)
    fun setInvertUntil(c: Context, id: Int, until: Long) =
        sp(c).edit().putLong("w$id.invertUntil", until).apply()
}
