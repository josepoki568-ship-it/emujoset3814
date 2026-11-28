package com.winlator;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Home sencilla para Emu Joset3814. El motor Windows está integrado en el mismo APK. */
public class JosetHomeActivity extends Activity {
    private static final int REQ_PICK_FILE = 7101;
    private static final int REQ_UNKNOWN_SOURCE = 7102;
    private static final String PREFS = "joset3814";
    private static final String KEY_PROFILE = "profile";
    private static final String PROFILE_LITE = "LIGERO";
    private static final String PROFILE_MID = "INTERMEDIO";
    private static final String PROFILE_FAST = "POTENTE";

    private LinearLayout root;
    private LinearLayout library;
    private TextView status;
    private String pendingAction = "import";
    private File pendingInstall;
    private File libraryDir;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        libraryDir = new File(getFilesDir(), "EmuJoset3814/library");
        if (!libraryDir.exists()) libraryDir.mkdirs();
        buildUi();
        refreshLibrary();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(28));
        root.setBackgroundColor(Color.rgb(8, 13, 27));
        scroll.addView(root);
        setContentView(scroll);

        TextView title = text("EMU JOSET3814", 29, Color.rgb(72, 190, 255), true);
        title.setGravity(Gravity.CENTER);
        root.addView(title, params(-1, -2));
        TextView subtitle = text("EXE de Windows  •  APK de Android", 13, Color.LTGRAY, false);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle, params(-1, -2));

        status = text("Listo para importar aplicaciones", 13, Color.rgb(150, 205, 255), false);
        status.setPadding(dp(12), dp(10), dp(12), dp(10));
        status.setBackground(card(Color.rgb(18, 34, 60), Color.rgb(39, 106, 176)));
        addGap(14);
        root.addView(status, params(-1, -2));

        addSection("PERFIL DEL TELÉFONO");
        LinearLayout modes = new LinearLayout(this);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        modes.setGravity(Gravity.CENTER);
        addMode(modes, "4 GB\nLIGERO", PROFILE_LITE);
        addMode(modes, "8 GB\nINTERMEDIO", PROFILE_MID);
        addMode(modes, "16 GB\nPOTENTE", PROFILE_FAST);
        root.addView(modes, params(-1, dp(78)));
        addGap(5);
        Button auto = button("DETECTAR RAM AUTOMÁTICAMENTE", Color.rgb(29, 74, 126));
        auto.setOnClickListener(v -> {
            long ramGb = getRamGb();
            String profile = ramGb <= 6 ? PROFILE_LITE : (ramGb <= 12 ? PROFILE_MID : PROFILE_FAST);
            setProfile(profile);
            Toast.makeText(this, "Perfil sugerido: " + profile + " (" + ramGb + " GB)", Toast.LENGTH_LONG).show();
        });
        root.addView(auto, params(-1, dp(44)));

        addSection("APLICACIONES");
        Button importAll = button("＋  IMPORTAR EXE / APK / ZIP", Color.rgb(0, 112, 221));
        importAll.setOnClickListener(v -> pickFile("import"));
        root.addView(importAll, params(-1, dp(54)));
        addGap(8);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button prepare = button("PREPARAR MOTOR", Color.rgb(26, 111, 87));
        prepare.setOnClickListener(v -> openEngineHome());
        Button controls = button("CONTROLES", Color.rgb(80, 55, 145));
        controls.setOnClickListener(v -> openControlsEditor());
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, dp(48), 1);
        half.setMargins(dp(3), 0, dp(3), 0);
        actions.addView(prepare, half);
        actions.addView(controls, half);
        root.addView(actions, params(-1, dp(50)));

        TextView controlsNote = text("Controles: abre el editor integrado para crear, mover, reasignar o quitar botones táctiles. El perfil seleccionado se aplica al próximo inicio del EXE.", 12, Color.LTGRAY, false);
        controlsNote.setPadding(dp(5), dp(7), dp(5), dp(7));
        root.addView(controlsNote, params(-1, -2));

        addSection("MI BIBLIOTECA");
        library = new LinearLayout(this);
        library.setOrientation(LinearLayout.VERTICAL);
        library.setPadding(dp(10), dp(8), dp(10), dp(8));
        library.setBackground(card(Color.rgb(15, 24, 43), Color.rgb(38, 72, 113)));
        root.addView(library, params(-1, -2));

        TextView footer = text("Gratis • Android solamente • No todos los EXE son compatibles", 11, Color.GRAY, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(16), 0, 0);
        root.addView(footer, params(-1, -2));
    }

    private void addMode(LinearLayout row, String label, String value) {
        Button b = button(label, Color.rgb(23, 48, 80));
        b.setTextSize(11);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(72), 1);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        row.addView(b, lp);
        b.setOnClickListener(v -> setProfile(value));
    }

    private void setProfile(String profile) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_PROFILE, profile).apply();
        String preset = presetFor(profile);
        int updated = applyPresetToContainers(preset);
        status.setText("Perfil " + profile + " activo. Contenedores actualizados: " + updated);
    }

    private String presetFor(String p) {
        if (PROFILE_LITE.equals(p)) return "STABILITY";
        if (PROFILE_FAST.equals(p)) return "PERFORMANCE";
        return "INTERMEDIATE";
    }

    private int applyPresetToContainers(String preset) {
        File home = new File(new File(getFilesDir(), "imagefs"), "home");
        File[] dirs = home.listFiles();
        int count = 0;
        if (dirs == null) return 0;
        for (File dir : dirs) {
            if (!dir.isDirectory() || !dir.getName().matches("xuser-[0-9]+")) continue;
            File config = new File(dir, ".container");
            if (!config.isFile()) continue;
            try {
                String raw = readText(config);
                JSONObject obj = new JSONObject(raw);
                obj.put("box64Preset", preset);
                obj.put("box86Preset", preset);
                try (FileWriter writer = new FileWriter(config, false)) { writer.write(obj.toString(2)); }
                count++;
            } catch (Exception e) {
                // Do not damage an unrecognised container config.
            }
        }
        return count;
    }

    private void pickFile(String action) {
        pendingAction = action;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/octet-stream", "application/vnd.android.package-archive", "application/zip", "application/x-msdownload"
        });
        startActivityForResult(intent, REQ_PICK_FILE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_FILE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try { getContentResolver().takePersistableUriPermission(uri, data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION)); } catch (Exception ignored) { }
            importUri(uri);
        } else if (requestCode == REQ_UNKNOWN_SOURCE) {
            if (pendingInstall != null && Build.VERSION.SDK_INT >= 26 && getPackageManager().canRequestPackageInstalls()) {
                installApk(pendingInstall);
            } else {
                toast("Autoriza la instalación de APK para continuar.");
            }
        }
    }

    private void importUri(Uri uri) {
        String name = queryName(uri);
        String lower = name.toLowerCase(Locale.ROOT);
        try {
            if (lower.endsWith(".zip")) {
                File zipFolder = new File(libraryDir, safeName(name.replaceAll("(?i)\\.zip$", "")));
                if (!zipFolder.exists()) zipFolder.mkdirs();
                int extracted = extractZip(uri, zipFolder);
                status.setText("ZIP importado: " + extracted + " archivos extraídos");
                refreshLibrary();
                return;
            }
            File target = new File(libraryDir, safeName(name));
            copyUri(uri, target);
            if (lower.endsWith(".apk")) {
                status.setText("APK importada. Abriendo instalador de Android…");
                installApk(target);
            } else if (lower.endsWith(".exe")) {
                status.setText("EXE importado: " + target.getName());
                refreshLibrary();
                runExe(target);
            } else {
                status.setText("Archivo guardado. Se admiten EXE, APK y ZIP.");
                refreshLibrary();
            }
        } catch (Exception e) {
            toast("No se pudo importar: " + e.getMessage());
        }
    }

    private int extractZip(Uri uri, File destination) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        int count = 0;
        long total = 0;
        InputStream raw = getContentResolver().openInputStream(uri);
        if (raw == null) throw new IOException("No se pudo abrir el ZIP");
        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (++count > 2000) throw new IOException("El ZIP contiene demasiados elementos");
                File out = new File(destination, entry.getName());
                String base = destination.getCanonicalPath() + File.separator;
                String path = out.getCanonicalPath();
                if (!path.startsWith(base)) throw new IOException("Ruta insegura dentro del ZIP");
                if (entry.isDirectory()) {
                    out.mkdirs();
                } else {
                    String n = out.getName().toLowerCase(Locale.ROOT);
                    if (!n.endsWith(".exe") && !n.endsWith(".apk") && !n.endsWith(".zip") && !n.endsWith(".msi")) {
                        zis.closeEntry();
                        continue;
                    }
                    File parent = out.getParentFile();
                    if (parent != null) parent.mkdirs();
                    try (OutputStream os = new BufferedOutputStream(new FileOutputStream(out))) {
                        int r;
                        while ((r = zis.read(buffer)) != -1) {
                            total += r;
                            if (total > 1024L * 1024L * 1024L) throw new IOException("ZIP demasiado grande (límite 1 GB)");
                            os.write(buffer, 0, r);
                        }
                    }
                }
                zis.closeEntry();
            }
        }
        return count;
    }

    private void installApk(File apk) {
        if (!apk.isFile()) { toast("No se encuentra el APK"); return; }
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            pendingInstall = apk;
            Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()));
            startActivityForResult(settings, REQ_UNKNOWN_SOURCE);
            return;
        }
        try {
            PackageInstaller installer = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            int sessionId = installer.createSession(params);
            try (PackageInstaller.Session session = installer.openSession(sessionId);
                 InputStream in = new FileInputStream(apk);
                 OutputStream out = session.openWrite("base.apk", 0, apk.length())) {
                byte[] buffer = new byte[64 * 1024];
                int n;
                while ((n = in.read(buffer)) >= 0) out.write(buffer, 0, n);
                session.fsync(out);
                Intent callback = new Intent(this, InstallResultReceiver.class);
                callback.putExtra("apk_name", apk.getName());
                PendingIntent pending = PendingIntent.getBroadcast(this, sessionId, callback,
                        PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
                session.commit(pending.getIntentSender());
            }
            status.setText("Instalación de " + apk.getName() + " enviada al instalador de Android.");
        } catch (Exception e) {
            toast("No se pudo iniciar la instalación: " + e.getMessage());
        }
    }

    private void runExe(File source) {
        try {
            File imageFs = new File(getFilesDir(), "imagefs");
            File home = new File(imageFs, "home");
            File containerDir = findContainer(home);
            if (containerDir == null) {
                new AlertDialog.Builder(this).setTitle("Preparar el motor Windows")
                        .setMessage("Primero abre PREPARAR MOTOR, deja que se instale el sistema interno y crea un contenedor. Después vuelve y pulsa EJECUTAR en este EXE.")
                        .setPositiveButton("Preparar motor", (d, w) -> openEngineHome())
                        .setNegativeButton("Ahora no", null).show();
                return;
            }

            File importDir = new File(imageFs, "joset3814_imports");
            if (!importDir.exists()) importDir.mkdirs();
            File target = new File(importDir, safeName(source.getName()));
            copyFile(source, target);

            String idText = containerDir.getName().substring("xuser-".length());
            int containerId = Integer.parseInt(idText);
            String winPath = "Z:\\joset3814_imports\\" + target.getName();
            String escaped = winPath.replace("\\", "\\\\\\\\");
            File desktop = new File(containerDir, ".wine/drive_c/users/xuser/Desktop");
            if (!desktop.exists()) desktop.mkdirs();
            File shortcut = new File(desktop, safeName(stripExtension(target.getName())) + " - Joset.desktop");
            String desktopText = "[Desktop Entry]\nName=" + stripExtension(target.getName()) + "\nExec=wine " + escaped + "\nIcon=\nType=Application\nStartupWMClass=explorer\n\n[Extra Data]\n";
            try (FileWriter writer = new FileWriter(shortcut, false)) { writer.write(desktopText); }

            String profile = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_PROFILE, PROFILE_LITE);
            applyPresetToContainers(presetFor(profile));

            Intent launch = new Intent();
            launch.setClassName(getPackageName(), "com.winlator.XServerDisplayActivity");
            launch.putExtra("container_id", containerId);
            launch.putExtra("shortcut_path", shortcut.getAbsolutePath());
            launch.putExtra("shortcut_name", stripExtension(target.getName()));
            startActivity(launch);
        } catch (Exception e) {
            toast("No se pudo preparar el EXE: " + e.getMessage());
        }
    }

    private File findContainer(File home) {
        File[] dirs = home.listFiles();
        if (dirs == null) return null;
        List<File> matches = new ArrayList<>();
        for (File f : dirs) {
            if (f.isDirectory() && f.getName().matches("xuser-[0-9]+") && new File(f, ".container").isFile()) matches.add(f);
        }
        Collections.sort(matches, Comparator.comparingInt(f -> Integer.parseInt(f.getName().substring(6))));
        return matches.isEmpty() ? null : matches.get(0);
    }

    private void openEngineHome() {
        try {
            Intent i = new Intent();
            i.setClassName(getPackageName(), "com.winlator.MainActivity");
            startActivity(i);
        } catch (Exception e) {
            toast("No se pudo abrir el motor integrado: " + e.getMessage());
        }
    }

    private void openControlsEditor() {
        try {
            Intent i = new Intent();
            i.setClassName(getPackageName(), "com.winlator.ControlsEditorActivity");
            startActivity(i);
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("Controles personalizados")
                    .setMessage("El motor integrado incluye el editor de controles. Abre primero PREPARAR MOTOR y luego entra al editor desde el menú de controles del motor.")
                    .setPositiveButton("Abrir motor", (d, w) -> openEngineHome()).setNegativeButton("Cerrar", null).show();
        }
    }

    private void refreshLibrary() {
        if (library == null) return;
        library.removeAllViews();
        List<File> files = new ArrayList<>();
        collectFiles(libraryDir, files);
        if (files.isEmpty()) {
            TextView empty = text("Todavía no has importado archivos. Usa IMPORTAR EXE / APK / ZIP.", 13, Color.LTGRAY, false);
            library.addView(empty, params(-1, -2));
            return;
        }
        for (File file : files) {
            String ext = extension(file.getName());
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(8), dp(8), dp(8), dp(8));
            row.setBackground(card(Color.rgb(20, 31, 53), Color.rgb(43, 68, 102)));
            TextView name = text((ext.equals("exe") ? "🪟  " : ext.equals("apk") ? "🤖  " : "📦  ") + file.getName(), 14, Color.WHITE, true);
            row.addView(name, params(-1, -2));
            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            Button run = button(ext.equals("apk") ? "INSTALAR" : ext.equals("exe") ? "EJECUTAR" : "ABRIR", Color.rgb(0, 105, 195));
            Button share = button("EXPORTAR", Color.rgb(38, 112, 84));
            Button remove = button("QUITAR", Color.rgb(100, 53, 61));
            LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, dp(40), 1);
            a.setMargins(dp(2), dp(6), dp(2), 0);
            actions.addView(run, a); actions.addView(share, a); actions.addView(remove, a);
            row.addView(actions, params(-1, dp(46)));
            run.setOnClickListener(v -> {
                if (ext.equals("exe")) runExe(file);
                else if (ext.equals("apk")) installApk(file);
                else toast("Importa un EXE o APK desde el ZIP extraído.");
            });
            share.setOnClickListener(v -> shareFile(file));
            remove.setOnClickListener(v -> { if (file.delete()) { toast("Archivo quitado"); refreshLibrary(); } });
            LinearLayout.LayoutParams rowLp = params(-1, -2); rowLp.setMargins(0, dp(5), 0, dp(5));
            library.addView(row, rowLp);
        }
    }

    private void collectFiles(File dir, List<File> out) {
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) collectFiles(f, out);
            else if (extension(f.getName()).equals("exe") || extension(f.getName()).equals("apk") || extension(f.getName()).equals("zip") || extension(f.getName()).equals("msi")) out.add(f);
        }
    }

    private void shareFile(File file) {
        try {
            Uri uri = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".josetfiles", file);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/octet-stream");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, "Exportar " + file.getName()));
        } catch (Exception e) { toast("No se pudo exportar: " + e.getMessage()); }
    }

    private long getRamGb() {
        android.app.ActivityManager.MemoryInfo info = new android.app.ActivityManager.MemoryInfo();
        ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(info);
        return Math.max(1, Math.round(info.totalMem / (1024.0 * 1024.0 * 1024.0)));
    }

    private void addSection(String label) {
        addGap(16);
        TextView t = text(label, 13, Color.rgb(95, 190, 255), true);
        t.setPadding(dp(2), dp(4), dp(2), dp(7));
        root.addView(t, params(-1, -2));
    }
    private void addGap(int h) { View v = new View(this); root.addView(v, params(1, dp(h))); }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private Button button(String label, int color) {
        Button b = new Button(this); b.setText(label); b.setTextSize(12); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        b.setBackground(card(color, Color.rgb(61, 137, 204))); b.setPadding(dp(6), dp(3), dp(6), dp(3)); return b;
    }
    private GradientDrawable card(int color, int stroke) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(14)); d.setStroke(dp(1), stroke); return d;
    }
    private LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }

    private String queryName(Uri uri) {
        String name = null;
        try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = c.getString(idx);
            }
        } catch (Exception ignored) { }
        if (name == null || name.trim().isEmpty()) name = "archivo_importado";
        return name;
    }
    private void copyUri(Uri uri, File target) throws IOException {
        File parent = target.getParentFile(); if (parent != null) parent.mkdirs();
        try (InputStream in = getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(target)) {
            if (in == null) throw new IOException("No se pudo leer el archivo");
            byte[] buf = new byte[64 * 1024]; int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
    }
    private void copyFile(File src, File dst) throws IOException {
        File parent = dst.getParentFile(); if (parent != null) parent.mkdirs();
        try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[64 * 1024]; int n; while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
    }
    private String readText(File file) throws IOException {
        byte[] b = new byte[(int)Math.min(file.length(), 1024 * 1024)];
        try (InputStream in = new FileInputStream(file)) { int n = in.read(b); return new String(b, 0, Math.max(0,n), "UTF-8"); }
    }
    private String safeName(String s) {
        String v = s.replaceAll("[^A-Za-z0-9._ -]", "_").trim();
        if (v.isEmpty()) v = "importado";
        return v.length() > 100 ? v.substring(0, 100) : v;
    }
    private String extension(String name) { int i = name.lastIndexOf('.'); return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT); }
    private String stripExtension(String name) { int i = name.lastIndexOf('.'); return i > 0 ? name.substring(0, i) : name; }
}
