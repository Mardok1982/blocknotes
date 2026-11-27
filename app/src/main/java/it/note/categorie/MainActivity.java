package it.note.categorie;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String ALL = "Tutte";
    private static final int MENU_CATEGORIES = 1;
    private static final int MENU_FOLDER = 2;

    private NoteStore store;
    private Spinner filter;
    private TextView empty;
    private NotesAdapter adapter;
    private final List<Note> visible = new ArrayList<>();
    private String currentFilter = ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        store = new NoteStore(this);

        filter = findViewById(R.id.filter);
        empty = findViewById(R.id.empty);
        ListView list = findViewById(R.id.list);
        adapter = new NotesAdapter();
        list.setAdapter(adapter);

        list.setOnItemClickListener((parent, view, position, id) -> {
            Intent i = new Intent(this, EditActivity.class);
            i.putExtra(EditActivity.EXTRA_PATH, visible.get(position).file.getAbsolutePath());
            startActivity(i);
        });

        list.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(visible.get(position));
            return true;
        });

        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFilter = (String) parent.getItemAtPosition(position);
                refreshList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        findViewById(R.id.btnNew).setOnClickListener(v -> {
            Intent i = new Intent(this, EditActivity.class);
            if (!ALL.equals(currentFilter)) {
                i.putExtra(EditActivity.EXTRA_CATEGORY, currentFilter);
            }
            startActivity(i);
        });

        findViewById(R.id.btnPlay).setOnClickListener(v ->
                startActivity(new Intent(this, GameActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshFilter();
        refreshList();
    }

    // ---------------------------------------------------------------- lista

    private void refreshFilter() {
        List<String> items = new ArrayList<>();
        items.add(ALL);
        items.addAll(store.loadCategories());
        ArrayAdapter<String> a = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        filter.setAdapter(a);
        int idx = items.indexOf(currentFilter);
        if (idx < 0) {
            idx = 0;
            currentFilter = ALL;
        }
        filter.setSelection(idx);
    }

    private void refreshList() {
        visible.clear();
        for (Note n : store.loadAll()) {
            if (ALL.equals(currentFilter) || currentFilter.equals(n.category)) {
                visible.add(n);
            }
        }
        adapter.notifyDataSetChanged();
        empty.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmDelete(Note n) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminare la nota?")
                .setMessage(displayTitle(n))
                .setPositiveButton("Elimina", (d, w) -> {
                    store.delete(n);
                    refreshList();
                })
                .setNegativeButton("Annulla", null)
                .show();
    }

    static String displayTitle(Note n) {
        if (!n.title.isEmpty()) return n.title;
        String b = n.body.trim();
        if (b.isEmpty()) return "(senza titolo)";
        int nl = b.indexOf('\n');
        return nl > 0 ? b.substring(0, nl) : b;
    }

    private class NotesAdapter extends BaseAdapter {
        private final SimpleDateFormat df =
                new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ITALY);

        @Override
        public int getCount() {
            return visible.size();
        }

        @Override
        public Object getItem(int position) {
            return visible.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView != null ? convertView
                    : LayoutInflater.from(MainActivity.this)
                    .inflate(R.layout.item_note, parent, false);
            Note n = visible.get(position);
            ((TextView) v.findViewById(R.id.title)).setText(displayTitle(n));
            String cat = n.category.isEmpty() ? "Senza categoria" : n.category;
            ((TextView) v.findViewById(R.id.meta))
                    .setText(cat + "  •  " + df.format(new Date(n.created)));
            ((TextView) v.findViewById(R.id.preview))
                    .setText(n.body.trim().replace('\n', ' '));
            return v;
        }
    }

    // ---------------------------------------------------------------- menu

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, MENU_CATEGORIES, 0, "Gestisci categorie")
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        menu.add(0, MENU_FOLDER, 1, "Dove sono i file?");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_CATEGORIES) {
            showCategoriesDialog();
            return true;
        }
        if (item.getItemId() == MENU_FOLDER) {
            new AlertDialog.Builder(this)
                    .setTitle("Cartella delle note")
                    .setMessage("Ogni nota è un file .txt salvato in:\n\n"
                            + store.getNotesDir().getAbsolutePath())
                    .setPositiveButton("OK", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showCategoriesDialog() {
        List<String> cats = store.loadCategories();
        String[] items = new String[cats.size() + 1];
        items[0] = "+ Aggiungi categoria";
        for (int i = 0; i < cats.size(); i++) items[i + 1] = cats.get(i);

        new AlertDialog.Builder(this)
                .setTitle("Categorie (tocca per eliminare)")
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        askNewCategory(this, store, name -> {
                            refreshFilter();
                            showCategoriesDialog();
                        });
                    } else {
                        String c = cats.get(which - 1);
                        new AlertDialog.Builder(this)
                                .setTitle("Eliminare la categoria «" + c + "»?")
                                .setMessage("Le note di questa categoria non vengono cancellate.")
                                .setPositiveButton("Elimina", (d2, w2) -> {
                                    store.removeCategory(c);
                                    refreshFilter();
                                    refreshList();
                                    showCategoriesDialog();
                                })
                                .setNegativeButton("Annulla", null)
                                .show();
                    }
                })
                .setNegativeButton("Chiudi", null)
                .show();
    }

    interface CategoryCallback {
        void onAdded(String name);
    }

    /** Finestra per creare una nuova categoria (usata anche dall'editor). */
    static void askNewCategory(Activity act, NoteStore store, CategoryCallback cb) {
        EditText input = new EditText(act);
        input.setHint("Nome categoria");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        int pad = (int) (20 * act.getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad / 2, pad, pad / 2);

        new AlertDialog.Builder(act)
                .setTitle("Nuova categoria")
                .setView(input)
                .setPositiveButton("Aggiungi", (d, w) -> {
                    String name = store.addCategory(input.getText().toString());
                    if (name == null) {
                        Toast.makeText(act, "Nome non valido", Toast.LENGTH_SHORT).show();
                    } else {
                        cb.onAdded(name);
                    }
                })
                .setNegativeButton("Annulla", null)
                .show();
    }
}
