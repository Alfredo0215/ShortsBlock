# Señal de los Shorts

Fase 1 de `PLAN.md`. Capturas del 2026-11-29 en un Moto g56 5G (Android 16), app de YouTube instalada en esa fecha (versión no anotada).
Fuente: `ShortsBlockService.kt` volcando a Logcat el árbol de la ventana activa, **solo vistas con identificador** (clase + `viewIdResourceName`, sin texto).

## Regla candidata

> **La pantalla es el reproductor de Shorts si el árbol de la ventana activa contiene una vista con id `com.google.android.youtube:id/reel_recycler`.**

- Señal **única** (no compuesta).
- Entrada mínima para `esShorts()` en la Fase 2: la lista de identificadores de vista del árbol.

## Resultado por pantalla

| Pantalla | Árboles | Con `reel_recycler` | Ids característicos |
|---|---|---|---|
| Inicio | 11 | 0 | `youtube_logo`, `home_tabs_bar`, `view_pager`, `results` |
| Video largo (normal, pantalla completa, con controles, miniplayer) | 5 | 0 | `watch_panel`, `watch_list`, `watch_player`, `fullscreen_engagement_panel_holder`, `modern_miniplayer_*` |
| Búsqueda (sugerencias) | 5 | 0 | `search_edit_text`, `results_recycler_view`, `edit_suggestion` |
| Búsqueda (resultados) | 5 | 0 | `search_query`, `search_clear`, `results` |
| **Short** | 9 | **9** | `reel_recycler`, `reel_player_page_container`, `reel_time_bar` |

Entradas al Short cubiertas: fila del inicio (2), pestaña Shorts (1), enlace externo (3); más scroll entre Shorts.

Criterio de la fase ("la regla clasifica bien las 4 pantallas en al menos 3 capturas de cada una"): **cumplido**.

## Árboles de ejemplo (recortados)

Short:
```
DrawerLayout id=more_drawer_container
  FrameLayout id=slim_status_bar_player_container
    FrameLayout id=accessibility_layer_container
      ViewGroup id=watch_while_layout_coordinator_layout
        ScrollView id=browse_fragment_layout_coordinator_layout
          FrameLayout id=nerd_stats_container
          RecyclerView id=reel_recycler            <- señal
            FrameLayout id=reel_player_page_container
          FrameLayout id=toolbar_container
      HorizontalScrollView id=pivot_bar
ViewGroup id=reel_time_bar
```

Video largo:
```
DrawerLayout id=more_drawer_container
  FrameLayout id=slim_status_bar_player_container
    FrameLayout id=accessibility_layer_container
      ViewGroup id=watch_while_time_bar_view
      ViewGroup id=watch_panel
        RecyclerView id=watch_list
```

## Señales descartadas

- **`reel_time_bar`:** apareció en un árbol del inicio justo después de salir de un Short (15:42:12). Falso positivo. Hipótesis sin comprobar: la vista queda en memoria, oculta.
- **Nombres de clase cortos (`xxg`, `axkb`):** son nombres ofuscados que cambian con cada versión de YouTube.
- **Contar vistas o comparar estructuras completas:** más frágil que un solo id y sin ventaja observada.

## Casos límite para las fases 2 y 3

1. **Hoja inferior sobre un Short** (menú de compartir o similar): la ventana activa pasa a ser la hoja (`coordinator`, `bottom_sheet_list`) y `reel_recycler` no aparece. La regla dice "no es Short" mientras la hoja está abierta. Al cerrarla vuelve a detectarse.
2. **Scroll entre Shorts:** no genera `TYPE_WINDOW_STATE_CHANGED`, solo `CONTENT_CHANGED` de `reel_recycler`.
3. **Entrada a un Short:** en las 6 entradas observadas llegó un `TYPE_WINDOW_STATE_CHANGED` a menos de 0,3 s del primer árbol con `reel_recycler`. Inferencia, no comprobado en el mismo instante (el volcado está limitado a uno cada 2 s). Lo decide la Fase 3.
4. **Fila de Shorts dentro del inicio o de la búsqueda:** sus elementos no tienen id propio en el árbol (solo `results`), así que no activan la regla, aunque el Short se reproduzca en línea (comprobado en la búsqueda).

## Fragilidad

`reel_recycler` es un nombre interno de YouTube, no una interfaz pública: puede cambiar en cualquier actualización sin aviso. Por eso la regla irá aislada en `DetectorShorts.kt` con pruebas basadas en estas capturas. Si un día deja de detectar, se repite esta captura y se cambia solo ese archivo.

## Contraste con `uiautomator dump` (2026-11-29)

Volcado hecho por `adb`, filtrando en el teléfono solo `resource-id` y clase; el XML se borró del teléfono en el mismo comando.

| Pantalla | `reel_recycler` | `reel_time_bar` |
|---|---|---|
| Short (pestaña) | Sí | Sí |
| Inicio (tras "atrás" desde el Short) | No | **Sí** |
| Short desde la fila del inicio | Sí | Sí |
| Video largo, pantalla normal | No | **Sí** |

- Confirma la regla y confirma que `reel_time_bar` no sirve: está en el árbol completo fuera de los Shorts.
- `uiautomator` muestra más ids que el servicio (p. ej. `reel_watch_fragment_root`, `reel_watch_player`, `watch_player`). Causa probable, sin comprobar: el servicio no pide las vistas "no importantes para accesibilidad" (`flagIncludeNotImportantViews`). No hace falta: `reel_recycler` sí llega al servicio.
- Con un video reproduciéndose, `uiautomator dump` puede fallar con `could not get idle state`; al reintentar funcionó.

## Fila de Shorts en la búsqueda

El usuario confirmó que en los resultados de búsqueda había una fila de Shorts y que uno se reproducía en línea. Ningún árbol de resultados tuvo `reel_*`: un Short **dentro de una lista** no activa la regla; solo el reproductor de Shorts a pantalla completa.

## No hecho

- Versión exacta de YouTube: no anotada. Se puede leer con `adb shell dumpsys package com.google.android.youtube | findstr versionName`.
