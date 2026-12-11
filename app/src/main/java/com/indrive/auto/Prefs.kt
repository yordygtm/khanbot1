package com.indrive.auto

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun i(k: String, d: Int) = sp.getInt(k, d)
    fun d(k: String, d: Double) = sp.getFloat(k, d.toFloat()).toDouble()
    fun b(k: String, d: Boolean) = sp.getBoolean(k, d)
    fun putI(k: String, v: Int) = sp.edit().putInt(k, v).apply()
    fun putD(k: String, v: Double) = sp.edit().putFloat(k, v.toFloat()).apply()
    fun putB(k: String, v: Boolean) = sp.edit().putBoolean(k, v).apply()

    fun config() = Config(
        minPrecio   = i("minPrecio", 0),
        costoKm     = d("costoKm", 0.0),
        comisionPct = d("comisionPct", 0.0),
        minNeto     = i("minNeto", 0),
        maxKmA      = i("maxKmA10", 25) / 10.0,
        minRatio    = d("minRatio", 0.0),
        valorKm     = d("valorKm", 750.0),
        minSugerido = i("minSugerido", 2700),
        tolerancia  = i("tolerancia", 500),
        perdidaMax  = i("perdidaMax", 800),
        autoAceptar = b("autoAceptar", false),
        autoContra  = b("autoContra", false),
        autoOmitir  = b("autoOmitir", false)
    )
}
