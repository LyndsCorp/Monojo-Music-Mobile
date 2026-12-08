# Monojo Music para Android

Reproductor de música **offline**, nativo y configurable para Android. Proyecto en Kotlin, con licencia GNU GPL versión 3 (GPL-3).

## Qué incluye

- Importación múltiple de canciones mediante el selector de documentos de Android.
- Cada archivo importado se copia al almacenamiento privado de la aplicación (`files/audio/`). No depende de la ubicación original ni necesita permiso para leer toda la biblioteca multimedia.
- Biblioteca local con búsqueda por título, artista y álbum, orden por recientes/título/artista y eliminación de canciones.
- Playlists persistentes: crear, renombrar, eliminar y añadir/quitar canciones.
- Reproductor expandible, mini reproductor fijo, barra de progreso, anterior/siguiente, aleatorio y repetición (desactivada/toda/una). La X del mini reproductor detiene la reproducción y vacía la cola.
- Reproducción en segundo plano desde un `MediaSessionService`, con notificación multimedia y controles de pantalla bloqueada/auriculares compatibles con Android.
- Gestión de foco de audio. Media3 pausa cuando el audio pasa de auriculares a altavoz y el servicio observa cambios en los dispositivos de salida; esta segunda pausa puede desactivarse en Ajustes.
- Velocidad de reproducción ajustable (0,5×–2×), tema claro/oscuro/sistema y varios colores de acento.
- Sin anuncios, cuenta, conexión a Internet, analítica ni servicios externos.

## Icono de la aplicación

El archivo fuente del icono se coloca en `app/icon.png`. Gradle genera los recursos de launcher a partir de ese archivo. El mismo logo se utiliza en la notificación multimedia (carátula y pequeño icono monocromático). El fondo del icono de Android es blanco (`#FFFFFF`); el color amarillo Monojo Music (`#F7D819`) se mantiene como acento predeterminado dentro de la interfaz.

## Tecnología de audio

No se usa FFmpeg ni Python. La reproducción usa **AndroidX Media3 / ExoPlayer** y el audio se decodifica con los extractores y decodificadores disponibles en Android. Los metadatos se leen con `MediaMetadataRetriever`, API incluida en Android.

Los formatos reconocidos dependen de la versión de Android y de los códecs del dispositivo. MP3, M4A/AAC, WAV, FLAC, OGG/Opus y AMR son formatos habituales, pero un contenedor o códec concreto puede no estar disponible en todos los móviles.

## Requisitos para compilar

- Linux x86-64.
- JDK 17 o superior (JDK 21 también sirve).
- Android SDK con `platforms;android-36`, `build-tools;36.0.0` y `platform-tools`.
- Gradle 8.13. No hace falta Android Studio.
- Conexión a Internet la primera vez para descargar Gradle y las dependencias Maven. La aplicación compilada funciona sin Internet.

El proyecto usa Android Gradle Plugin 8.13.2, Gradle 8.13, Kotlin 2.2.21, Compose BOM 2025.11.00 y Media3 1.11.1.

## Preparar el SDK

Define `ANDROID_HOME` como la carpeta raíz del SDK (la carpeta que contiene `cmdline-tools/`, `platforms/` y `build-tools/`). Ajusta la primera línea a tu ruta real:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/cmdline-tools/bin:$ANDROID_HOME/platform-tools:$PATH"

sdkmanager --sdk_root="$ANDROID_HOME" \
  "platforms;android-36" \
  "build-tools;36.0.0" \
  "platform-tools"
sdkmanager --licenses
```

Si tus herramientas están dentro de `cmdline-tools/latest/bin/` en vez de `cmdline-tools/bin/`, cambia esa parte del `PATH`.

## Instalar Gradle 8.13 en Linux

El SDK de Android no incluye Gradle. Si aún no tienes Gradle 8.13, puedes instalar la distribución oficial así:

```bash
cd /tmp
wget https://services.gradle.org/distributions/gradle-8.13-bin.zip
sudo mkdir -p /opt/gradle
sudo unzip -q gradle-8.13-bin.zip -d /opt/gradle
sudo ln -sfn /opt/gradle/gradle-8.13 /opt/gradle/current
```

Añade Gradle al `PATH` de la terminal actual:

```bash
export PATH="/opt/gradle/current/bin:$PATH"
gradle --version
```

No se incluye `gradle-wrapper.jar` en este paquete. Una vez instalado Gradle 8.13, genera el wrapper oficial dentro del proyecto para no tener que volver a invocar el Gradle del sistema:

```bash
cd /ruta/a/MonojoMusic-Android
gradle wrapper --gradle-version 8.13 --distribution-type bin
```

## Compilar e instalar

Desde la carpeta del proyecto:

```bash
./gradlew assembleDebug
```

El APK de depuración se genera en:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Con el móvil conectado y la depuración USB activada:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

También puedes copiar ese APK al móvil e instalarlo manualmente. Para generar una versión de distribución firmada tendrás que configurar tu propia clave de firma de Android; no se incluye ninguna clave privada en el repositorio.

## Estructura

```text
app/src/main/java/com/lyndscorp/monojomusic/
├── MainActivity.kt                 # Interfaz Compose y conexión al reproductor
├── data/
│   ├── MusicDatabase.kt            # SQLite: canciones y playlists
│   └── MusicRepository.kt          # Importación, copia y metadatos
├── model/
│   └── Track.kt                    # Modelos de biblioteca
└── playback/
    └── PlaybackService.kt          # ExoPlayer + MediaSession en segundo plano
```

## Privacidad y almacenamiento

Los archivos importados se guardan bajo el directorio privado de la aplicación. Android los elimina al desinstalar la app o borrar sus datos. El selector de documentos solo concede acceso a los archivos que el usuario elige; Monojo Music copia su contenido y no conserva permisos sobre las ubicaciones originales.

## Licencia

GNU General Public License, versión 3 (GPL-3). Consulta [`LICENSE`](LICENSE).
