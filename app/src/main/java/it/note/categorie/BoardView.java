package it.note.categorie;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Griglia 4x4 stile Ruzzle: si trascina il dito sulle lettere vicine. */
public class BoardView extends View {

    public static final int SIZE = 4;

    public static final int RESULT_NEW = 1;
    public static final int RESULT_ALREADY = 2;
    public static final int RESULT_INVALID = 3;

    public interface Listener {
        /** Parola in composizione (per mostrarla sopra la griglia). */
        void onWordChanged(String word);

        /** Parola completata: restituisce uno dei RESULT_*. */
        int onWordSubmitted(String word, List<Integer> path);
    }

    private String[] tiles = new String[SIZE * SIZE];
    private final List<Integer> path = new ArrayList<>();
    private Listener listener;
    private boolean enabledBoard = true;
    private int flashColor = 0;

    private final Paint tilePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointsPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private static final int COLOR_TILE = Color.parseColor("#FFF8E1");
    private static final int COLOR_TILE_SEL = Color.parseColor("#FFB74D");
    private static final int COLOR_OK = Color.parseColor("#81C784");
    private static final int COLOR_ALREADY = Color.parseColor("#FFF176");
    private static final int COLOR_BAD = Color.parseColor("#E57373");

    public BoardView(Context c) {
        this(c, null);
    }

    public BoardView(Context c, AttributeSet a) {
        super(c, a);
        letterPaint.setColor(Color.parseColor("#3E2723"));
        letterPaint.setTextAlign(Paint.Align.CENTER);
        letterPaint.setFakeBoldText(true);
        pointsPaint.setColor(Color.parseColor("#795548"));
        pointsPaint.setTextAlign(Paint.Align.RIGHT);
        linePaint.setColor(Color.argb(140, 230, 81, 0));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < tiles.length; i++) tiles[i] = "a";
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setTiles(String[] t) {
        tiles = t.clone();
        path.clear();
        flashColor = 0;
        invalidate();
    }

    public void setBoardEnabled(boolean e) {
        enabledBoard = e;
        if (!e) {
            path.clear();
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = MeasureSpec.getSize(hSpec);
        int s = (MeasureSpec.getMode(hSpec) == MeasureSpec.UNSPECIFIED) ? w : Math.min(w, h);
        setMeasuredDimension(s, s);
    }

    private float cell() {
        return getWidth() / (float) SIZE;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cs = cell();
        float pad = cs * 0.06f;
        letterPaint.setTextSize(cs * 0.46f);
        pointsPaint.setTextSize(cs * 0.17f);
        linePaint.setStrokeWidth(cs * 0.16f);

        for (int i = 0; i < tiles.length; i++) {
            int r = i / SIZE, c = i % SIZE;
            rect.set(c * cs + pad, r * cs + pad, (c + 1) * cs - pad, (r + 1) * cs - pad);
            boolean sel = path.contains(i);
            tilePaint.setColor(sel ? (flashColor != 0 ? flashColor : COLOR_TILE_SEL) : COLOR_TILE);
            canvas.drawRoundRect(rect, cs * 0.14f, cs * 0.14f, tilePaint);

            String label = tiles[i].equals("qu") ? "Qu" : tiles[i].toUpperCase();
            float cy = rect.centerY() - (letterPaint.descent() + letterPaint.ascent()) / 2;
            canvas.drawText(label, rect.centerX(), cy, letterPaint);
            canvas.drawText(String.valueOf(WordGame.tilePoints(tiles[i])),
                    rect.right - cs * 0.08f, rect.top + cs * 0.22f, pointsPaint);
        }

        for (int k = 1; k < path.size(); k++) {
            int a = path.get(k - 1), b = path.get(k);
            canvas.drawLine((a % SIZE + 0.5f) * cs, (a / SIZE + 0.5f) * cs,
                    (b % SIZE + 0.5f) * cs, (b / SIZE + 0.5f) * cs, linePaint);
        }
    }

    /** Cella sotto il dito; si usa un'area ridotta per facilitare le diagonali. */
    private int cellAt(float x, float y, boolean strict) {
        float cs = cell();
        int c = (int) (x / cs), r = (int) (y / cs);
        if (c < 0 || r < 0 || c >= SIZE || r >= SIZE) return -1;
        if (strict) {
            float dx = x - (c + 0.5f) * cs, dy = y - (r + 0.5f) * cs;
            if (dx * dx + dy * dy > (cs * 0.38f) * (cs * 0.38f)) return -1;
        }
        return r * SIZE + c;
    }

    private static boolean adjacent(int a, int b) {
        int dr = Math.abs(a / SIZE - b / SIZE), dc = Math.abs(a % SIZE - b % SIZE);
        return a != b && dr <= 1 && dc <= 1;
    }

    private String currentWord() {
        StringBuilder sb = new StringBuilder();
        for (int i : path) sb.append(tiles[i]);
        return sb.toString();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!enabledBoard) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                removeCallbacks(clearFlash);
                flashColor = 0;
                path.clear();
                int c = cellAt(e.getX(), e.getY(), false);
                if (c >= 0) path.add(c);
                notifyWord();
                getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                int c = cellAt(e.getX(), e.getY(), true);
                if (c >= 0 && !path.isEmpty()) {
                    int last = path.get(path.size() - 1);
                    if (path.size() >= 2 && c == path.get(path.size() - 2)) {
                        path.remove(path.size() - 1); // torna indietro
                        notifyWord();
                        invalidate();
                    } else if (!path.contains(c) && adjacent(last, c)) {
                        path.add(c);
                        notifyWord();
                        invalidate();
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (listener != null && !path.isEmpty()) {
                    int res = listener.onWordSubmitted(currentWord(), new ArrayList<>(path));
                    flashColor = res == RESULT_NEW ? COLOR_OK
                            : res == RESULT_ALREADY ? COLOR_ALREADY : COLOR_BAD;
                    invalidate();
                    postDelayed(clearFlash, 350);
                } else {
                    path.clear();
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                path.clear();
                notifyWord();
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }

    private final Runnable clearFlash = () -> {
        flashColor = 0;
        path.clear();
        if (listener != null) listener.onWordChanged("");
        invalidate();
    };

    private void notifyWord() {
        if (listener != null) listener.onWordChanged(currentWord());
    }
}
