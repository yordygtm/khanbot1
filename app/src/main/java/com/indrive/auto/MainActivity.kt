package com.indrive.auto

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {

    private lateinit var prefs: Prefs

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = Prefs(this)
        val sc = ScrollView(this)
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 60)
        }
        sc.addView(ll)

        ll.addView(TextView(this).apply {
            text = "inDrive Auto v2"; textSize = 20f; setPadding(0, 0, 0, 40)
        })
        ll.addView(Button(this).apply {
            text = "Abrir ajustes de accesibilidad"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })

        ll.addView(sw("Acciones automaticas", "autoAceptar"))
        ll.addView(sw("Omitir automatico", "autoOmitir"))
        ll.addView(sw("Contraoferta automatica", "autoContra"))

        ll.addView(num("Precio minimo", "minPrecio", 0, false))
        ll.addView(num("Ganancia neta minima", "minNeto", 0, false))
        ll.addView(num("Costo por km", "costoKm", 0.0, true))
        ll.addView(num("Comision %", "comisionPct", 0.0, true))
        ll.addView(num("Recogida maxima x10 (25 = 2,5 km)", "maxKmA10", 25, false))
        ll.addView(num("Ratio minimo precio/recogida", "minRatio", 0.0, true))
        ll.addView(num("Valor por km para sugerir", "valorKm", 750.0, true))
        ll.addView(num("Sugerido minimo", "minSugerido", 2700, false))
        ll.addView(num("Tolerancia para aceptar", "tolerancia", 500, false))
        ll.addView(num("Perdida maxima para contraofertar", "perdidaMax", 800, false))

        ll.addView(Button(this).apply {
            text = "Ver ultima lectura"
            setOnClickListener {
                val f = File(getExternalFilesDir(null) ?: filesDir, "ultimo.txt")
                alerta(if (f.exists()) f.readText() else "Sin lecturas todavia")
            }
        })

        setContentView(sc)
    }

    private fun sw(label: String, key: String) = CheckBox(this).apply {
        text = label
        isChecked = prefs.b(key, false)
        setOnCheckedChangeListener { _, v -> prefs.putB(key, v) }
    }

    private fun num(label: String, key: String, def: Any, flotante: Boolean): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 16, 0, 16)
        }
        row.addView(TextView(this).apply {
            text = label; textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(EditText(this).apply {
            inputType = if (flotante)
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            else InputType.TYPE_CLASS_NUMBER
            val actual = if (flotante) prefs.d(key, (def as Number).toDouble())
                         else prefs.i(key, def as Int)
            setText(actual.toString())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.6f)
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable) {
                    if (flotante) s.toString().toDoubleOrNull()?.let { prefs.putD(key, it) }
                    else s.toString().toIntOrNull()?.let { prefs.putI(key, it) }
                }
                override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
            })
        })
        return row
    }

    private fun alerta(t: String) =
        AlertDialog.Builder(this).setMessage(t).setPositiveButton("OK", null).show()
}
