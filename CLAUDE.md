# ShortsBlock

App Android (Kotlin) que saca al usuario del reproductor de Shorts de YouTube con un `AccessibilityService`. Uso personal; se instala por USB, no va a la Play Store.

## Al empezar cada sesión
1. Lee la sección "Estado actual" de `PLAN.md` y la fase en curso. No leas el plan entero si no hace falta.
2. Confirma en una línea qué fase y qué tarea vas a hacer.

## Modo de trabajo en este proyecto
Excepción a la regla "sugiere, no escribas" del `CLAUDE.md` global: **aquí Claude escribe todo el código**, pero solo dentro del alcance de la fase en curso de `PLAN.md`.

En cada fase:
1. **Antes de escribir:** explica brevemente las decisiones de diseño de la fase: qué se decide, qué alternativas había y por qué se elige esta. Usa el modo plan si la fase toca más de un archivo.
2. **Escribe** solo lo que pide la fase.
3. **Comprueba** que compila (`.\gradlew.bat assembleDebug`) y, desde la Fase 2, que las pruebas pasan.
4. **Indica qué debe verificar el usuario en el teléfono.** Hasta que lo confirme, la fase queda `[h]`, no `[x]`.
5. **Informe final:** qué se hizo, el punto "Qué debes entender" de la fase explicado para un principiante, y qué función de Claude Code se usó o convendría usar y por qué.
6. **Actualiza `PLAN.md`:** estado, Notas y, al cerrar la fase, el Registro de decisiones.

Si hace falta una decisión de arquitectura nueva o salir del alcance de la fase, detente y pregunta.
Sin commit ni push salvo que el usuario lo pida.

## Comandos (PowerShell, desde la raíz)
Preparar la ventana de PowerShell (una vez por ventana):
- Antes de `.\gradlew.bat`: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"`. Con esto compila (comprobado el 2026-11-15); no se probó sin ello.
- `adb` no está en el `PATH`. Está en `$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe`. Para usarlo como `adb` en la ventana: `$env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools"`. `installDebug` no lo necesita: encuentra `adb` por `local.properties`.

- Compilar: `.\gradlew.bat assembleDebug`
- Pruebas: `.\gradlew.bat test`
- Instalar en el teléfono: `.\gradlew.bat installDebug`
- Ver el log: `adb logcat -s ShortsBlock`
- Ids de la pantalla actual (desde Git Bash; en PowerShell las comillas fallan). Filtra en el teléfono y borra el XML, que contiene texto de la pantalla:
  `adb shell 'uiautomator dump /sdcard/v.xml >/dev/null; grep -o "resource-id=\"[^\"]*\"" /sdcard/v.xml | sort -u; rm -f /sdcard/v.xml'`
  Con un video reproduciéndose puede fallar con `could not get idle state`: reintentar.

## Reglas del código
- El servicio solo escucha `com.google.android.youtube` (en la configuración XML y, si hace falta, en el código).
- **Privacidad:** no guardar ni enviar datos de uso ni contenido de la pantalla. Solo se guarda en el teléfono la configuración propia de la app (p. ej. `pausadoHasta`). En los logs, solo identificadores de vista y clases, nunca texto de la pantalla.
- La regla de detección vive solo en `DetectorShorts.kt` como función pura (sin tipos de Android) y tiene pruebas con datos reales. El servicio solo pide a YouTube las vistas con `ID_SENAL` (`findAccessibilityNodeInfosByViewId`): si la regla pasa a usar otros ids, el servicio también tiene que buscarlos, o `esShorts()` nunca los recibirá (y las pruebas pasarían igual). No volver a recorrer el árbol nodo a nodo: el 33 % de los recorridos pasaba de 50 ms (Fase 3).
- Kotlin con vistas clásicas (sin Compose). Nada de librerías nuevas sin justificarlas.
- **Versiones:** no subir `coreKtx` por encima de `1.17.0` en `gradle/libs.versions.toml` sin subir antes AGP (hoy `9.0.1`) y el `compileSdk` (hoy 36.1). La `1.19.1` exige AGP 9.1.0 o superior y `compileSdk` 37, y rompe la compilación. No aceptar la actualización que sugiera Android Studio.

## Ahorro de tokens
- No leas `build/`, `.gradle/`, `.idea/` ni logs completos: pide o filtra solo el fragmento relevante.
- Lee solo los archivos que la fase toca.

## Teléfono de pruebas
Moto g56 5G, Android 16.
- **Ajustes restringidos:** con la app instalada desde el PC no sale el aviso de "ajuste restringido" (2026-11-29). Al activar el servicio solo sale el diálogo normal de "control total del dispositivo": pulsar Permitir.
- **El servicio puede aparecer apagado** (pasó dos veces el 2026-11-29, la segunda justo después de `installDebug`). Tras instalar, y si el log de `ShortsBlock` sale vacío, comprobar primero Ajustes → Accesibilidad.
- **Optimización de batería:** puede apagar el servicio. No se ha medido; toca en la Fase 6.
- **Conexión:** la depuración por Wi-Fi se corta sola. Para sesiones de log, usar cable USB. Si `adb devices` sale vacío, el teléfono se desconectó.
- **Logcat:** el búfer del teléfono es de 256 KiB y se sobrescribe rápido. El log se lee mientras se usa YouTube, no después.
- **AppBlock** (`cz.mobilesoft.appblock`) está instalado y activo como otro servicio de accesibilidad. ShortsBlock lo reemplaza; desactivar su servicio de accesibilidad durante las pruebas.
