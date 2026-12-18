 # Plan: ShortsBlock

Formato: planificar-fases v1 · módulos: software

## Estado actual
- Fase en curso: 6, Uso real, en `[ ]` (esqueleto) · Última actualización: 2026-11-29
- Bloqueo (Fase 3), pantalla principal (Fase 4) y pausa con fricción (Fase 5) verificados. El log de medida (`recorridos=…`) se mantiene para medir la batería en la Fase 6.
- **Siguiente acción:**
  1. (Claude) Fase 6: completar el esqueleto (qué se anota cada día, cómo se mide batería y apagados del servicio) y proponerlo antes de empezar la semana de uso.

Leyenda: [ ] pendiente · [~] en curso · [h] hecho sin verificar · [x] verificado (fecha)
Decisiones: [Firme] ya decidida · [Validar en Fase N] supuesto a comprobar
Hechos externos: [volátil] dato que caduca: se anota con fuente y fecha
Modo de trabajo: `CLAUDE.md` de este proyecto (que a su vez remite al `CLAUDE.md` global).
**Hecho siempre incluye:** `.\gradlew.bat assembleDebug` compila sin errores; desde la Fase 2, `.\gradlew.bat test` pasa.

## Resumen de la arquitectura
- **Decisión:** app nativa en Kotlin con un `AccessibilityService` que solo escucha
  `com.google.android.youtube`. Una función pura `esShorts(...)` decide si la pantalla actual es el
  reproductor de Shorts; si lo es, el servicio llama a `performGlobalAction(GLOBAL_ACTION_BACK)`.
  La app tiene una pantalla principal visible y manipulable: si el servicio está activo, el bloqueo
  de Shorts con su estado, un botón a Ajustes y una pausa con fricción (fases 4 y 5).
  **Para crecer:** cada bloqueo es su propio detector puro (hoy solo `DetectorShorts.kt`). No hay
  perfiles, horarios ni lista de reglas hasta que exista un segundo bloqueo real; entonces se decide.
- **Alternativa descartada:** filtro VPN/DNS (no distingue Shorts de videos normales), estadísticas
  de uso (no sabe qué pantalla está abierta), cliente de YouTube modificado (no se aprende a diseñar;
  va contra los términos de YouTube), Flutter o MAUI (añaden una capa sobre código que igualmente
  sería nativo).
- **Qué observación la haría revisar:** que el árbol de vistas de YouTube no deje distinguir los Shorts
  (Fase 1), o que Android 16 no permita activar el servicio en una app instalada por USB (Fase 0).

## Mapa de fases
| Fase | Entregable demostrable | Escribe | Estado |
|---|---|---|---|
| 0 | Servicio activado que registra en Logcat los eventos de YouTube | Claude | [x] |
| 1 | Señal de detección documentada a partir de capturas reales | Claude | [x] |
| 2 | `esShorts()` aislada y con pruebas JUnit en verde | Claude | [x] |
| 3 | Al abrir un Short, la app te saca sola | Claude | [x] |
| 4 | Pantalla principal: estado del servicio, tarjeta "YouTube Shorts" y botón a Ajustes | Claude | [x] |
| 5 | Pausa de 15 min con espera previa, que se reactiva sola | Claude | [x] |
| 6 | Una semana de uso real sin fallos; AppBlock ya no hace falta | Claude | [ ] (esqueleto) |

En todas las fases, el usuario hace la verificación en el teléfono (instalar, activar, navegar en YouTube).

---

## Fase 0: Validación  [x] (2026-11-29)
**Objetivo:** comprobar que en el Moto g56 5G (Android 16) se puede activar un servicio de accesibilidad propio y que recibe eventos de YouTube.
**Entregable demostrable:** app instalada por USB, servicio activado en Ajustes, y Logcat mostrando eventos con `packageName=com.google.android.youtube` al navegar en YouTube.
**Escribe:** Claude (el usuario crea el proyecto con el asistente de Android Studio y verifica en el teléfono).
**Decisiones:**
- [Validar en Fase 0] S1: Android 16 deja activar el servicio en una app instalada desde Android Studio (ajustes restringidos). → Si sale el aviso, se registra cómo desbloquearlo. Si no se puede activar de ninguna forma, el plan se detiene y se revisa la arquitectura.
- [Validar en Fase 0] S2: con el filtro `packageNames` solo llegan eventos de YouTube. → Si llegan de otras apps, se filtra también en el código.
- [Validar en Fase 0] S3 [volátil]: la verificación de desarrolladores de Google no bloquea instalar apps propias por USB/ADB en el país del usuario. → Se consulta la documentación oficial de Android Developers y se anotan la fuente y la fecha. Si las bloquea, se añade un paso de registro antes de la Fase 1.
- [Firme] Plantilla "Empty Views Activity" en Kotlin (sin Compose): menos conceptos nuevos.
**Tareas:**
- Proyecto `ShortsBlock` (paquete `com.example.shortsblock`) creado con el asistente.
- `app/src/main/java/com/example/shortsblock/ShortsBlockService.kt`: hereda de `AccessibilityService` y solo escribe cada evento en el log con la etiqueta `ShortsBlock`.
- `app/src/main/res/xml/accessibility_service_config.xml`: eventos `typeWindowStateChanged|typeWindowContentChanged`, `packageNames="com.google.android.youtube"`.
- `app/src/main/AndroidManifest.xml`: declarar el servicio con el permiso `android.permission.BIND_ACCESSIBILITY_SERVICE`.
- `app/src/main/res/values/strings.xml`: la descripción que Android muestra en Ajustes.
- Claude Code: revisar el enfoque en modo plan antes de escribir los archivos.
**Hecho cuando:** `adb logcat -s ShortsBlock` muestra eventos de YouTube al abrir el inicio, un video y un Short; el registro tiene el resultado de S1, S2 y S3.
**Verificación:** manual en el Moto g56 5G. No hay pruebas automáticas porque todavía no hay lógica propia que probar.
**Fuera de alcance:** detectar Shorts, bloquear, pantalla de estado.
**Riesgos:** que S1 falle → se documenta y se para en el punto de revisión.
**Qué debes entender:** qué es un servicio frente a una Activity; qué es el manifiesto y por qué Android exige declarar el servicio y su permiso; qué es un evento de accesibilidad.
**Punto de revisión:** ¿algún supuesto resultó falso? ¿Cambian las fases 1–4?
- **Respuesta (2026-11-16, provisional hasta confirmar S2):** ningún supuesto resultó falso con lo comprobado hasta ahora. S1 se cumple (el servicio se activó en Android 16 con la app instalada desde el PC). S3 se cumple (ADB no exige verificación). S2 está sin confirmar; si resultara falso, el cambio es pequeño y ya está previsto: una comprobación del paquete al principio de `onAccessibilityEvent`. Las fases 1–4 no cambian. Dos ajustes menores: la tarea de la Fase 1 "Activar `canRetrieveWindowContent`" ya está hecha desde la Fase 0, y la Fase 3 necesita que AppBlock no esté bloqueando YouTube durante las pruebas (ver Riesgos globales).
**Notas:**
- 2026-11-29, cierre de la fase:
  - **El teléfono es un Moto g56 5G** (`moto_g56_5G`, visto con `adb devices -l`), no un g54: el dato anterior estaba mal escrito. Todo lo verificado en esta fase se hizo en el g56.
  - **El servicio estaba apagado** al empezar la sesión: `enabled_accessibility_services` solo tenía AppBlock. El 2026-11-15 estaba activo. Causa desconocida (no se sabe si fue una reinstalación, un reinicio o el sistema). El usuario lo reactivó. Dato para la Fase 6.
  - **S1: sin aviso de "ajuste restringido".** Al reactivar el servicio solo salió el diálogo normal de accesibilidad ("¿dar control total del dispositivo?"); el usuario pulsó Permitir y se activó. No hizo falta desbloquear nada.
  - **S2: se cumple.** Con el filtro `tag:ShortsBlock`, el usuario abrió varias apps, entre ellas Chrome, y solo aparecieron líneas con `paquete=com.google.android.youtube`.
  - **`idVista`: trae nombres reales en parte de los eventos** y `null` en otros. Vistos: `reel_recycler` (en un Short), `accessibility_layer_container`, `browse_fragment_layout_coordinator_layout`. Hipótesis para la Fase 1, sin comprobar: `reel_recycler` es candidato a señal de Shorts ("reel" parece el nombre interno de los Shorts).
  - **Observación del usuario:** el log solo mostró eventos dentro de un Short, no en el inicio. Contradice la nota del 2026-11-16, donde sí hubo eventos en el inicio. Sin explicar; posible causa: una pantalla quieta no genera `CONTENT_CHANGED`. Se revisa en la Fase 1 (afecta al supuesto de que `STATE_CHANGED` basta).
- 2026-11-16, verificación en el Moto g56 5G:
  - **Criterio de la fase, confirmado por el usuario:** con `adb logcat -s ShortsBlock` aparecieron eventos con `paquete=com.google.android.youtube` al abrir el inicio, un video normal y un Short.
  - **Comprobado por Claude con `adb` (2026-11-15):** la app está instalada (`com.example.shortsblock`); el servicio está en "Enabled services" y en "Bound services" de `dumpsys accessibility`, con los tipos de evento y el `notificationTimeout=100` configurados; "Crashed services" está vacío. Claude no llegó a leer ninguna línea del log: en el primer intento el búfer estaba vacío y en el segundo el teléfono se había desconectado.
  - **S1: se cumple.** El servicio se pudo activar. **Sin confirmar:** si salió el aviso de "ajuste restringido" y cómo se desbloqueó.
  - **S2: sin confirmar.** No hay dato sobre si llegan eventos de otros paquetes al abrir otra app.
  - **`idVista`: sin confirmar** si trae nombres reales o siempre `null`. No es criterio de la Fase 0, pero la Fase 1 depende de ello.
  - **S3:** resuelto, ver la nota del 2026-11-15 más abajo.
  - La fase sigue en `[h]` porque falta S2. Pasa a `[x]` cuando el usuario dé ese dato.
- 2026-11-16, entorno: `adb` no está en el `PATH` de PowerShell (está en `%LOCALAPPDATA%\Android\Sdk\platform-tools`). La depuración por Wi-Fi se cortó sola a mitad de sesión. El búfer de Logcat del teléfono es de 256 KiB y se sobrescribe rápido. Todo esto está en `CLAUDE.md`.
- 2026-11-15: reinicio desde cero. Una nota anterior decía que Claude había creado el proyecto a mano y que compilaba, pero ese código no está en la carpeta ni en Git (no había commits). Se vuelve al plan original: el usuario crea el proyecto con el asistente de Android Studio.
- Confirmado (2026-11-15): compilar desde PowerShell con `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"` antes de `.\gradlew.bat` funciona. Viene de una nota anterior que el motivo es que el `java` del PATH es Java 8; eso último no se volvió a comprobar. Desde Android Studio no hace falta.
- 2026-11-15: servicio escrito y `assembleDebug` compila. Las decisiones de diseño de esta fase están en el Registro de decisiones.
- 2026-11-15, resultado de S3 [volátil]: **no bloquea**. Las instalaciones por ADB quedan fuera de la verificación de desarrolladores, en cualquier país; `.\gradlew.bat installDebug` instala por ADB, así que no hace falta registrarse. Fuente: preguntas frecuentes oficiales, https://developer.android.com/developer-verification/guides/faq (consultada el 2026-11-15): "As a developer, you are free to install apps without verification with ADB" y "there are no changes to how ADB works". Límite de lo comprobado: vale para instalar por USB/ADB. Instalar el APK copiándolo al teléfono y abriéndolo es otro caso (la fuente dice que desde el 2026-09-30 la exigencia solo aplica a ciertas tiendas en algunos países y que se extenderá a todo el mundo en 2027). Volver a consultar si en 2027 `installDebug` empieza a fallar.
- 2026-11-15: la plantilla del asistente no compilaba. `assembleDebug` fallaba en `:app:checkDebugAarMetadata` porque `androidx.core:core-ktx:1.19.1` exige `compileSdk` 37 y AGP 9.1.0 o superior, y el proyecto usa AGP `9.0.1` con `compileSdk` 36.1. Resuelto bajando `coreKtx` a `1.17.0` en `gradle/libs.versions.toml` (una línea); con eso `assembleDebug` compila. No se subió AGP ni el `compileSdk`. Si Android Studio propone actualizar `core-ktx`, no aceptarlo sin subir antes AGP y el SDK.

---

## Fase 1: Encontrar la señal de los Shorts  [x] (2026-11-29)
**Objetivo:** descubrir qué elemento de la pantalla distingue el reproductor de Shorts de un video normal.
**Entregable demostrable:** `docs/senal-shorts.md` con capturas del árbol de vistas (Shorts, video normal, inicio, búsqueda) y la regla candidata.
**Escribe:** Claude (el usuario navega en YouTube y pasa los fragmentos de log).
**Decisiones:**
- [Validar en Fase 1] Existe un identificador (`viewIdResourceName`), clase o descripción estable que solo aparece en el reproductor de Shorts. → Si no existe, se combinan varias señales. Si ni así se puede, se revisa la arquitectura.
- [Validar en Fase 1] `TYPE_WINDOW_STATE_CHANGED` basta para detectar la entrada. → Si no basta, hace falta procesar `CONTENT_CHANGED` y la Fase 3 debe limitar la frecuencia.
**Tareas:**
- Activar `canRetrieveWindowContent` y registrar el árbol de nodos (solo identificadores y clases, sin texto) cuando cambia la pantalla.
- Contrastar con `adb shell uiautomator dump` en las mismas pantallas.
- Cubrir las tres entradas a un Short: pestaña Shorts, fila del inicio, enlace externo.
- Claude Code: leer solo los fragmentos de log relevantes, no logs enteros.
**Hecho cuando:** la regla candidata clasifica bien las 4 pantallas en al menos 3 capturas de cada una.
**Verificación:** manual, comparando capturas.
**Fuera de alcance:** bloquear; la función definitiva.
**Riesgos:** que el log incluya contenido privado → solo se registran identificadores y clases.
**Qué debes entender:** qué es el árbol de vistas y por qué una regla basada en identificadores internos es frágil.
**Punto de revisión:** ¿la señal es única o compuesta? Eso fija la entrada de `esShorts()` en la Fase 2.
**Resultado (2026-11-29, verificado por el usuario: "todo cuadra"):**
- Criterio cumplido: `reel_recycler` en 9/9 árboles de Short (fila del inicio, pestaña, enlace, scroll) y en 0/26 de otras pantallas (inicio 11, video largo 5, búsqueda 10, incluida una fila de Shorts reproduciéndose en línea). Detalle en `docs/senal-shorts.md`.
- Contraste con `uiautomator dump` hecho: confirma `reel_recycler` y muestra `reel_time_bar` también en el inicio y en un video largo.
**Notas (para depurar):**
- Formato del volcado en Logcat: `--- arbol motivo=... vistasConId=N sinId=M ---` … `--- fin arbol ---`, una línea por vista con id (sangría = profundidad).
- Con una hoja inferior abierta sobre un Short, la ventana activa es la hoja y `reel_recycler` no aparece (caso límite para la Fase 3).
- `STATE_CHANGED` llegó en 6/6 entradas a un Short, a menos de 0,3 s del primer árbol con `reel_recycler`; no llega al hacer scroll entre Shorts. Inferencia, no medido en el mismo instante.

---

## Fase 2: Regla de detección aislada y probada  [x] (2026-11-29)
**Objetivo:** convertir la regla de la Fase 1 en una función pura con pruebas.
**Entregable demostrable:** `esShorts()` + pruebas JUnit en verde con datos de capturas reales.
**Escribe:** Claude.
**Decisiones:**
- [Firme] `esShorts()` no recibe `AccessibilityNodeInfo` (solo existe en el teléfono), sino datos simples (lista de identificadores y clases): así se prueba en el PC.
- [Validar en Fase 1] El formato exacto de la entrada depende de si la señal es única o compuesta. → Resuelto (2026-11-29): señal única; basta la lista de identificadores de vista.
**Tareas:** `DetectorShorts.kt` (función pura), `DetectorShortsTest.kt` (pruebas), y la conversión de nodos a datos simples dentro del servicio.
**Hecho cuando:** `.\gradlew.bat test` pasa, con casos que fallarían si la regla se invierte o se elimina: Short → true; video normal, inicio y búsqueda → false.
**Verificación:** automática.
**Fuera de alcance:** la acción de bloqueo.
**Riesgos:** pruebas que pasan con cualquier regla → revisar que cada caso distinga una regla correcta de una incorrecta.
**Qué debes entender:** por qué se separa la lógica de la plataforma, y qué hace que una prueba proteja de verdad.
**Punto de revisión:** ¿la entrada cubre las tres entradas a un Short?
**Notas:**
- (2026-11-29) Hecho: `esShorts(idsDeVista: Collection<String>)` compara el id completo exacto. `DetectorShortsTest.kt` tiene 9 casos: Short, video largo, inicio, 2 de búsqueda, inicio con `reel_time_bar`, hoja inferior, árbol vacío y el mismo nombre en otro paquete. `assembleDebug` y `test` en verde.
- Prueba de que las pruebas protegen: con la regla incorrecta "algún id contiene `reel`" fallan 2 casos (`reel_time_bar` y otro paquete). Se devolvió la regla correcta.
- Punto de revisión: el doc no guardó un árbol por cada entrada al Short. Las pruebas usan el árbol de ejemplo. Inferencia: basta, porque la regla solo mira un id y ese id estuvo en las 9 capturas de las tres entradas.
- Servicio: se quitaron el volcado (`volcarArbolSiToca`), el log por evento y el límite de 2 s. El árbol se recorre en cada evento; el coste no está medido. Limitar la frecuencia queda para la Fase 3.
- **Verificado por el usuario (2026-11-29):** "las pruebas funcionan"; esta vez el servicio no se apagó tras `installDebug`. Pasos que se pidieron: `installDebug` → comprobar el servicio en Ajustes → Accesibilidad → `adb logcat -s ShortsBlock`. Abrir un Short por la pestaña, la fila del inicio y un enlace debe dar `esShorts=true`. Volver, o abrir un video largo, debe dar `esShorts=false`. En el log no debe aparecer ningún árbol.

---

## Fase 3: Bloqueo  [x] (2026-11-29)
> **Fase detallada (2026-11-29)** con planificar-fases. Se partió del esqueleto; el objetivo, el entregable y el criterio no cambian, solo se concretan.

**Objetivo:** el servicio llama a `esShorts()` y, si da true, pulsa "atrás" una sola vez.
**Entregable demostrable:** abrir un Short desde cualquiera de las tres entradas (pestaña Shorts, fila del inicio, enlace externo) te devuelve a la pantalla anterior.
**Escribe:** Claude.
**Decisiones:**
- [Firme] Se decide con **cualquier evento** que ya llega (`STATE_CHANGED` y `CONTENT_CHANGED`, según `accessibility_service_config.xml`), no solo con `STATE_CHANGED`. Así se cubre el scroll entre Shorts, que solo genera `CONTENT_CHANGED`. Con esto, el supuesto de la Fase 1 "`STATE_CHANGED` basta" deja de afectar al diseño y no hay que validarlo.
- [Firme] **Anti-bucle:** después de pulsar "atrás", el servicio no vuelve a pulsar durante `ESPERA_MS`, aunque el árbol siga teniendo `reel_recycler` durante la animación de salida. La lógica vive en `ShortsBlockService.kt`, sin función pura ni pruebas JUnit (decisión del usuario: son pocas líneas y se verifica en el teléfono).
- [Validar en Fase 3] `ESPERA_MS = 1000`. → Si en la verificación sale un doble "atrás" (te saca de YouTube o salta dos pantallas), se sube a 2000 ms. Si un Short sigue en pantalla después de 3 intentos, se para y se investiga por qué "atrás" no funciona en ese contexto.
- [Validar en Fase 3] **Frecuencia:** no se añade ningún límite propio. `notificationTimeout="100"` ya deja pasar como mucho un evento de cada tipo cada 100 ms. Se mide cuánto tarda cada recorrido del árbol, y en el log solo se escribe el máximo, en ms. → Si algún recorrido pasa de 50 ms, se añade un límite antes de cerrar la fase.
- [Firme] **Hoja inferior sobre un Short:** no se trata. El bloqueo llega al cerrarla. Es un comportamiento conocido y aceptado (decisión del usuario).
- [Firme] A dónde lleva "atrás" lo decide YouTube. Desde un enlace externo se vuelve a la app de origen, y se acepta.
**Tareas:**
- `ShortsBlockService.kt`: si `esShorts(ids)` da true y ya pasó `ESPERA_MS` desde el último "atrás", llamar a `performGlobalAction(GLOBAL_ACTION_BACK)` y guardar `ultimoAtrasMs`. Registrar en el log `atras` (sin ids ni texto) y la duración máxima del recorrido.
- `DetectorShorts.kt` y sus pruebas no cambian. `.\gradlew.bat test` debe seguir en verde.
- Antes de probar: desactivar el servicio de accesibilidad de AppBlock y comprobar que ShortsBlock está activo en Ajustes → Accesibilidad.
**Hecho cuando:** en el Moto g56 5G:
- 10 de 10 entradas a un Short (al menos 3 por cada entrada) terminan en salida automática;
- 10 videos largos, más el inicio y la búsqueda, sin ninguna salida falsa;
- en el log, cada salida tiene una sola línea `atras`, sin dos seguidas en la misma salida;
- el máximo de duración registrado está anotado en Notas.
**Verificación:** manual en el teléfono, con cable USB y `adb logcat -s ShortsBlock` abierto mientras se usa YouTube. Queda `[h]` hasta que el usuario lo confirme.
**Fuera de alcance:** la pausa (Fase 5), la pantalla principal (Fase 4), contar bloqueos, la hoja inferior y la optimización de batería (Fase 6).
**Riesgos:**
- Doble "atrás" que te saca de YouTube → subir `ESPERA_MS` (ver la decisión).
- Una salida falsa en un video normal → parar la fase. Volver a capturar el árbol con `uiautomator dump` (el volcado ya no existe) y revisar la regla en `DetectorShorts.kt`.
- Log vacío → el servicio se apagó: comprobar Ajustes → Accesibilidad.
- AppBlock interfiere → debe estar desactivado antes de probar.
**Qué debes entender:** por qué llegan muchos eventos seguidos y por qué el árbol tarda en reflejar una acción. Entre que pulsas "atrás" y que el árbol pierde `reel_recycler` pasa un tiempo; en ese intervalo, la misma regla volvería a pulsar. Qué es `performGlobalAction`. Por qué una espera mínima corta el bucle y qué cuesta: si "atrás" falla, se reintenta solo una vez por segundo.
**Punto de revisión:** ¿bastó 1 s? ¿La duración del recorrido obliga a limitar la frecuencia? La Fase 5 añadirá "si está en pausa, no bloquear" a la misma condición. Si el `if` del servicio crece más allá de eso, conviene pasarlo a una función pura con pruebas.
**Notas:**
- (2026-11-29) Hecho: `ShortsBlockService.kt` pulsa `GLOBAL_ACTION_BACK` si `esShorts()` da true y han pasado `ESPERA_MS = 1000` desde el último "atrás". `assembleDebug` y `test` en verde.
- Líneas del log: `esShorts=true/false` (solo al cambiar), `atras aceptado=true/false` (lo que devuelve `performGlobalAction`) y `recorridoMaxMs=N` (solo cuando aparece un máximo nuevo; el último valor es el que se anota).
- La medida se hace con `SystemClock.uptimeMillis()`, que tiene resolución de 1 ms. Basta para el umbral de 50 ms.
- **Resultado en el teléfono (2026-11-29, usuario):** `recorridoMaxMs=557`, y una sola línea `atras` en cada salida (anti-bucle con 1000 ms correcto). 557 ms supera el umbral de 50 ms: según la decisión fijada antes de medir, hay que añadir un límite antes de cerrar la fase. Solo se tiene el máximo, así que no se sabe si fue un caso aislado o lo normal.
- Salidas falsas: ninguna en 10 videos largos, el inicio y la búsqueda (usuario, 2026-11-29). Esa parte del criterio está cumplida.
- **Medida 2 (decisión del usuario: medir antes de arreglar).** El log escribe `recorridos=N lentos=M mediaMs=X maxMs=Y` cada 100 recorridos; "lento" significa > 50 ms. **Criterio fijado antes de medir:**
  - `lentos` ≤ 5 % de `recorridos` → límite de frecuencia en el servicio. No cambia la arquitectura.
  - `lentos` > 5 % → proponer `findAccessibilityNodeInfosByViewId(ID_SENAL)`. Es un cambio de arquitectura: requiere la aprobación del usuario y cambiar `DetectorShorts.kt` y sus pruebas.
  - El umbral de 50 ms no cambia en ningún caso.
- **Resultado de la medida 2 (2026-11-29, log del usuario):** `recorridos=600 lentos=198 mediaMs=49 maxMs=749`, es decir, 33 % de recorridos lentos → según el criterio, se propone `findAccessibilityNodeInfosByViewId`. Ritmo entre los resúmenes 100 y 600: unos 16 recorridos/s × ~48 ms. Es una estimación: el servicio pasa ~80 % del tiempo recorriendo el árbol. Del `esShorts=true` al `atras` pasan 2-3 ms; de `atras` a `esShorts=false`, 0,3-0,75 s.
- **Cambio aprobado por el usuario (2026-11-29):** `idsDeVentanaActiva()` ya no recorre el árbol. Llama a `findAccessibilityNodeInfosByViewId(ID_SENAL)` y le pasa a `esShorts()` los ids encontrados. `DetectorShorts.kt` y sus 9 pruebas no cambian. Se quitó `PROFUNDIDAD_MAX`. Compila y `test` en verde.
- **Verificación pendiente (usuario), medida 3:** como la forma de obtener los ids cambió, hay que repetir todo el criterio: 10 de 10 salidas, ninguna salida falsa, un solo `atras` por salida, y la última línea `recorridos=…`. Hipótesis sin medir: `lentos` cae casi a 0. Si sigue > 5 %, se para y se consulta.
- **Resultado de la medida 3 (2026-11-29, log del usuario):** `recorridos=900 lentos=44 mediaMs=16 maxMs=285`, es decir, 4,9 %. La media baja ~3 veces y el máximo, de 749 a 285 ms. La hipótesis "casi a 0" era falsa: siguen saliendo búsquedas lentas, aunque por poco quedan por debajo del 5 %. Funcionamiento (10/10, salidas falsas, `atras`): sin confirmar con esta versión.
- Aplicando el criterio (≤ 5 % → límite de frecuencia): se añade `INTERVALO_MIN_MS = 200`, como mucho una búsqueda cada 200 ms, en el código. Se eligió el código y no subir `notificationTimeout`, porque así el primer evento se procesa al momento. Inferencia, no comprobada: con `notificationTimeout`, Android podría retrasar cada evento. Riesgo: si se ignora el último evento de una ráfaga, ese estado no se evalúa. Para un Short no importa, porque genera eventos sin parar. Compila y `test` en verde.
- **Medida 4, con límite de 200 ms (2026-11-29, usuario):** sesión corta `recorridos=200 lentos=16 mediaMs=24 maxMs=215` (8 %); sesión más larga `recorridos=700 lentos=40 mediaMs=23 maxMs=640` (5,7 %). El usuario nota la salida más rápida que antes. Inferencia: con la muestra más grande el % se acerca a la medida 3 (4,9 %), así que el 8 % era ruido de una muestra pequeña. El máximo de 640 ms es un caso aislado; con el límite solo puede retrasar una detección.
- **Verificado por el usuario (2026-11-29):** "sí" a las tres partes del criterio con esta versión: 10/10 salidas (al menos 3 por entrada), un solo `atras` por salida y ninguna salida falsa. El usuario acepta un ~5 % de búsquedas lentas: no tienen coste visible y la batería se mide en la Fase 6. Lo que se pidió verificar: 10/10 salidas, ninguna salida falsa, un solo `atras` por salida y la última línea `recorridos=…`. Se espera ver menos recorridos por minuto de uso; el % de lentos no debería cambiar, porque el límite no acelera cada búsqueda.

> **Cambio de plan (2026-11-29):** el usuario decide que ShortsBlock **reemplace por completo a AppBlock**. Hoy AppBlock no se usa para nada más, y bloquear Shorts en AppBlock exige el plan Premium. Requisitos nuevos: (1) la app debe tener una **interfaz visible y manipulable**, inspirada en AppBlock, y no ser una herramienta invisible; (2) **fricción solo dentro de la app**: pausar exige esperar unos segundos y la pausa dura un tiempo fijo y se reactiva sola. Apagar el servicio desde los Ajustes de Android queda sin proteger, y el usuario lo acepta; (3) la acción del MVP sigue siendo "atrás"; (4) pensada para crecer (otros detectores: app completa, Reels), sin construir hoy perfiles ni horarios. **Qué cambia:** la antigua Fase 4 ("Uso real y estado", en esqueleto) se divide en tres fases con un entregable cada una: 4 (pantalla principal), 5 (pausa con fricción) y 6 (uso real). **Qué no cambia:** las fases 0 a 3 y todo el trabajo hecho; no hace falta reescribir nada.

## Fase 4: Pantalla principal  [x] (2026-11-29)
**Objetivo:** que al abrir ShortsBlock se vea si la protección está activa y qué bloquea.
**Entregable demostrable:** la pantalla principal muestra (a) si el servicio de accesibilidad está activo, (b) una tarjeta "YouTube Shorts" con su estado y (c) un botón que abre los Ajustes de accesibilidad. El estado se actualiza al volver de Ajustes, sin cerrar la app.
**Depende de:** Fase 0. No necesita la Fase 3, pero va después para tener primero el bloqueo, que es lo que vale.
**Escribe:** Claude.
**Decisiones:**
- [Firme] Vistas clásicas en XML y una sola Activity (`MainActivity`, la de la plantilla). No hace falta navegación entre pantallas.
- [Firme] Una tarjeta por bloqueo, y hoy hay solo una. No se usa `RecyclerView` (lista desplazable) hasta que haya varios bloqueos: con una tarjeta solo añade código.
- [Validar en Fase 4] El diseño visual se elige al empezar la fase: Claude propone 2 o 3 maquetas y el usuario escoge. → Cambia solo `activity_main.xml`, no la lógica.
- [Validar en Fase 4] La forma de saber si el servicio está activo (consultar la lista de servicios activos del sistema) se comprueba en el Moto g56 5G. → Si no es fiable, se busca otra señal antes de seguir.
**Tareas:** `app/src/main/res/layout/activity_main.xml`, `MainActivity.kt` (leer el estado en `onResume`, botón a Ajustes), `strings.xml`.
**Hecho cuando:** con el servicio activado, la pantalla dice "Activo". Lo apagas en Ajustes, vuelves y dice "Inactivo" sin reiniciar la app. El botón abre los Ajustes de accesibilidad.
**Verificación:** manual en el Moto g56 5G.
**Fuera de alcance:** pausa, contador de bloqueos, varias tarjetas que funcionen.
**Riesgos:** que el estado mostrado no coincida con el real → la verificación incluye apagar y encender el servicio.
**Qué debes entender:** el ciclo de vida de una Activity (`onCreate` frente a `onResume`) y por qué el estado se lee al volver a la pantalla; qué es un `Intent` y cómo abre una pantalla de otra app (Ajustes).
**Punto de revisión:** ¿la tarjeta deja sitio claro para un segundo bloqueo sin rehacer la pantalla?
**Notas:**
- (2026-11-29) Diseño elegido por el usuario: **maqueta A**. Arriba, un bloque de color (verde `#2E7D32` activo, rojo `#C62828` inactivo) con "● Protección ACTIVA/INACTIVA" y una línea de detalle. Debajo, una `MaterialCardView` "YouTube Shorts" con "Bloqueando" / "Sin protección". Abajo, el botón "Abrir ajustes de accesibilidad", siempre visible. La descripción de la maqueta decía que el botón solo aparecería con el servicio inactivo, pero se siguió el dibujo: siempre visible, porque también sirve para apagar el servicio.
- Raíz `LinearLayout` vertical en lugar del `ConstraintLayout` de la plantilla (son bloques apilados). Se mantiene `@id/main` por el listener de insets. Material ya estaba en el proyecto: no se añade ninguna librería.
- Detección: `AccessibilityManager.getEnabledAccessibilityServiceList(FEEDBACK_ALL_MASK)`, comparando el `ComponentName` (paquete + clase) con `ShortsBlockService`. Se lee en `onResume`. Descartadas: leer el texto de `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` (lo mismo, pero analizando el texto a mano) y una variable que pone el propio servicio (puede no coincidir con Ajustes).
- No hay pruebas JUnit nuevas: no hay ninguna regla propia, solo una consulta a Android. `assembleDebug` y `test` en verde.
- **Verificado por el usuario (2026-11-29):** "pruebas correctas". Verde con el servicio activo, el botón abre Ajustes, rojo y "Sin protección" al apagarlo y volver (sin cerrar la app), verde al encenderlo, y el bloqueo de Shorts sigue funcionando.
- No probado: si la pantalla se pone roja cuando es Android quien apaga el servicio por su cuenta (no solo el usuario). Se observa en la Fase 6.

---

## Fase 5: Pausa con fricción  [x] (2026-11-29)
**Objetivo:** poder pausar el bloqueo desde la app solo tras una espera, y que se reactive solo.
**Entregable demostrable:** en la tarjeta, un botón "Pausar 15 min". Al pulsarlo empieza una cuenta atrás de 10 s que se puede cancelar. Al terminar, la tarjeta dice "En pausa hasta HH:MM" y los Shorts se pueden ver. A los 15 min el bloqueo vuelve solo, también si se cerró la app. "Reanudar ahora" quita la pausa sin espera.
**Escribe:** Claude.
**Decisiones:**
- [Firme] La pausa se guarda como un solo dato: la hora de fin (`pausadoHasta`) en `SharedPreferences`, que es un almacén pequeño de clave y valor del propio teléfono. Alternativas descartadas: una base de datos (Room), que es excesiva para un número, y una alarma o `WorkManager` para reactivar, que no hace falta: el servicio compara la hora actual con `pausadoHasta` en cada evento.
- [Firme] La pregunta "¿está en pausa?" es una función pura con pruebas, igual que `esShorts()`.
- [Firme] Solo se pausa; no hay "desactivar para siempre" dentro de la app. Para eso están los Ajustes de Android, sin proteger, como se aceptó.
- [Firme] Reanudar antes de tiempo no tiene fricción: es la dirección segura.
- [Validar en Fase 6] 10 s de espera y 15 min de pausa bastan como fricción. → Si en el uso real se salta sin pensar, se alargan. Son dos constantes.
**Tareas:** función pura de pausa y sus pruebas JUnit; guardar y leer `pausadoHasta`; el servicio no bloquea si está en pausa; botones y cuenta atrás en `MainActivity`.
**Hecho cuando:** `.\gradlew.bat test` pasa con casos antes, justo en y después del fin de la pausa. En el teléfono se cumple la secuencia del entregable, incluido cerrar la app durante la pausa.
**Verificación:** automática (función pura) y manual en el Moto g56 5G.
**Fuera de alcance:** fricción en los Ajustes de Android, PIN, duraciones elegibles.
**Riesgos:** cambiar la hora del teléfono acorta o alarga la pausa → aceptado: es fricción, no seguridad.
**Qué debes entender:** por qué se guarda "hasta cuándo" en vez de "pausado sí o no": el reloj hace el trabajo y no hay un temporizador que pueda morir. Y cómo la Activity y el servicio se comunican a través de un dato guardado.
**Punto de revisión:** ¿la fricción frena de verdad? Se mide en la Fase 6.
**Notas:**
- (2026-11-29) Diseño aprobado por el usuario antes de escribir. Decisiones:
  - Reloj: `System.currentTimeMillis()` (hora de pared). Descartado `elapsedRealtime()`: vuelve a 0 al reiniciar y una pausa guardada con él podría durar días.
  - `Pausa.kt`: `estaEnPausa(ahoraMs, pausadoHastaMs) = ahoraMs < pausadoHastaMs` y las constantes (`DURACION_PAUSA_MS` 15 min, `ESPERA_PAUSA_MS` 10 s, nombre de prefs y clave). Archivo aparte de `DetectorShorts.kt`: otra pregunta.
  - Servicio: comprueba la pausa antes de buscar la señal; en pausa no pide nada a YouTube. Registra `pausa=true/false` solo al cambiar.
  - Activity: `CountDownTimer`; se cancela en `onStop` (salir de la app, apagar la pantalla o girarla). Si la pausa acaba con la app abierta, un `postDelayed` repinta la tarjeta. Sin servicio activo no hay botón de pausa. El bloque de arriba sigue verde en pausa (habla del servicio).
  - Un solo botón en la tarjeta: "Pausar 15 min" / "Cancelar" / "Reanudar ahora".
- Dejado fuera: rechazar una hora de fin a más de 15 min (protegería de atrasar el reloj; riesgo ya aceptado).
- **Verificar en el teléfono:** (1) Pausar → Cancelar: no hay pausa. (2) Pausar, salir durante la cuenta atrás y volver: no hay pausa. (3) Dejar terminar: "En pausa hasta HH:MM" y los Shorts se ven. (4) Cerrar la app y esperar 15 min: los Shorts se bloquean de nuevo. (5) Reanudar ahora: el bloqueo vuelve al instante. (6) Con la app abierta al acabar la pausa, la tarjeta vuelve a "Bloqueando" sola.
- **Verificado por el usuario (2026-11-29):** "todo funciona".

---

## Fase 6: Uso real  [ ]  (esqueleto: depende de Fase 5)
**Objetivo:** que funcione días seguidos y reemplace a AppBlock. · **Entregable demostrable:** una semana de uso con ShortsBlock como único bloqueador. · **Hecho cuando:** 7 días de uso normal, con reinicios incluidos, sin que el servicio se apague, sin salidas falsas anotadas y con cada pausa reactivada sola. Al cerrar la fase, el usuario decide si desinstala AppBlock.

---

## Después del MVP
- Aviso cuando la regla deja de detectar nada durante días (señal de que YouTube cambió su interfaz).
- Contador de Shorts bloqueados.
- Interfaz en Flutter sobre el servicio en Kotlin, si la app crece.
- Más detectores: bloquear una app completa, Reels de Instagram.
- Horarios o perfiles, solo cuando haya más de un bloqueo.
- Pantalla superpuesta con aviso al estilo AppBlock, en lugar de "atrás". (AppBlock muestra un aviso encima, activa "Cerrar" tras unos 2 s y vuelve al inicio; observado por el usuario el 2026-11-29.)
- Fricción también en los Ajustes de Android (vigilar esa pantalla con el servicio). Hoy descartada: compleja y frágil según el fabricante.

## Preguntas abiertas
| Pregunta | Supuesto mientras tanto | Cuándo se resuelve |
|---|---|---|
| ¿Cómo se desbloquea el ajuste restringido en Android 16 en Motorola? | Menú ⋮ en la información de la app | Resuelta (2026-11-29): con la app instalada por `installDebug` no salió el aviso; solo el diálogo normal de "control total" |
| ¿Estado de la verificación de desarrolladores en el país del usuario? | No afecta a la instalación por ADB | Resuelta (2026-11-15): no afecta; ver Notas de la Fase 0 |
| ¿Con el filtro `packageNames` llegan eventos de otras apps? (S2) | No llegan | Resuelta (2026-11-29): no llegan; ver Notas de la Fase 0 |
| ¿Señal única o compuesta? | Única | Resuelta (2026-11-29): única, `reel_recycler`; ver registro (Fase 1) |
| ¿Cómo se sabe de forma fiable si el servicio está activo? | Consultando la lista de servicios activos del sistema | Resuelta (2026-11-29): `getEnabledAccessibilityServiceList` refleja el apagado manual; el apagado por el sistema se observa en la Fase 6 |
| ¿Bastan 10 s de espera y 15 min de pausa? | Sí | Fase 6 |

## Registro de decisiones
| Fecha | Fase | Decisión | Alternativa descartada | Motivo |
|---|---|---|---|---|
| 2026-11-15 | — | AccessibilityService + BACK | VPN/DNS, estadísticas de uso, cliente modificado | Es la única vía general que distingue la pantalla de Shorts |
| 2026-11-15 | — | Kotlin nativo | Flutter, .NET MAUI | El núcleo es código nativo; otro lenguaje solo añade un puente |
| 2026-11-15 | — | Salir del reproductor; las filas del inicio siguen visibles | Overlay que tape los Shorts | Más simple y menos frágil; aceptado por el usuario |
| 2026-11-15 | — | Claude escribe todo el código; el usuario verifica en el teléfono | Usuario escribe guiado por Claude | Decisión del usuario; el aprendizaje va por las explicaciones de diseño |
| 2026-11-15 | 0 | Configuración del servicio en `accessibility_service_config.xml` | `setServiceInfo(...)` en `onServiceConnected()` | `canRetrieveWindowContent` solo se puede declarar en XML; así la configuración está en un solo sitio |
| 2026-11-15 | 0 | Sin filtro de paquete en el código; el paquete se escribe en cada línea del log | `if (event.packageName != ...) return` | Filtrar en código taparía el resultado de S2. Se revisa cuando S2 quede confirmado |
| 2026-11-15 | 0 | Cada línea del log lleva tipo de evento, paquete, clase e identificador de la vista de origen (`flagReportViewIds`); nunca `event.text` ni `contentDescription` | Solo tipo y paquete | Comprueba ya si se pueden leer identificadores, que es lo que necesita la Fase 1, sin registrar texto de la pantalla |
| 2026-11-15 | 0 | `notificationTimeout="100"` | `0` (todos los eventos) | `typeWindowContentChanged` se dispara muchas veces por segundo; con 100 ms el log es legible. Coste: se pierden eventos intermedios |
| 2026-11-15 | 0 | `android:exported="true"` con el permiso `android.permission.BIND_ACCESSIBILITY_SERVICE` | `android:exported="false"` | El sistema se conecta desde otro proceso y el permiso limita la conexión al sistema. No se probó si `false` también funciona |
| 2026-11-29 | — | ShortsBlock reemplaza a AppBlock, con interfaz visible | Seguir con AppBlock y pagar Premium | Ahorro de la suscripción y aprendizaje; decisión del usuario |
| 2026-11-29 | — | Fricción solo dentro de la app (espera + pausa que se reactiva sola) | Vigilar y bloquear los Ajustes de Android, como el Strict Mode de AppBlock | Mucho más simple; el usuario acepta que apagar el servicio en Ajustes quede sin proteger |
| 2026-11-29 | — | Crecer añadiendo detectores puros; sin perfiles ni horarios todavía | Diseñar ya un sistema de reglas general | Hoy hay un solo bloqueo; el sistema general costaría tiempo sin evitar ningún coste concreto |
| 2026-11-29 | 0 | Se mantiene sin filtro de paquete en el código | Añadir `if (event.packageName != ...) return` | S2 confirmado: el filtro del XML basta. Revisar si alguna vez aparece otro paquete en el log |
| 2026-11-29 | 1 | Volcar el árbol con cualquier evento, como mucho cada 2 s y solo si cambió | Solo con `STATE_CHANGED`; con cada evento | YouTube es una sola Activity y puede no emitir `STATE_CHANGED` al entrar a un Short; con cada evento, la barra de progreso llenaría el búfer de 256 KiB. Coste: una pantalla vista menos de 2 s puede no quedar registrada |
| 2026-11-29 | 1 | Imprimir solo vistas con identificador (clase + id) y contar las demás | Imprimir todas las vistas | Las vistas sin id no sirven como señal y multiplican el volumen; la estructura completa se ve con `uiautomator dump` |
| 2026-11-29 | 1 | Señal única: `reel_recycler` en el árbol de la ventana activa | `reel_time_bar`; combinación de varios `reel_*`; clases | `reel_recycler`: 9/9 Shorts, 0/26 otras pantallas. `reel_time_bar` dio un falso positivo en el inicio; las clases están ofuscadas |
| 2026-11-29 | 1 | Supuesto "`STATE_CHANGED` basta para detectar la entrada": se mantiene como [Validar en Fase 3] | Procesar ya `CONTENT_CHANGED` | Llegó en 6/6 entradas observadas, pero no se midió si en ese instante el árbol ya tiene `reel_recycler` |
| 2026-11-29 | 1 | No registrar `isVisibleToUser` en el volcado | Añadirlo para explicar `reel_time_bar` | La regla ya no usa `reel_time_bar` y `reel_recycler` no dio falsos positivos; no evitaba ningún coste |
| 2026-11-29 | 2 | `esShorts(idsDeVista: Collection<String>)`, función de nivel superior que compara el id completo exacto | `object DetectorShorts`; comparar por sufijo o por "contiene `reel`" | Sin estado, un objeto no aporta nada; una comparación más laxa acepta `reel_time_bar` (falso positivo real) |
| 2026-11-29 | 2 | Quitar el volcado del árbol y el límite de 2 s; registrar solo `esShorts=…` cuando cambia | Mantener el volcado o pasarlo a modo depuración | Menos datos de pantalla en el log y detección sin retraso para la Fase 3. Coste: para reinvestigar la señal hay que reponer el volcado o usar `uiautomator dump`; el recorrido en cada evento no está medido |
| 2026-11-29 | 3 | Decidir con cualquier evento; el supuesto "`STATE_CHANGED` basta" deja de afectar | Bloquear solo con `STATE_CHANGED` | El scroll entre Shorts solo genera `CONTENT_CHANGED`; `notificationTimeout="100"` ya limita la frecuencia |
| 2026-11-29 | 3 | Anti-bucle con espera mínima (`ESPERA_MS`) dentro del servicio | Función pura con pruebas; pulsar solo al pasar de false a true | Decisión del usuario: pocas líneas, verificable en el teléfono. Pulsar solo en el cambio no reintenta si "atrás" falla |
| 2026-11-29 | 3 | No tratar la hoja inferior sobre un Short | Buscar una señal nueva con más capturas | Caso raro (el bloqueo normalmente ya actuó al entrar); más trabajo y más fragilidad. Decisión del usuario |
| 2026-11-29 | 3 | Buscar el id con `findAccessibilityNodeInfosByViewId(ID_SENAL)` y pasar los ids encontrados a `esShorts()`, que no cambia | Recorrer el árbol con un límite de frecuencia | Medida 2: 33 % de recorridos > 50 ms (media ~48 ms, máximo 749 ms); un límite reduce cuántos recorridos hay, no lo que tarda cada uno. Coste: si la regla necesita varios ids, el servicio tendrá que buscar cada uno. Aprobado por el usuario |
| 2026-11-29 | 3 | Límite de frecuencia en el código: como mucho una búsqueda cada 200 ms | Subir `notificationTimeout` en el XML; no limitar | Criterio fijado (≤ 5 % de lentos → límite). En el código, el primer evento se procesa al momento. Coste: hasta 200 ms de retraso en la detección |
| 2026-11-29 | 3 | Aceptar ~5 % de búsquedas > 50 ms (medidas: 4,9 %, 8 % en 200, 5,7 % en 700) y no optimizar más | Seguir optimizando | El usuario no nota ningún coste: la salida es más rápida y la carga queda en ≤ ~12 % del tiempo del servicio (cota calculada). Optimizar más no evita ningún coste concreto hoy. La batería se mide en la Fase 6. Decisión del usuario |
| 2026-11-29 | 3 | Supuesto resuelto: `ESPERA_MS = 1000` basta | Subir a 2000 ms | Un solo `atras` por salida en todas las pruebas; no hubo doble "atrás" |
| 2026-11-29 | 4 | Maqueta A: bloque de estado de color arriba, tarjeta por bloqueo y botón a Ajustes siempre visible abajo | Maqueta B (estilo AppBlock); C (todo en la tarjeta); botón solo con el servicio inactivo | Elección del usuario. El botón siempre visible también sirve para apagar el servicio; C obligaría a sacar el estado fuera al haber un segundo bloqueo |
| 2026-11-29 | 4 | Raíz `LinearLayout` vertical | `ConstraintLayout` de la plantilla | Son bloques apilados; más fácil de leer. Se mantiene `@id/main` por los insets |
| 2026-11-29 | 4 | Estado del servicio con `AccessibilityManager.getEnabledAccessibilityServiceList`, comparando `ComponentName`, leído en `onResume` | Leer el texto de `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`; una variable que pone el propio servicio | Lo mismo que Ajustes, sin analizar texto a mano; la variable puede no coincidir con Ajustes |
| 2026-11-29 | 4 | Supuesto resuelto: la lista de servicios activados es fiable para el apagado manual | Buscar otra señal | Verificado en el Moto g56 5G (apagar y encender en Ajustes y volver) |
| 2026-11-29 | 5 | `pausadoHasta` con `System.currentTimeMillis()` (hora de pared) | `SystemClock.elapsedRealtime()` | Vuelve a 0 al reiniciar: una pausa guardada con él podría durar días. Coste: cambiar la hora del teléfono mueve la pausa (aceptado) |
| 2026-11-29 | 5 | `estaEnPausa()` pura en `Pausa.kt`; el servicio la consulta antes de buscar la señal | Meterla en `DetectorShorts.kt`; comprobarla después de buscar | Cada archivo responde una pregunta; en pausa no se pide nada a YouTube |
| 2026-11-29 | 5 | Cuenta atrás con `CountDownTimer`, cancelada en `onStop`; un solo botón por estado en la tarjeta | Cancelar en `onPause`; dejarla seguir en segundo plano | Salir de la app no debe completar la pausa; `onPause` la cancelaría con interrupciones leves. Verificado por el usuario |
| 2026-11-29 | 5 | Repintar la tarjeta con `postDelayed` al fin de la pausa; sin botón de pausa con el servicio inactivo | Repintar solo en `onResume` | La pantalla no debe decir "En pausa" cuando el bloqueo ya volvió |
| 2026-11-15 | 0 | `coreKtx` en `1.17.0` | Subir AGP a 9.1+ y `compileSdk` a 37 | La `1.19.1` de la plantilla no compila con AGP `9.0.1` y `compileSdk` 36.1; bajar una línea no exige actualizar Android Studio ni descargar otro SDK |

## Riesgos globales
- **YouTube cambia su interfaz** → la regla vive en `DetectorShorts.kt`, con pruebas basadas en capturas reales. Para arreglarla, se captura otra vez con `uiautomator dump` (el volcado del servicio se quitó en la Fase 2).
- **Privacidad** → filtro por paquete, no guardar nada, registrar solo identificadores y clases.
- **El sistema apaga el servicio** → pasó dos veces (2026-11-29, una justo después de `installDebug`; causa desconocida). En las instalaciones siguientes de ese día no se repitió. Se mide en la Fase 6; si se repite, se excluye la app de la optimización de batería.
- **Saltárselo uno mismo** → aceptado: el objetivo es la fricción. Dentro de la app la pone la Fase 5; desde los Ajustes de Android no hay fricción (decisión del 2026-11-29).
- **Otro servicio de accesibilidad activo en el teléfono** → AppBlock (`cz.mobilesoft.appblock`). Su servicio de accesibilidad se desactivó para las pruebas de la Fase 3 y debe seguir apagado. ShortsBlock lo reemplaza; desinstalarlo se decide al cerrar la Fase 6.
