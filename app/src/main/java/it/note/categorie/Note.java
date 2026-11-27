package it.note.categorie;

import java.io.File;

/** Una singola nota, salvata su file di testo. */
public class Note {
    public File file;        // null finché la nota non è stata salvata
    public String title = "";
    public String category = "";
    public long created;     // millisecondi
    public long modified;    // millisecondi
    public String body = "";
}
