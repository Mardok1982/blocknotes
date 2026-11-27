package it.note.categorie;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Dizionario italiano per il gioco, caricato da assets/parole.txt
 * (una parola per riga, in ordine alfabetico; il punto finale indica
 * parole valide ma poco comuni, da non suggerire a fine partita).
 */
public class Dictionary {

    private static Dictionary instance;

    private final String[] words;
    private final boolean[] common;

    private Dictionary(String[] words, boolean[] common) {
        this.words = words;
        this.common = common;
    }

    /** Da chiamare fuori dal thread principale: la prima volta legge il file. */
    public static synchronized Dictionary get(Context ctx) throws IOException {
        if (instance != null) return instance;
        List<String> w = new ArrayList<>(65000);
        List<Boolean> c = new ArrayList<>(65000);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                ctx.getAssets().open("parole.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                boolean isCommon = !line.endsWith(".");
                w.add(isCommon ? line : line.substring(0, line.length() - 1));
                c.add(isCommon);
            }
        }
        String[] arr = w.toArray(new String[0]);
        boolean[] com = new boolean[arr.length];
        for (int i = 0; i < com.length; i++) com[i] = c.get(i);
        // Il file è già ordinato, ma per sicurezza verifichiamo
        boolean sorted = true;
        for (int i = 1; i < arr.length && sorted; i++) {
            if (arr[i - 1].compareTo(arr[i]) > 0) sorted = false;
        }
        if (!sorted) {
            Arrays.sort(arr);
            Arrays.fill(com, true);
        }
        instance = new Dictionary(arr, com);
        return instance;
    }

    public boolean contains(String s) {
        return Arrays.binarySearch(words, s) >= 0;
    }

    public boolean isCommon(String s) {
        int i = Arrays.binarySearch(words, s);
        return i >= 0 && common[i];
    }

    /** True se esiste almeno una parola che inizia con s. */
    public boolean hasPrefix(String s) {
        int i = Arrays.binarySearch(words, s);
        if (i >= 0) return true;
        int ins = -i - 1;
        return ins < words.length && words[ins].startsWith(s);
    }
}
