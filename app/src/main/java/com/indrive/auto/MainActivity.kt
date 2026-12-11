package com.indrive.auto

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class MainActivity : AppCompatActivity() {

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

        ll.addView(titulo("inDrive Auto v2"))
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
        ll.addView(num("Recogida maxima (km)", "maxKmA10", 25, false))
        ll.addView(num("Ratio minimo precio/recogida", "minRatio", 0.0, true))
        ll.addView(num("Valor por km para sugerir", "valorKm", 750.0, true))
        ll.addView(num("Sugerido minimo", "minSugerido", 2700, false))
        ll.addView(num("Tolerancia para aceptar", "tolerancia", 500, false))
        ll.addView(num("Perdida maxima para contraofertar", "perdidaMax", 800, false))

        ll.addView(Button(this).apply {
            text = "Ver ultima lectura"
            setOnClickListener {
                val f = File(getExternalFilesDir(null), "ultimo.txt")
                if (f.exists()) alerta(f.readText()) else alerta("Sin lecturas todavia")
            }
        })

        ll.addView(TextView(this).apply {
            text = "La recogida maxima se guarda en decimas: 25 = 2,5 km"
            textSize = 12f
        })

        setContentView(sc)
    }

    private fun titulo(t: String) = TextView(this).apply {
        text = t; textSize = 20f; setPadding(0, 0, 0, 40)
    }

    private fun sw(label: String, key: String) = CheckBox(this).apply {
        text = label
        isChecked = prefs.b(key, false)
        setOnCheckedChangeListener { _, v -> prefs.putB(key, v) }
    }

    private fun num(label: String, key: String, def: Any, flotante: Boolean): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 14, 0, 14)
        }
        row.addView(TextView(this).apply {
            text = label; textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(EditText(this).apply {
            inputType = if (flotante)
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            else InputType.TYPE_CLASS_NUMBER
            val actual = if (flotante) prefs.d(key, (def as Number).toDouble())
                         else prefs.i(key, def as Int)
            setText(if (flotante) actual.toString() else actual.toString())
            layoutParams = LinearLayout.LayoutParams(260, LinearLayout.LayoutParams.WRAP_CONTENT)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable) {
                    if (flotante) s.toString().toDoubleOrNull()?.let { prefs.putD(key, it) }
                    else s.toString().toIntOrNull()?.let { prefs.putI(key, it) }
                }
                override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
            })
        })
        return row
    }

    private fun alerta(t: String) = androidx.appcompat.app.AlertDialog.Builder(this)
        .setMessage(t).setPositiveButton("OK", null).show()
}
