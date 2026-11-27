package it.note.categorie;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** "Play with the words": minigioco stile Ruzzle in italiano. */
public class GameActivity extends Activity implements BoardView.Listener {

    private static final long GAME_MS = 120_000;
    private static final int MIN_WORDS = 50;

    private BoardView board;
    private TextView timerView, scoreView, wordView, statusView, foundView;
    private Button btnAgain;

    private Dictionary dict;
    private final WordGame game = new WordGame();
    private String[] tiles;
    private final Set<String> solutions = new HashSet<>();
    private final Map<String, Integer> found = new LinkedHashMap<>();
    private int score;
    private long remainingMs;
    private CountDownTimer timer;
    private boolean playing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);
        setTitle("Play with the words");

        board = findViewById(R.id.board);
        timerView = findViewById(R.id.timer);
        scoreView = findViewById(R.id.score);
        wordView = findViewById(R.id.word);
        statusView = findViewById(R.id.status);
        foundView = findViewById(R.id.found);
        btnAgain = findViewById(R.id.btnAgain);

        board.setListener(this);
        board.setBoardEnabled(false);
        btnAgain.setOnClickListener(v -> startNewGame());

        new Thread(() -> {
            try {
                Dictionary d = Dictionary.get(getApplicationContext());
                runOnUiThread(() -> {
                    dict = d;
                    startNewGame();
                });
            } catch (Exception e) {
                runOnUiThread(() -> statusView.setText("Errore nel caricare il dizionario"));
            }
        }).start();
    }

    private void startNewGame() {
        if (dict == null) return;
        btnAgain.setVisibility(View.GONE);
        statusView.setText("Preparo la griglia…");
        board.setBoardEnabled(false);
        new Thread(() -> {
            Set<String> sol = new HashSet<>();
            String[] t = game.newBoard(dict, MIN_WORDS, sol);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                tiles = t;
                solutions.clear();
                solutions.addAll(sol);
                found.clear();
                score = 0;
                board.setTiles(tiles);
                board.setBoardEnabled(true);
                playing = true;
                updateTexts();
                remainingMs = GAME_MS;
                startTimer();
            });
        }).start();
    }

    private void startTimer() {
        if (timer != null) timer.cancel();
        timer = new CountDownTimer(remainingMs, 250) {
            @Override
            public void onTick(long ms) {
                remainingMs = ms;
                showTime(ms);
            }

            @Override
            public void onFinish() {
                remainingMs = 0;
                showTime(0);
                endGame();
            }
        }.start();
    }

    private void showTime(long ms) {
        long s = (ms + 999) / 1000;
        timerView.setText(String.format(Locale.ITALY, "%d:%02d", s / 60, s % 60));
        timerView.setTextColor(s <= 10 ? 0xFFFF8A80 : 0xFFFFFFFF);
    }

    private void updateTexts() {
        scoreView.setText(score + " punti");
        statusView.setText("Parole trovate: " + found.size() + " su " + solutions.size());
        StringBuilder sb = new StringBuilder();
        List<String> list = new ArrayList<>(found.keySet());
        Collections.reverse(list);
        for (String w : list) {
            sb.append(w.toUpperCase()).append("   +").append(found.get(w)).append('\n');
        }
        foundView.setText(sb.toString());
    }

    @Override
    public void onWordChanged(String word) {
        wordView.setText(word.toUpperCase());
    }

    @Override
    public int onWordSubmitted(String word, List<Integer> path) {
        if (!playing) return BoardView.RESULT_INVALID;
        if (word.length() < 3 || !dict.contains(word)) {
            return BoardView.RESULT_INVALID;
        }
        if (found.containsKey(word)) {
            return BoardView.RESULT_ALREADY;
        }
        int pts = WordGame.wordPoints(tiles, path);
        found.put(word, pts);
        score += pts;
        updateTexts();
        return BoardView.RESULT_NEW;
    }

    private void endGame() {
        playing = false;
        board.setBoardEnabled(false);
        wordView.setText("");

        SharedPreferences prefs = getSharedPreferences("gioco", MODE_PRIVATE);
        int record = prefs.getInt("record", 0);
        boolean newRecord = score > record;
        if (newRecord) {
            prefs.edit().putInt("record", score).apply();
            record = score;
        }

        // Le parole più lunghe (e comuni) che non sono state trovate
        List<String> missed = new ArrayList<>();
        for (String w : solutions) {
            if (!found.containsKey(w) && dict.isCommon(w)) missed.add(w);
        }
        Collections.sort(missed, (a, b) -> b.length() != a.length()
                ? b.length() - a.length() : a.compareTo(b));
        StringBuilder sb = new StringBuilder();
        sb.append("Punteggio: ").append(score).append(newRecord ? "  🏆 NUOVO RECORD!" : "")
                .append("\nRecord: ").append(record)
                .append("\nParole trovate: ").append(found.size())
                .append(" su ").append(solutions.size());
        if (!missed.isEmpty()) {
            sb.append("\n\nAlcune parole che potevi trovare:\n");
            for (int i = 0; i < Math.min(12, missed.size()); i++) {
                if (i > 0) sb.append(", ");
                sb.append(missed.get(i).toUpperCase());
            }
        }

        btnAgain.setVisibility(View.VISIBLE);
        statusView.setText("Tempo scaduto!");
        if (isFinishing()) return;
        new AlertDialog.Builder(this)
                .setTitle("Fine partita")
                .setMessage(sb.toString())
                .setPositiveButton("Gioca ancora", (d, w) -> startNewGame())
                .setNegativeButton("Chiudi", null)
                .show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (timer != null) timer.cancel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (playing && remainingMs > 0) startTimer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}
