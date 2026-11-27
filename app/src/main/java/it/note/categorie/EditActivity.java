package it.note.categorie;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class EditActivity extends Activity {

    public static final String EXTRA_PATH = "path";
    public static final String EXTRA_CATEGORY = "category";
    private static final String NO_CATEGORY = "(nessuna)";

    private NoteStore store;
    private Note note;
    private EditText title;
    private EditText body;
    private Spinner category;
    private final List<String> categoryItems = new ArrayList<>();
    private boolean saved = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit);
        store = new NoteStore(this);

        title = findViewById(R.id.title);
        body = findViewById(R.id.body);
        category = findViewById(R.id.category);

        String path = getIntent().getStringExtra(EXTRA_PATH);
        if (path != null) {
            try {
                note = store.read(new File(path));
            } catch (IOException e) {
                Toast.makeText(this, "Impossibile aprire la nota", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            setTitle("Modifica nota");
        } else {
            note = new Note();
            String preset = getIntent().getStringExtra(EXTRA_CATEGORY);
            if (preset != null) note.category = preset;
            setTitle("Nuova nota");
        }

        title.setText(note.title);
        body.setText(note.body);
        loadCategories(note.category);

        findViewById(R.id.btnAddCat).setOnClickListener(v ->
                MainActivity.askNewCategory(this, store, this::loadCategories));

        findViewById(R.id.btnSave).setOnClickListener(v -> {
            if (saveNote()) finish();
        });
    }

    private void loadCategories(String select) {
        categoryItems.clear();
        categoryItems.add(NO_CATEGORY);
        categoryItems.addAll(store.loadCategories());
        // Se la nota ha una categoria poi eliminata, la mostriamo comunque
        if (select != null && !select.isEmpty() && !categoryItems.contains(select)) {
            categoryItems.add(select);
        }
        ArrayAdapter<String> a = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categoryItems);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        category.setAdapter(a);
        int idx = (select == null || select.isEmpty()) ? 0 : categoryItems.indexOf(select);
        category.setSelection(Math.max(idx, 0));
    }

    /** Salva la nota. Restituisce true se si può chiudere la schermata. */
    private boolean saveNote() {
        String t = title.getText().toString().trim();
        String b = body.getText().toString();
        if (t.isEmpty() && b.trim().isEmpty()) {
            // Nota vuota: non salviamo nulla
            return true;
        }
        String c = (String) category.getSelectedItem();
        note.title = t;
        note.body = b;
        note.category = (c == null || NO_CATEGORY.equals(c)) ? "" : c;
        try {
            store.save(note);
            saved = true;
            Toast.makeText(this, "Nota salvata", Toast.LENGTH_SHORT).show();
            return true;
        } catch (IOException e) {
            Toast.makeText(this, "Errore nel salvataggio: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            return false;
        }
    }

    /** Il tasto Indietro salva automaticamente, così non si perde niente. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (saved || saveNote()) {
            super.onBackPressed();
        }
    }
}
