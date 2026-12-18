package com.example.shortsblock

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent

/**
 * Fase 3: en cada evento, el servicio pide a la ventana activa las vistas con el id de la señal
 * y pregunta a esShorts() (DetectorShorts.kt) si es el reproductor de Shorts.
 * Si lo es, pulsa "atrás". Después espera ESPERA_MS antes de poder volver a pulsar, para no
 * encadenar varios "atrás" mientras el árbol todavía muestra el Short durante la animación de salida.
 *
 * Qué eventos y de qué apps llegan se decide en res/xml/accessibility_service_config.xml.
 */
class ShortsBlockService : AccessibilityService() {

    // Último resultado registrado (null = todavía ninguno). Evita repetir la misma línea en el log.
    private var ultimoResultado: Boolean? = null

    // Última situación de pausa registrada en el log (null = todavía ninguna).
    private var ultimoPausado: Boolean? = null

    // Configuración propia de la app (pausadoHasta). Android la guarda en memoria tras la primera
    // lectura, y la Activity corre en el mismo proceso: sus cambios se ven al momento.
    private val prefs by lazy { getSharedPreferences(PREFS_NOMBRE, MODE_PRIVATE) }

    // Momento del último "atrás" (reloj desde el arranque, en ms). 0 = nunca.
    private var ultimoAtrasMs = 0L

    // Momento de la última búsqueda de la señal (mismo reloj). 0 = nunca.
    private var ultimaBusquedaMs = 0L

    // Medida de los recorridos del árbol desde que se conectó el servicio (Fase 3: decide qué arreglo hace falta).
    private var recorridos = 0
    private var recorridosLentos = 0
    private var recorridoTotalMs = 0L
    private var recorridoMaxMs = 0L

    // Android llama a esta función cuando el usuario activa el servicio en Ajustes.
    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(ETIQUETA, "servicio conectado")
    }

    // Android llama a esta función cada vez que ocurre un evento de los tipos configurados.
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        // Límite de frecuencia: como mucho una búsqueda cada INTERVALO_MIN_MS; los eventos intermedios se ignoran.
        // Un Short genera eventos sin parar (barra de progreso), así que un evento ignorado no deja un Short sin detectar.
        val inicio = SystemClock.uptimeMillis()
        if (inicio - ultimaBusquedaMs < INTERVALO_MIN_MS) return
        ultimaBusquedaMs = inicio

        // Fase 5: en pausa no se pide nada a YouTube. La Activity guarda pausadoHasta; aquí solo se
        // compara con la hora actual, así que la pausa termina sola aunque la app esté cerrada.
        val pausado = estaEnPausa(System.currentTimeMillis(), prefs.getLong(CLAVE_PAUSADO_HASTA, 0L))
        if (pausado != ultimoPausado) {
            ultimoPausado = pausado
            Log.d(ETIQUETA, "pausa=$pausado")
        }
        if (pausado) return

        val ids = idsDeVentanaActiva() ?: return
        val ahora = SystemClock.uptimeMillis()
        registrarDuracion(ahora - inicio)

        val resultado = esShorts(ids)

        // Privacidad: solo se registran resultados y tiempos, nunca ids ni texto de la pantalla.
        if (resultado != ultimoResultado) {
            ultimoResultado = resultado
            Log.d(ETIQUETA, "esShorts=$resultado")
        }

        if (resultado && ahora - ultimoAtrasMs >= ESPERA_MS) {
            ultimoAtrasMs = ahora
            val aceptado = performGlobalAction(GLOBAL_ACTION_BACK)
            Log.d(ETIQUETA, "atras aceptado=$aceptado")
        }
    }

    // Acumula la duración y, cada RESUMEN_CADA recorridos, escribe un resumen.
    // Los totales son desde que se conectó el servicio: la última línea resume toda la sesión.
    private fun registrarDuracion(duracionMs: Long) {
        recorridos++
        recorridoTotalMs += duracionMs
        if (duracionMs > UMBRAL_LENTO_MS) recorridosLentos++
        if (duracionMs > recorridoMaxMs) recorridoMaxMs = duracionMs

        if (recorridos % RESUMEN_CADA == 0) {
            Log.d(
                ETIQUETA,
                "recorridos=$recorridos lentos=$recorridosLentos " +
                    "mediaMs=${recorridoTotalMs / recorridos} maxMs=$recorridoMaxMs"
            )
        }
    }

    /**
     * Devuelve los ids de las vistas de la ventana activa que tienen el id de la señal (ID_SENAL),
     * o null si no hay ventana activa. Nunca lee texto ni contentDescription.
     *
     * Fase 3: antes se recorría el árbol nodo a nodo (una llamada a YouTube por nodo; media ~48 ms).
     * Ahora se hace una sola petición y YouTube busca el id. La decisión sigue en esShorts().
     */
    private fun idsDeVentanaActiva(): List<String>? {
        val raiz = rootInActiveWindow ?: return null
        return raiz.findAccessibilityNodeInfosByViewId(ID_SENAL).mapNotNull { it.viewIdResourceName }
    }

    // Android obliga a declararla. Se llama cuando el sistema interrumpe al servicio.
    override fun onInterrupt() {
    }

    private companion object {
        const val ETIQUETA = "ShortsBlock"

        // Tiempo mínimo entre dos "atrás" [Validar en Fase 3]: si sale un doble "atrás", subir a 2000.
        const val ESPERA_MS = 1000L

        // Tiempo mínimo entre dos búsquedas de la señal. Retrasa la detección como mucho este tiempo.
        const val INTERVALO_MIN_MS = 200L

        // Medida temporal de la Fase 3: qué cuenta como recorrido lento y cada cuántos se resume.
        const val UMBRAL_LENTO_MS = 50L
        const val RESUMEN_CADA = 100
    }
}
