package com.example.shortsblock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de esShorts() con ids de las capturas reales del 2026-11-29 (docs/senal-shorts.md).
 * Cada caso indica qué regla incorrecta lo haría fallar.
 */
class DetectorShortsTest {

    // Añade el prefijo de paquete que tienen los ids reales de YouTube.
    private fun ids(vararg cortos: String): List<String> =
        cortos.map { "com.google.android.youtube:id/$it" }

    @Test
    fun short_esShorts() {
        // Árbol de ejemplo de un Short. Falla si la regla se invierte o devuelve siempre false.
        val arbol = ids(
            "more_drawer_container", "slim_status_bar_player_container",
            "accessibility_layer_container", "watch_while_layout_coordinator_layout",
            "browse_fragment_layout_coordinator_layout", "nerd_stats_container",
            "reel_recycler", "reel_player_page_container", "toolbar_container",
            "pivot_bar", "reel_time_bar",
        )
        assertTrue(esShorts(arbol))
    }

    @Test
    fun videoLargo_noEsShorts() {
        // Falla si la regla devuelve siempre true.
        val arbol = ids(
            "more_drawer_container", "slim_status_bar_player_container",
            "accessibility_layer_container", "watch_while_time_bar_view",
            "watch_panel", "watch_list",
        )
        assertFalse(esShorts(arbol))
    }

    @Test
    fun inicio_noEsShorts() {
        assertFalse(esShorts(ids("youtube_logo", "home_tabs_bar", "view_pager", "results")))
    }

    @Test
    fun busquedaSugerencias_noEsShorts() {
        assertFalse(esShorts(ids("search_edit_text", "results_recycler_view", "edit_suggestion")))
    }

    @Test
    fun busquedaResultados_noEsShorts() {
        // Incluye el caso de una fila de Shorts reproduciéndose en línea: solo aparece `results`.
        assertFalse(esShorts(ids("search_query", "search_clear", "results")))
    }

    @Test
    fun inicioTrasSalirDeUnShort_conReelTimeBar_noEsShorts() {
        // reel_time_bar quedó en el árbol del inicio (falso positivo real).
        // Falla con una regla basada en reel_time_bar o en "el id contiene reel".
        assertFalse(esShorts(ids("youtube_logo", "home_tabs_bar", "results", "reel_time_bar")))
    }

    @Test
    fun hojaInferiorSobreUnShort_noEsShorts() {
        // Comportamiento DOCUMENTADO de la regla, no el deseado en el producto:
        // con la hoja abierta, la ventana activa es la hoja y no tiene reel_recycler.
        // Caso límite pendiente para la Fase 3.
        assertFalse(esShorts(ids("coordinator", "bottom_sheet_list")))
    }

    @Test
    fun arbolVacio_noEsShorts() {
        assertFalse(esShorts(emptyList()))
    }

    @Test
    fun mismoNombreEnOtroPaquete_noEsShorts() {
        // Falla si la regla compara solo el sufijo ":id/reel_recycler".
        assertFalse(esShorts(listOf("otra.app:id/reel_recycler")))
    }
}
