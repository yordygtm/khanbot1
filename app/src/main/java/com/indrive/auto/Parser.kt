package com.indrive.auto

import kotlin.math.roundToInt

enum class Action { ACEPTAR, CONTRAOFERTA, OMITIR, SIN_ACCION_PERDIDA, ERROR_DIR, SIN_LECTURA }

data class Config(
    val minPrecio: Int, val costoKm: Double, val comisionPct: Double,
    val minNeto: Int, val maxKmA: Double, val minRatio: Double,
    val valorKm: Double, val minSugerido: Int, val tolerancia: Int,
    val perdidaMax: Int, val autoAceptar: Boolean,
    val autoContra: Boolean, val autoOmitir: Boolean
)

data class Analysis(
    val kmA10: Int = -1, val kmB10: Int = -1, val precioOf: Int = -1,
    val sugerido: Int = -1, val neto: Int = 0, val clickPrice: Int? = null,
    val action: Action = Action.SIN_LECTURA,
    val motivo: String = "", val detail: String = ""
) {
    val kmA get() = kmA10 / 10.0
    val kmB get() = kmB10 / 10.0
    val listo get() = kmA10 >= 0 && kmB10 >= 0 && precioOf >= 0
}

object Parser {
    private val ACCEPT_RE = Regex("^\\s*(aceptar|tomar|acepto)\\b", RegexOption.IGNORE_CASE)
    private val OMITIR_RE = Regex("^\\s*(omitir|cerrar|skip|declinar|rechazar)\\b", RegexOption.IGNORE_CASE)
    private const val MAX_LARGO_BOTON = 40

    private val KM_RE = Regex("(\\d{1,3}(?:[.,]\\d)?)\\s*km", RegexOption.IGNORE_CASE)
    private val MONEY_RE = Regex("\\d{1,3}(?:[.\\s]\\d{3})+|\\d{2,6}")

    fun esAceptar(t: String): Boolean =
        t.length <= MAX_LARGO_BOTON && ACCEPT_RE.containsMatchIn(t)

    fun esOmitir(t: String): Boolean =
        t.length <= MAX_LARGO_BOTON && OMITIR_RE.containsMatchIn(t)

    fun moneyEn(t: String): Int? =
        MONEY_RE.find(t)?.value?.filter { c -> c.isDigit() }?.toIntOrNull()

    fun km10(texts: List<String>): List<Int> = texts.asSequence()
        .flatMap { t -> KM_RE.findAll(t).map { it.groupValues[1] } }
        .mapNotNull { it.replace(',', '.').toDoubleOrNull() }
        .map { (it * 10).roundToInt() }
        .toList()

    fun precio(texts: List<String>): Int? {
        texts.firstOrNull {
            it.contains("ofrec", true) || it.contains("precio", true) || it.contains('$')
        }?.let { t -> moneyEn(t)?.let { return it } }
        return texts.filterNot { it.contains("km", true) }
            .mapNotNull { moneyEn(it) }.maxOrNull()
    }

    fun analyze(texts: List<String>, cfg: Config, precioBoton: Int? = null): Analysis {
        if (texts.none { it.contains("Solicitud de viaje", true) }) return Analysis()

        val kms = km10(texts)
        if (kms.size < 2) return Analysis(detail = "faltan distancias")

        val kmA10 = kms[0]
        val kmB10 = kms[1]
        val precio = precioBoton ?: precio(texts)
            ?: return Analysis(kmA10 = kmA10, kmB10 = kmB10, detail = "falta precio")

        val kmA = kmA10 / 10.0
        val kmB = kmB10 / 10.0
        val sugerido = maxOf(cfg.minSugerido, ((kmB * cfg.valorKm) / 50).roundToInt() * 50)
        val neto = (precio - (kmA + kmB) * cfg.costoKm - precio * cfg.comisionPct / 100.0).roundToInt()
        val dif = precio - sugerido

        fun r(a: Action, motivo: String) = Analysis(
            kmA10, kmB10, precio, sugerido, neto, sugerido, a, motivo,
            "A=${kmA}km B=${kmB}km ofrecen=$precio (${if (precioBoton != null) "boton" else "cuerpo"}) sug=$sugerido neto=$neto"
        )

        if (kmA10 == kmB10 && kmA < 0.05) return r(Action.ERROR_DIR, "A y B iguales")
        if (kmA > cfg.maxKmA) return r(Action.OMITIR, "recogida ${kmA}km > ${cfg.maxKmA}km")
        if (cfg.minRatio > 0 && kmA >= 0.3 && precio / kmA < cfg.minRatio)
            return r(Action.OMITIR, "ratio ${(precio / kmA).roundToInt()} < ${cfg.minRatio}")
        if (precio < cfg.minPrecio) return r(Action.OMITIR, "precio $precio < ${cfg.minPrecio}")
        if (neto < cfg.minNeto) return r(Action.OMITIR, "neto $neto < ${cfg.minNeto}")

        if (dif >= -cfg.tolerancia) return r(Action.ACEPTAR, "dentro de tolerancia")
        if (-dif <= cfg.perdidaMax) return r(Action.CONTRAOFERTA, "contraoferta")
        return r(Action.SIN_ACCION_PERDIDA, "perdida ${-dif} > ${cfg.perdidaMax}")
    }
}
