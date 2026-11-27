# Note con categorie (Android)

App semplice per scrivere note, salvarle come file `.txt` e vederle in lista in ordine cronologico (le più recenti in alto), con categorie assegnabili.

## Funzioni
- **+ Nuova nota**: titolo, categoria, testo. Il tasto Indietro salva in automatico.
- **Lista** in ordine cronologico, con categoria e data. Tocca per modificare, tieni premuto per eliminare.
- **Filtro per categoria** in alto.
- **Gestisci categorie** (menu in alto): aggiungi o elimina categorie. Puoi crearne una nuova anche dall'editor con "+ Nuova".
- **Dove sono i file?** (menu ⋮): mostra la cartella dei file.

Ogni nota è un file di testo in `Android/data/it.note.categorie/files/note/`, con questo formato:

```
Titolo: Spesa
Categoria: Personale
Creata: 2026-11-27 10:30:00
Modificata: 2026-11-27 10:35:12
---
latte, pane, uova
```

## Come ottenere l'APK

### Opzione A – GitHub (senza installare nulla)
1. Crea un repository su GitHub e carica il contenuto di questa cartella (compresa `.github/`).
2. Vai su **Actions** → "Compila APK": parte da solo a ogni push (oppure premi *Run workflow*).
3. Dopo circa 3 minuti apri l'esecuzione completata e scarica **NoteCategorie-apk** (uno zip con `app-debug.apk`).

### Opzione B – Android Studio
1. File → Open → seleziona la cartella `NoteCategorie`.
2. Build → Build App Bundle(s) / APK(s) → Build APK(s).
3. L'APK si trova in `app/build/outputs/apk/debug/app-debug.apk`.

### Installazione sul telefono
Copia l'APK sul telefono, aprilo e consenti "Installa app sconosciute" quando Android lo chiede.
Funziona da Android 7.0 in su.
