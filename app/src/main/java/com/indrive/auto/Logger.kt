package com.indrive.auto

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Logger(private val ctx: Context) {
    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    fun add(a: Analysis, hecho: Boolean, lines: List<String>) {
        runCatching {
            val f = File(ctx.getExternalFilesDir(null), "registro.csv")
            val nuevo = !f.exists()
            f.appendText(buildString {
                if (nuevo) appendLine("fecha;accion;hecho;A10;B10;precio;sugerido;neto;motivo")
                append(fmt.format(Date())).append(';')
                append(a.action).append(';').append(hecho).append(';')
                append(a.kmA10).append(';').append(a.kmB10).append(';')
                append(a.precioOf).append(';').append(a.sugerido).append(';')
                append(a.neto).append(';').append(a.motivo).appendLine()
            })
            File(ctx.getExternalFilesDir(null), "ultimo.txt")
                .writeText(lines.joinToString("\n"))
        }
    }
}
