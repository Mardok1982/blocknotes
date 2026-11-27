package it.note.categorie;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Salva ogni nota in un file .txt leggibile, nella cartella
 * Android/data/it.note.categorie/files/note/
 *
 * Formato del file:
 *   Titolo: ...
 *   Categoria: ...
 *   Creata: 2026-11-27 10:30:00
 *   Modificata: 2026-11-27 10:35:12
 *   ---
 *   testo della nota...
 */
public class NoteStore {

    private static final String SEP = "---";
    private static final List<String> DEFAULT_CATEGORIES =
            Arrays.asList("Generale", "Lavoro", "Personale", "Idee");

    private final File notesDir;
    private final File categoriesFile;

    public NoteStore(Context ctx) {
        File base = ctx.getExternalFilesDir(null);
        if (base == null) base = ctx.getFilesDir();
        notesDir = new File(base, "note");
        if (!notesDir.exists()) notesDir.mkdirs();
        categoriesFile = new File(base, "categorie.txt");
    }

    public File getNotesDir() {
        return notesDir;
    }

    private static SimpleDateFormat fileDateFormat() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ITALY);
    }

    // ------------------------------------------------------------ note

    /** Tutte le note, dalla più recente alla più vecchia. */
    public List<Note> loadAll() {
        List<Note> notes = new ArrayList<>();
        File[] files = notesDir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile() && f.getName().endsWith(".txt")) {
                    try {
                        notes.add(read(f));
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        Collections.sort(notes, (a, b) -> Long.compare(b.created, a.created));
        return notes;
    }

    public Note read(File f) throws IOException {
        String text = readText(f);
        Note n = new Note();
        n.file = f;
        n.created = f.lastModified();
        n.modified = f.lastModified();

        String[] lines = text.split("\n", -1);
        int bodyStart = -1;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].replace("\r", "");
            if (line.equals(SEP)) {
                bodyStart = i + 1;
                break;
            }
            if (line.startsWith("Titolo:")) {
                n.title = line.substring(7).trim();
            } else if (line.startsWith("Categoria:")) {
                n.category = line.substring(10).trim();
            } else if (line.startsWith("Creata:")) {
                n.created = parseDate(line.substring(7).trim(), n.created);
            } else if (line.startsWith("Modificata:")) {
                n.modified = parseDate(line.substring(11).trim(), n.modified);
            }
        }

        if (bodyStart < 0) {
            // File senza intestazione: tutto il contenuto è il testo
            n.body = text;
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = bodyStart; i < lines.length; i++) {
                if (i > bodyStart) sb.append('\n');
                sb.append(lines[i]);
            }
            n.body = sb.toString();
        }
        return n;
    }

    public void save(Note n) throws IOException {
        long now = System.currentTimeMillis();
        if (n.created == 0) n.created = now;
        n.modified = now;

        if (n.file == null) {
            String base = "nota_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ITALY)
                    .format(new Date(n.created));
            File f = new File(notesDir, base + ".txt");
            int i = 2;
            while (f.exists()) {
                f = new File(notesDir, base + "_" + i + ".txt");
                i++;
            }
            n.file = f;
        }

        SimpleDateFormat df = fileDateFormat();
        StringBuilder sb = new StringBuilder();
        sb.append("Titolo: ").append(oneLine(n.title)).append('\n');
        sb.append("Categoria: ").append(oneLine(n.category)).append('\n');
        sb.append("Creata: ").append(df.format(new Date(n.created))).append('\n');
        sb.append("Modificata: ").append(df.format(new Date(n.modified))).append('\n');
        sb.append(SEP).append('\n');
        sb.append(n.body);
        writeText(n.file, sb.toString());
    }

    public boolean delete(Note n) {
        return n.file != null && n.file.delete();
    }

    // ------------------------------------------------------------ categorie

    public List<String> loadCategories() {
        List<String> cats = new ArrayList<>();
        if (!categoriesFile.exists()) {
            cats.addAll(DEFAULT_CATEGORIES);
            saveCategories(cats);
            return cats;
        }
        try {
            for (String line : readText(categoriesFile).split("\n")) {
                String c = line.trim();
                if (!c.isEmpty() && !cats.contains(c)) cats.add(c);
            }
        } catch (IOException ignored) {
        }
        return cats;
    }

    public void saveCategories(List<String> cats) {
        StringBuilder sb = new StringBuilder();
        for (String c : cats) sb.append(c).append('\n');
        try {
            writeText(categoriesFile, sb.toString());
        } catch (IOException ignored) {
        }
    }

    /** Aggiunge una categoria; restituisce il nome pulito oppure null se non valida. */
    public String addCategory(String name) {
        String c = oneLine(name).trim();
        if (c.isEmpty()) return null;
        List<String> cats = loadCategories();
        for (String existing : cats) {
            if (existing.equalsIgnoreCase(c)) return existing;
        }
        cats.add(c);
        saveCategories(cats);
        return c;
    }

    public void removeCategory(String name) {
        List<String> cats = loadCategories();
        cats.remove(name);
        saveCategories(cats);
    }

    // ------------------------------------------------------------ utilità

    private static String oneLine(String s) {
        return s == null ? "" : s.replace('\n', ' ').replace('\r', ' ');
    }

    private static long parseDate(String s, long fallback) {
        try {
            Date d = fileDateFormat().parse(s);
            return d != null ? d.getTime() : fallback;
        } catch (ParseException e) {
            return fallback;
        }
    }

    private static String readText(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static void writeText(File f, String text) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            w.write(text);
        }
    }
}
