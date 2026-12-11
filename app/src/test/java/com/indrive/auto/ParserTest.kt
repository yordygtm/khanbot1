package com.indrive.auto

import org.junit.Assert.assertEquals
import org.junit.Test

class ParserTest {
    private val cfg = Config(0, 0.0, 0.0, 0, 2.5, 0.0, 750.0, 2700, 500, 800, true, true, true)

    @Test fun aceptaDentroDeTolerancia() {
        val t = listOf("Solicitud de viaje", "A 0,8 km", "B 5,2 km", "Ofrecen $ 3.900")
        assertEquals(Action.ACEPTAR, Parser.analyze(t, cfg).action)
    }

    @Test fun omiteRecogidaLejana() {
        val t = listOf("Solicitud de viaje", "A 4,1 km", "B 9,0 km", "Ofrecen $ 9.000")
        assertEquals(Action.OMITIR, Parser.analyze(t, cfg).action)
    }

    @Test fun omitePorNetoBajo() {
        val c = cfg.copy(costoKm = 400.0, minNeto = 2000)
        val t = listOf("Solicitud de viaje", "A 1,0 km", "B 3,0 km", "Ofrecen $ 3.000")
        assertEquals(Action.OMITIR, Parser.analyze(t, c).action)
    }

    @Test fun contraofertaPorPerdidaMedia() {
        val t = listOf("Solicitud de viaje", "A 0,5 km", "B 8,0 km", "Ofrecen $ 5.200")
        assertEquals(Action.CONTRAOFERTA, Parser.analyze(t, cfg).action)
    }

    @Test fun precioDesdeBotonGanaSobreCuerpo() {
        val t = listOf("Solicitud de viaje", "A 0,5 km", "B 5,0 km")
        assertEquals(Action.ACEPTAR, Parser.analyze(t, cfg, precioBoton = 3.900).action)
    }

    @Test fun botonConPrecioLargoEsAceptar() {
        assertEquals(true, Parser.esAceptar("Aceptar por $3.900"))
        assertEquals(false, Parser.esAceptar("Aceptar los terminos y condiciones del servicio de inDrive"))
    }
}
