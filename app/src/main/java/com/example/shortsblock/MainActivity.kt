package com.example.shortsblock

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Date

class MainActivity : AppCompatActivity() {

    // Configuración propia de la app. El servicio lee el mismo archivo (mismo proceso).
    private val prefs by lazy { getSharedPreferences(PREFS_NOMBRE, MODE_PRIVATE) }

    // Cuenta atrás previa a la pausa (Fase 5). null = no hay ninguna en marcha.
    private var cuentaAtras: CountDownTimer? = null

    // Vuelve a pintar la pantalla cuando termina la pausa con la app abierta.
    private val handler = Handler(Looper.getMainLooper())
    private val refrescar = Runnable { actualizarPantalla() }

    private lateinit var textoEstadoShorts: TextView
    private lateinit var botonPausa: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        textoEstadoShorts = findViewById(R.id.textoEstadoShorts)
        botonPausa = findViewById(R.id.botonPausa)

        // Abre la lista de servicios de accesibilidad del sistema (no hay forma
        // estándar de abrir directamente la página de nuestro servicio).
        findViewById<View>(R.id.botonAjustes).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        botonPausa.setOnClickListener { alPulsarPausa() }
    }

    // onResume se ejecuta cada vez que la pantalla vuelve a primer plano,
    // también al volver de Ajustes. Por eso el estado se lee aquí y no en onCreate.
    override fun onResume() {
        super.onResume()
        actualizarPantalla()
    }

    // onStop: la pantalla dejó de verse (saliste de la app, se apagó la pantalla o se giró).
    // La cuenta atrás se cancela: hay que mirarla entera para que la pausa empiece.
    override fun onStop() {
        super.onStop()
        cancelarCuentaAtras()
        handler.removeCallbacks(refrescar)
    }

    private fun actualizarPantalla() {
        val activo = servicioActivo()
        mostrarEstado(activo)
        mostrarTarjetaShorts(activo)
    }

    // Pregunta al sistema qué servicios de accesibilidad están activados y
    // busca el nuestro comparando paquete + clase (ComponentName).
    private fun servicioActivo(): Boolean {
        val am = getSystemService(AccessibilityManager::class.java)
        val nuestro = ComponentName(this, ShortsBlockService::class.java)
        return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any {
                val s = it.resolveInfo.serviceInfo
                ComponentName(s.packageName, s.name) == nuestro
            }
    }

    // Bloque de arriba: solo dice si el servicio está encendido. La pausa se muestra en la tarjeta.
    private fun mostrarEstado(activo: Boolean) {
        findViewById<View>(R.id.bloqueEstado).setBackgroundColor(
            ContextCompat.getColor(this, if (activo) R.color.estado_activo else R.color.estado_inactivo)
        )
        findViewById<TextView>(R.id.textoEstado).setText(
            if (activo) R.string.estado_activo else R.string.estado_inactivo
        )
        findViewById<TextView>(R.id.textoEstadoDetalle).setText(
            if (activo) R.string.estado_activo_detalle else R.string.estado_inactivo_detalle
        )
    }

    // Tarjeta: 4 situaciones. Sin servicio / cuenta atrás / en pausa / bloqueando.
    private fun mostrarTarjetaShorts(activo: Boolean) {
        handler.removeCallbacks(refrescar)
        val ahora = System.currentTimeMillis()
        val hasta = prefs.getLong(CLAVE_PAUSADO_HASTA, 0L)

        when {
            !activo -> {
                cancelarCuentaAtras()
                textoEstadoShorts.setText(R.string.tarjeta_shorts_sin_proteccion)
                botonPausa.visibility = View.GONE
            }
            // La cuenta atrás pinta su propio texto en cada tick.
            cuentaAtras != null -> botonPausa.visibility = View.VISIBLE
            estaEnPausa(ahora, hasta) -> {
                textoEstadoShorts.text = getString(R.string.tarjeta_shorts_en_pausa, formatoHora(hasta))
                botonPausa.setText(R.string.boton_reanudar)
                botonPausa.visibility = View.VISIBLE
                handler.postDelayed(refrescar, hasta - ahora)
            }
            else -> {
                textoEstadoShorts.setText(R.string.tarjeta_shorts_bloqueando)
                botonPausa.text = getString(R.string.boton_pausar, DURACION_PAUSA_MS / 60_000)
                botonPausa.visibility = View.VISIBLE
            }
        }
    }

    // El mismo botón hace tres cosas según la situación.
    private fun alPulsarPausa() {
        when {
            cuentaAtras != null -> cancelarCuentaAtras()
            // Reanudar no tiene fricción: es la dirección segura.
            estaEnPausa(System.currentTimeMillis(), prefs.getLong(CLAVE_PAUSADO_HASTA, 0L)) ->
                prefs.edit { remove(CLAVE_PAUSADO_HASTA) }
            else -> iniciarCuentaAtras()
        }
        actualizarPantalla()
    }

    private fun iniciarCuentaAtras() {
        botonPausa.setText(R.string.boton_cancelar)
        cuentaAtras = object : CountDownTimer(ESPERA_PAUSA_MS, 1000L) {
            override fun onTick(msRestantes: Long) {
                // Redondeo hacia arriba: muestra 10, 9, … 1 y nunca 0.
                val s = (msRestantes + 999) / 1000
                textoEstadoShorts.text = getString(R.string.tarjeta_shorts_pausando, s.toInt())
            }

            override fun onFinish() {
                cuentaAtras = null
                // Se guarda "hasta cuándo", no "pausado sí/no": el reloj termina la pausa solo.
                prefs.edit { putLong(CLAVE_PAUSADO_HASTA, System.currentTimeMillis() + DURACION_PAUSA_MS) }
                actualizarPantalla()
            }
        }.start()
    }

    private fun cancelarCuentaAtras() {
        cuentaAtras?.cancel()
        cuentaAtras = null
    }

    // Respeta el formato de 12 o 24 horas elegido en el teléfono.
    private fun formatoHora(ms: Long): String = DateFormat.getTimeFormat(this).format(Date(ms))
}
