# Emu Joset3814 — Android (una sola APK)

Este proyecto genera **una APK Android** llamada `Emu Joset3814`. No hay versión para PC en este ZIP.

## Qué pretende hacer la APK

- **Importar EXE:** copia el archivo a la biblioteca y, cuando ya existe un contenedor Wine, crea un acceso directo y abre el motor integrado.
- **Importar APK:** abre el instalador oficial de Android para que el usuario confirme la instalación. Android no ejecuta APK dentro de Wine: las instala como aplicaciones Android normales.
- **Importar ZIP:** extrae de forma segura archivos `.exe` y `.apk` a la biblioteca para que se puedan seleccionar después.
- **Exportar/compartir:** comparte el archivo original sin convertirlo.
- **Perfiles:** Ligero (4 GB), Intermedio (8 GB) y Potente (16 GB). Se guardan en los contenedores como presets Box86/Box64 `STABILITY`, `INTERMEDIATE` y `PERFORMANCE`.
- **Controles:** acceso al editor de controles que ya forma parte del motor; desde ahí se editan los botones táctiles del juego.

## Importante sobre compatibilidad

No existe una forma de ejecutar *todos* los EXE en Android. Wine + Box86/Box64 ejecuta muchos programas Windows x86/x64, pero el resultado depende de CPU, GPU/Vulkan, arquitectura, DirectX, controladores y del propio programa. Los EXE desconocidos pueden contener malware: impórtalos solo desde fuentes confiables.

Una APK seleccionada se instala mediante el instalador de Android y requiere que el usuario autorice esta app como origen de instalación. Después de instalarla, se abre desde Android como cualquier otra aplicación.

## Cómo generar la APK (sin Android Studio en tu PC)

1. Crea un repositorio GitHub vacío.
2. Sube **todo el contenido de este ZIP** a la raíz del repositorio (incluida `.github`).
3. En GitHub abre **Actions** y ejecuta `Build Emu Joset3814 Android`.
4. Descarga el artefacto `EmuJoset3814-APK` al terminar el trabajo.

GitHub Actions descarga el código abierto del motor y sus submódulos, añade la pantalla de Emu Joset3814 y ejecuta Gradle `assembleDebug` sobre el módulo Android `:app`. Después publica el archivo APK generado como artefacto `EmuJoset3814-APK`. El PC de 3 GB no compila ni ejecuta el motor. El resultado es una APK de depuración ARM64, no una imagen o maqueta. La compilación aún debe ejecutarse en GitHub para confirmar que pasa.

## Primer inicio

La primera vez hay que abrir **Preparar motor** y dejar que el motor instale su sistema de archivos interno. Después crea al menos un contenedor desde la pantalla del motor. Desde Emu Joset3814 podrás importar un EXE y lanzarlo directamente en ese contenedor.

## Requisitos orientativos

- Android 9 o posterior recomendado para el motor upstream.
- ARM64; GPU y Vulkan compatibles son importantes.
- Espacio libre suficiente para el sistema de archivos del motor y los juegos. El ZIP del proyecto es pequeño porque el motor se descarga durante la compilación; la APK y sus datos serán mucho mayores.

## Licencias y atribución

El motor se basa en el proyecto abierto Winlator de brunodev85, publicado bajo LGPL-2.1, y en sus componentes de terceros. Este proyecto conserva esa licencia y añade una interfaz/branding propio. Consulta `THIRD_PARTY_NOTICES.md` y los archivos de licencia que se descargan en la compilación.
