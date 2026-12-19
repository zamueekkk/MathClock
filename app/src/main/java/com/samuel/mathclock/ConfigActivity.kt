package com.samuel.mathclock

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class ConfigActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var st: ClockStyle
    private lateinit var preview: ImageView
    private lateinit var opacity: SeekBar

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        st = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && Prefs.has(this, widgetId))
            Prefs.load(this, widgetId) else Prefs.load(this, 0)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        setContentView(ScrollView(this).apply { addView(root) })

        root.addView(TextView(this).apply {
            text = "Reloj Matemático"
            textSize = 22f
        })

        preview = ImageView(this).apply {
            setBackgroundColor(0xFF6B7280.toInt())
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(300)).apply { topMargin = dp(12) }
        }
        root.addView(preview)

        opacity = seek(0, 100, st.faceOpacity) { st = st.copy(faceOpacity = it); refresh() }

        root.addView(label("Estilo"))
        root.addView(Spinner(this).apply {
            adapter = ArrayAdapter(this@ConfigActivity, android.R.layout.simple_spinner_dropdown_item,
                ClockTheme.values().map { it.label })
            setSelection(st.theme.ordinal)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    val th = ClockTheme.values()[pos]
                    if (th != st.theme) {
                        st = st.copy(theme = th, faceOpacity = th.defaultOpacity)
                        opacity.progress = st.faceOpacity
                        refresh()
                    }
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        })

        root.addView(label("Forma"))
        root.addView(Spinner(this).apply {
            adapter = ArrayAdapter(this@ConfigActivity, android.R.layout.simple_spinner_dropdown_item,
                ClockShape.values().map { it.label })
            setSelection(st.shape.ordinal)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    val sh = ClockShape.values()[pos]
                    if (sh != st.shape) { st = st.copy(shape = sh); refresh() }
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        })

        root.addView(label("Tipos de matemáticas (puedes mezclar)"))
        MathTopic.values().forEach { tp ->
            root.addView(CheckBox(this).apply {
                text = tp.label
                isChecked = st.topics and (1 shl tp.ordinal) != 0
                setOnCheckedChangeListener { btn, checked ->
                    val bit = 1 shl tp.ordinal
                    val nt = if (checked) st.topics or bit else st.topics and bit.inv()
                    if (nt == 0) {
                        Toast.makeText(this@ConfigActivity, "Deja al menos un tipo activo", Toast.LENGTH_SHORT).show()
                        btn.isChecked = true
                    } else {
                        st = st.copy(topics = nt)
                        refresh()
                    }
                }
            })
        }

        root.addView(label("Opacidad del fondo (0 = transparente)"))
        root.addView(opacity)

        root.addView(label("Tamaño del texto"))
        root.addView(seek(70, 140, st.textScale) { st = st.copy(textScale = it); refresh() })

        root.addView(switch("Mostrar números (1–12) en vez de expresiones", st.numbersMode) {
            st = st.copy(numbersMode = it); refresh()
        })
        root.addView(switch("Marcas de hora", st.ticks) { st = st.copy(ticks = it); refresh() })
        root.addView(switch("Hora digital en el centro", st.digital) { st = st.copy(digital = it); refresh() })
        root.addView(switch("Fecha en el centro", st.date) { st = st.copy(date = it); refresh() })
        root.addView(switch("Agujas largas", st.longHands) { st = st.copy(longHands = it); refresh() })

        root.addView(TextView(this).apply {
            text = "Consejo: toca el widget para ver las respuestas durante 8 segundos."
            setPadding(0, dp(12), 0, dp(4))
        })

        val hasWidget = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        root.addView(Button(this).apply {
            text = if (hasWidget) "Guardar y aplicar" else "Guardar como estilo por defecto"
            setOnClickListener { save() }
        })

        refresh()
    }

    private fun refresh() {
        preview.setImageBitmap(ClockRenderer.render(this, st, 600))
    }

    private fun save() {
        Prefs.save(this, 0, st)
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            Prefs.save(this, widgetId, st)
            ClockWidgetProvider.refreshWidget(this, widgetId)
            ClockWidgetProvider.scheduleNext(this)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        } else {
            Toast.makeText(this, "Guardado. Añade el widget desde la pantalla de inicio.", Toast.LENGTH_LONG).show()
        }
        finish()
    }

    private fun label(s: String) = TextView(this).apply {
        text = s
        setTextColor(Color.DKGRAY)
        setPadding(0, dp(14), 0, dp(2))
    }

    private fun seek(min: Int, max: Int, value: Int, onChange: (Int) -> Unit) = SeekBar(this).apply {
        this.max = max - min
        progress = value - min
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser) onChange(p + min)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }

    private fun switch(text: String, checked: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
        this.text = text
        isChecked = checked
        setPadding(0, dp(10), 0, dp(10))
        setOnCheckedChangeListener { _, b -> onChange(b) }
    }
}
