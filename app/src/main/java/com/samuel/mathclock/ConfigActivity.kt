package com.samuel.mathclock

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * Pantalla de configuración del widget (se abre al añadirlo y al mantener pulsado -> Reconfigurar).
 * Si se abre desde el icono de la app, funciona como vista previa y guarda el estilo por defecto.
 */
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
            text = "Reloj de Álgebra Lineal"
            textSize = 22f
        })

        preview = ImageView(this).apply {
            setBackgroundColor(0xFF6B7280.toInt())
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(300)).apply { topMargin = dp(12) }
        }
        root.addView(preview)

        // Opacidad creada primero: el selector de tema la modifica.
        opacity = seek(0, 100, st.faceOpacity) { st = st.copy(faceOpacity = it); refresh() }

        root.addView(label("Estilo / Tema"))
        val themes = ClockTheme.values()
        root.addView(Spinner(this).apply {
            adapter = ArrayAdapter(this@ConfigActivity, android.R.layout.simple_spinner_dropdown_item, themes.map { it.label })
            setSelection(themes.indexOf(st.theme))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: android.view.View?, pos: Int, id: Long) {
                    st = st.copy(theme = themes[pos], faceOpacity = themes[pos].defaultOpacity)
                    opacity.progress = st.faceOpacity
                    refresh()
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        })

        root.addView(label("Forma del reloj"))
        val shapes = ClockShape.values()
        root.addView(Spinner(this).apply {
            adapter = ArrayAdapter(this@ConfigActivity, android.R.layout.simple_spinner_dropdown_item, shapes.map { it.label })
            setSelection(shapes.indexOf(st.shape))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: android.view.View?, pos: Int, id: Long) {
                    st = st.copy(shape = shapes[pos]); refresh()
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        })

        root.addView(label("Opacidad del fondo (0 = transparente)"))
        root.addView(opacity)

        root.addView(label("Tamaño del texto (%)"))
        root.addView(seek(70, 140, st.textScale) { st = st.copy(textScale = it); refresh() })

        root.addView(switch("Mostrar números en vez de expresiones", st.numbersMode) { st = st.copy(numbersMode = it); refresh() })
        root.addView(switch("Marcas de hora", st.ticks) { st = st.copy(ticks = it); refresh() })
        root.addView(switch("Hora digital en el centro", st.digital) { st = st.copy(digital = it); refresh() })
        root.addView(switch("Fecha en el centro", st.date) { st = st.copy(date = it); refresh() })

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

    // ---------- helpers de UI ----------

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
