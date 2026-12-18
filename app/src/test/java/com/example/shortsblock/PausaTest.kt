package com.example.shortsblock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de estaEnPausa(). Cada caso indica qué regla incorrecta lo haría fallar.
 */
class PausaTest {

    private val fin = 1_000_000L

    @Test
    fun sinPausa_noEstaEnPausa() {
        // pausadoHasta = 0 (nunca se pausó). Falla si la regla devuelve siempre true.
        assertFalse(estaEnPausa(ahoraMs = fin, pausadoHastaMs = 0L))
    }

    @Test
    fun antesDelFin_estaEnPausa() {
        // Falla si la comparación está invertida o devuelve siempre false.
        assertTrue(estaEnPausa(ahoraMs = fin - 1, pausadoHastaMs = fin))
    }

    @Test
    fun justoEnElFin_noEstaEnPausa() {
        // Falla si se usa <= en lugar de <: la pausa duraría 1 ms de más.
        assertFalse(estaEnPausa(ahoraMs = fin, pausadoHastaMs = fin))
    }

    @Test
    fun despuesDelFin_noEstaEnPausa() {
        // La pausa terminó y el bloqueo vuelve solo. Falla si la regla ignora la hora actual.
        assertFalse(estaEnPausa(ahoraMs = fin + 1, pausadoHastaMs = fin))
    }

    @Test
    fun pausaRecienCreada_duraLoPrevisto() {
        // Al pausar se guarda ahora + DURACION_PAUSA_MS: en pausa 1 ms antes, fuera justo al final.
        val ahora = 5_000_000L
        val hasta = ahora + DURACION_PAUSA_MS
        assertTrue(estaEnPausa(hasta - 1, hasta))
        assertFalse(estaEnPausa(hasta, hasta))
    }
}
