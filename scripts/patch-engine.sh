#!/usr/bin/env bash
set -euo pipefail

ENGINE_DIR="${1:-engine}"
PROJECT_DIR="$ENGINE_DIR/app"
MODULE_DIR="$PROJECT_DIR/app"
MANIFEST="$MODULE_DIR/src/main/AndroidManifest.xml"
JAVA_DIR="$MODULE_DIR/src/main/java/com/winlator"
RES_XML="$MODULE_DIR/src/main/res/xml"

if [[ ! -f "$MANIFEST" || ! -f "$PROJECT_DIR/gradlew" ]]; then
  echo "No se encontró el módulo Android del motor en $MODULE_DIR o el Gradle Wrapper en $PROJECT_DIR" >&2
  exit 2
fi
mkdir -p "$JAVA_DIR" "$RES_XML"
cp overlay/java/com/winlator/JosetHomeActivity.java "$JAVA_DIR/"
cp overlay/java/com/winlator/InstallResultReceiver.java "$JAVA_DIR/"
cp overlay/res/xml/joset_file_paths.xml "$RES_XML/"

# Retira el filtro MAIN/LAUNCHER del MainActivity original; la nueva pantalla pasa a ser el inicio.
perl -0pi -e '
  s{(<activity\b[^>]*android:name="(?:\.|com\.winlator\.)?MainActivity"[^>]*>)(.*?)(</activity>)}{
    my ($open,$body,$close)=($1,$2,$3);
    $body =~ s{<intent-filter\b[^>]*>.*?android\.intent\.action\.MAIN.*?android\.intent\.category\.LAUNCHER.*?</intent-filter>}{}s;
    $body =~ s{<intent-filter\b[^>]*>.*?android\.intent\.category\.LAUNCHER.*?android\.intent\.action\.MAIN.*?</intent-filter>}{}s;
    $open.$body.$close;
  }gse;
' "$MANIFEST"

# Reutiliza el FileProvider que ya declara el motor y añade nuestro directorio
# como autoridad adicional. Evita registrar dos providers de la misma clase.
perl -0pi -e 's#android:authorities="com\.winlator\.FileProvider"#android:authorities="com.winlator.FileProvider;com.winlator.josetfiles"#; s#android:resource="\@xml/file_paths"#android:resource="\@xml/joset_file_paths"#' "$MANIFEST"

# Añade el permiso antes de <application> y registra la pantalla inicial/receptor.
perl -0pi -e 's#<application#<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />\n    <application#s' "$MANIFEST"
perl -0pi -e 's#</application>#\n        <activity android:name="com.winlator.JosetHomeActivity" android:exported="true" android:label="Emu Joset3814" android:screenOrientation="unspecified">\n            <intent-filter>\n                <action android:name="android.intent.action.MAIN" />\n                <category android:name="android.intent.category.LAUNCHER" />\n            </intent-filter>\n        </activity>\n        <receiver android:name="com.winlator.InstallResultReceiver" android:exported="false" />\n    </application>#s' "$MANIFEST"

# Da nombre propio al icono original del motor si app_name está definido como recurso.
find "$MODULE_DIR/src/main/res/values" -name '*.xml' -type f -print0 | xargs -0 sed -i 's#<string name="app_name">[^<]*</string>#<string name="app_name">Emu Joset3814</string>#g' || true

echo "Interfaz Emu Joset3814 integrada en $MODULE_DIR"
