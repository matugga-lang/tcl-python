package com.tclpython;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.KeyEvent;
import android.widget.*;
import android.widget.FrameLayout;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.chaquo.python.PyObject;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(30, 30, 30);
    private final int PANEL = Color.rgb(37, 37, 38);
    private final int PANEL2 = Color.rgb(45, 45, 45);
    private final int TEXT = Color.rgb(220, 220, 220);
    private final int MUTED = Color.rgb(150, 150, 150);
    private final int BLUE = Color.rgb(0, 122, 204);

    private EditText editor;
    private TextView consoleOutput;
    private LinearLayout consolePanel;
    private FrameLayout stage;

    private TextView makeText(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(10, 7, 10, 7);
        return t;
    }

    private GradientDrawable makeBackground(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private Button makeButton(String title) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(TEXT);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setPadding(5, 0, 5, 0);
        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(PANEL2)
        );
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }

        buildInterface();
    }

    private void buildInterface() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        // Верхняя панель
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(PANEL);

        TextView appName = makeText("  TCL Python", 16, TEXT);
        appName.setTypeface(Typeface.DEFAULT_BOLD);

        top.addView(appName,
            new LinearLayout.LayoutParams(0, 48, 1));

        Button fileMenu = makeButton("File");
        Button terminalMenu = makeButton("Terminal");
        Button runButton = makeButton("▶ Run");

        runButton.setTextColor(Color.rgb(110, 210, 140));

        top.addView(fileMenu);
        top.addView(terminalMenu);
        top.addView(runButton);

        root.addView(top);

        // Основная рабочая область
        stage = new FrameLayout(this);

        LinearLayout workspace = new LinearLayout(this);
        workspace.setOrientation(LinearLayout.HORIZONTAL);

        // Левая панель инструментов
        LinearLayout rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        rail.setBackgroundColor(Color.rgb(51, 51, 51));

        TextView explorerIcon = makeText("▤", 22, TEXT);
        TextView searchIcon = makeText("⌕", 22, MUTED);

        rail.addView(explorerIcon);
        rail.addView(searchIcon);

        workspace.addView(rail,
            new LinearLayout.LayoutParams(
                48,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        );

        // Проводник проекта
        LinearLayout explorer = new LinearLayout(this);
        explorer.setOrientation(LinearLayout.VERTICAL);
        explorer.setPadding(4, 6, 4, 6);
        explorer.setBackgroundColor(PANEL);

        TextView explorerTitle = makeText("EXPLORER", 11, MUTED);
        explorerTitle.setTypeface(Typeface.DEFAULT_BOLD);

        explorer.addView(explorerTitle);
        explorer.addView(makeText("▾ TCL PYTHON", 12, TEXT));
        explorer.addView(makeText("   ▾ project", 12, TEXT));

        TextView mainFile = makeText("      🐍 main.py", 13,
            Color.rgb(130, 190, 245));

        mainFile.setBackgroundColor(PANEL2);
        explorer.addView(mainFile);

        explorer.addView(makeText("      README.md", 12, MUTED));

        workspace.addView(explorer,
            new LinearLayout.LayoutParams(
                150,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        );

        // Редактор
        LinearLayout editorArea = new LinearLayout(this);
        editorArea.setOrientation(LinearLayout.VERTICAL);
        editorArea.setBackgroundColor(BG);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setBackgroundColor(PANEL);

        TextView activeTab = makeText("🐍 main.py     ×", 13, TEXT);
        activeTab.setBackgroundColor(BG);

        tabs.addView(activeTab);
        editorArea.addView(tabs);

        editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setTextColor(Color.rgb(212, 212, 212));
        editor.setHintTextColor(MUTED);
        editor.setHint("# Напиши Python-код здесь");
        editor.setTextSize(14);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setPadding(14, 14, 14, 14);
        editor.setBackgroundColor(BG);
        editor.setSingleLine(false);
        editor.setHorizontallyScrolling(true);

        editor.setText(
            "print(\"Привет из TCL Python!\")\n" +
            "print(10 + 20)\n"
        );

        editorArea.addView(editor,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
            )
        );

        workspace.addView(editorArea,
            new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            )
        );

        stage.addView(workspace,
            new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        );

        // Плавающая консоль
        createFloatingConsole();

        root.addView(stage,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
            )
        );

        // Нижняя строка состояния
        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setBackgroundColor(BLUE);

        TextView statusText = makeText(
            " TCL Python IDE  |  Python 3.13  |  UTF-8",
            10,
            Color.WHITE
        );

        status.addView(statusText,
            new LinearLayout.LayoutParams(0, 25, 1));

        status.addView(makeText("Ln 1, Col 1", 10, Color.WHITE));

        root.addView(status);

        setContentView(root);

        runButton.setOnClickListener(v -> runPython());

        terminalMenu.setOnClickListener(v -> toggleConsole());

        fileMenu.setOnClickListener(v -> showFileMenu());

        explorerIcon.setOnClickListener(v -> {
            explorer.setVisibility(
                explorer.getVisibility() == View.VISIBLE
                    ? View.GONE : View.VISIBLE
            );
        });

        searchIcon.setOnClickListener(v -> {
            Toast.makeText(
                this,
                "Поиск добавим следующим этапом",
                Toast.LENGTH_SHORT
            ).show();
        });
    }

    private void createFloatingConsole() {

        consolePanel = new LinearLayout(this);
        consolePanel.setOrientation(LinearLayout.VERTICAL);
        consolePanel.setBackground(
            makeBackground(Color.rgb(25, 25, 25), 10)
        );
        consolePanel.setElevation(14);

        // Заголовок консоли
        LinearLayout titleBar = new LinearLayout(this);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        titleBar.setBackgroundColor(Color.rgb(55, 55, 55));

        TextView title = makeText(
            "TERMINAL · Python Output",
            12,
            TEXT
        );

        title.setTypeface(Typeface.DEFAULT_BOLD);

        titleBar.addView(title,
            new LinearLayout.LayoutParams(0, 38, 1));

        Button close = makeButton("×");
        titleBar.addView(close);

        consolePanel.addView(titleBar);

        // Содержимое консоли
        ScrollView scroll = new ScrollView(this);

        consoleOutput = makeText(
            "Консоль готова. Нажми Run для запуска main.py.",
            12,
            Color.rgb(205, 205, 205)
        );

        consoleOutput.setTypeface(Typeface.MONOSPACE);
        scroll.addView(consoleOutput);

        consolePanel.addView(scroll,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
            )
        );

        FrameLayout.LayoutParams params =
            new FrameLayout.LayoutParams(
                310,
                190,
                Gravity.TOP | Gravity.RIGHT
            );

        params.setMargins(0, 65, 12, 0);

        stage.addView(consolePanel, params);

        // Перемещение консоли только мышкой
        titleBar.setOnTouchListener(new View.OnTouchListener() {

            float downX;
            float downY;
            int startX;
            int startY;

            @Override
            public boolean onTouch(View view, MotionEvent event) {

                if (event.getToolType(0) != MotionEvent.TOOL_TYPE_MOUSE) {
                    return false;
                }

                FrameLayout.LayoutParams lp =
                    (FrameLayout.LayoutParams)
                        consolePanel.getLayoutParams();

                if (event.getAction() == MotionEvent.ACTION_DOWN) {

                    downX = event.getRawX();
                    downY = event.getRawY();

                    startX = consolePanel.getLeft();
                    startY = consolePanel.getTop();

                    return true;
                }

                if (event.getAction() == MotionEvent.ACTION_MOVE) {

                    int dx = (int) (event.getRawX() - downX);
                    int dy = (int) (event.getRawY() - downY);

                    lp.gravity = Gravity.TOP | Gravity.LEFT;
                    lp.leftMargin = Math.max(0, startX + dx);
                    lp.topMargin = Math.max(0, startY + dy);

                    consolePanel.setLayoutParams(lp);

                    return true;
                }

                return event.getAction() == MotionEvent.ACTION_UP;
            }
        });

        close.setOnClickListener(v ->
            consolePanel.setVisibility(View.GONE)
        );
    }

    private void toggleConsole() {

        if (consolePanel == null) return;

        consolePanel.setVisibility(
            consolePanel.getVisibility() == View.VISIBLE
                ? View.GONE : View.VISIBLE
        );
    }

    private void runPython() {

        try {

            String code = editor.getText().toString();

            PyObject result = Python.getInstance()
                .getModule("main")
                .callAttr("run", code);

            consoleOutput.setText(result.toString());
            consolePanel.setVisibility(View.VISIBLE);

        } catch (Exception e) {

            consoleOutput.setText("ERROR:\n" + e.toString());
            consolePanel.setVisibility(View.VISIBLE);
        }
    }

    private void showFileMenu() {

        String[] items = {
            "Run main.py",
            "Show Terminal",
            "About TCL Python"
        };

        new android.app.AlertDialog.Builder(this)
            .setTitle("File")
            .setItems(items, (dialog, which) -> {

                if (which == 0) {
                    runPython();
                } else if (which == 1) {
                    consolePanel.setVisibility(View.VISIBLE);
                } else {
                    Toast.makeText(
                        this,
                        "TCL Python IDE 2.0",
                        Toast.LENGTH_SHORT
                    ).show();
                }

            })
            .show();
    }

    // Запуск по Shift + F10 при подключённой клавиатуре
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {

        if (keyCode == KeyEvent.KEYCODE_F10
            && event.isShiftPressed()) {

            runPython();
            return true;
        }

        return super.onKeyDown(keyCode, event);
    }
}
