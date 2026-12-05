
package com.tclpython;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.Spannable;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(43, 43, 43);
    private final int PANEL = Color.rgb(49, 51, 53);
    private final int DARK = Color.rgb(35, 37, 39);
    private final int BORDER = Color.rgb(65, 67, 70);
    private final int TEXT = Color.rgb(187, 187, 187);
    private final int WHITE = Color.rgb(220, 220, 220);
    private final int BLUE = Color.rgb(104, 151, 187);
    private final int GREEN = Color.rgb(106, 135, 89);
    private final int ORANGE = Color.rgb(204, 120, 50);
    private final int PURPLE = Color.rgb(152, 118, 170);
    private final int YELLOW = Color.rgb(204, 167, 91);

    private FrameLayout stage;
    private LinearLayout mainLayout;
    private LinearLayout terminalPanel;

    private EditText editor;
    private TextView lineNumberView;
    private TextView terminalOutput;
    private TextView terminalTitle;

    private boolean highlighting = false;

    private float dragX;
    private float dragY;
    private float panelX;
    private float panelY;

    private float resizeX;
    private float resizeY;

    private int startWidth;
    private int startHeight;

    private int terminalWidth;
    private int terminalHeight;

    private int dp(float value) {
        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(
                width < 0 ? width : dp(width),
                height < 0 ? height : dp(height)
        );
    }

    private GradientDrawable makeBackground(
            int color,
            int radius
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private GradientDrawable makeBorder(
            int color,
            int borderColor,
            int radius
    ) {
        GradientDrawable drawable =
                makeBackground(color, radius);

        drawable.setStroke(dp(1), borderColor);
        return drawable;
    }

    private TextView makeText(
            String value,
            int size,
            int color
    ) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private TextView makeButton(String value) {
        TextView button = makeText(value, 12, TEXT);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(9), 0, dp(9), 0);
        button.setBackgroundResource(
                android.R.drawable.list_selector_background
        );
        return button;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(DARK);

        buildInterface();
    }

    private void buildInterface() {
        stage = new FrameLayout(this);
        stage.setBackgroundColor(BG);

        mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setBackgroundColor(BG);

        stage.addView(
                mainLayout,
                new FrameLayout.LayoutParams(
                        -1,
                        -1
                )
        );

        buildMenuBar();
        buildToolbar();
        buildWorkspace();
        buildBottomBar();
        buildTerminal();

        setContentView(stage);
        updateLineNumbers();
    }

    // MENU BAR

    private void buildMenuBar() {
        HorizontalScrollView scroll =
                new HorizontalScrollView(this);

        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setBackgroundColor(DARK);

        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.HORIZONTAL);

        String[] names = {
                "File", "Edit", "View", "Navigate",
                "Code", "Refactor", "Run", "Tools",
                "Git", "Window", "Help"
        };

        for (String name : names) {
            TextView item = makeButton(name);

            item.setOnClickListener(v ->
                    showMenu(name, v)
            );

            menu.addView(item, lp(-2, 42));
        }

        scroll.addView(menu);
        mainLayout.addView(scroll, lp(-1, 42));
    }

    // TOOLBAR

    private void buildToolbar() {
        LinearLayout toolbar = new LinearLayout(this);

        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(8), 0, dp(8), 0);
        toolbar.setBackgroundColor(PANEL);

        TextView project = makeText(
                "  TCL Python  ▾",
                13,
                WHITE
        );

        toolbar.addView(project, lp(-2, 44));

        View separator = new View(this);
        separator.setBackgroundColor(BORDER);

        LinearLayout.LayoutParams separatorParams =
                lp(1, 25);

        separatorParams.setMargins(
                dp(8), 0, dp(8), 0
        );

        toolbar.addView(separator, separatorParams);

        TextView config = makeText(
                "main.py  ▾",
                12,
                TEXT
        );

        toolbar.addView(config, lp(-2, 44));

        View spacer = new View(this);

        toolbar.addView(
                spacer,
                new LinearLayout.LayoutParams(0, 1, 1)
        );

        TextView run = makeButton("▶");
        run.setTextColor(GREEN);

        run.setOnClickListener(v -> runPython());

        toolbar.addView(run, lp(42, 42));

        TextView debug = makeButton("🐞");

        debug.setOnClickListener(v ->
                toast("Отладчик пока не реализован")
        );

        toolbar.addView(debug, lp(42, 42));

        TextView more = makeButton("⋮");

        more.setOnClickListener(v ->
                showMenu("Run", v)
        );

        toolbar.addView(more, lp(36, 42));

        mainLayout.addView(toolbar, lp(-1, 46));
    }

    // WORKSPACE

    private void buildWorkspace() {
        LinearLayout workspace = new LinearLayout(this);

        workspace.setOrientation(LinearLayout.HORIZONTAL);
        workspace.setBackgroundColor(BG);

        buildProjectPanel(workspace);
        buildEditor(workspace);

        mainLayout.addView(
                workspace,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1
                )
        );
    }

    // PROJECT PANEL

    private void buildProjectPanel(LinearLayout workspace) {
        LinearLayout project = new LinearLayout(this);

        project.setOrientation(LinearLayout.VERTICAL);
        project.setBackgroundColor(DARK);

        TextView title = makeText(
                "  Project",
                12,
                WHITE
        );

        title.setTypeface(null, Typeface.BOLD);

        project.addView(title, lp(-1, 38));

        View divider = new View(this);
        divider.setBackgroundColor(BORDER);

        project.addView(divider, lp(-1, 1));

        addProjectItem(project, "▾  TCLPython", WHITE);
        addProjectItem(project, "   ▾  app", TEXT);
        addProjectItem(project, "      ▾  src", TEXT);
        addProjectItem(project, "         ▾  main", TEXT);
        addProjectItem(project, "            ▾  java", TEXT);
        addProjectItem(project, "               ▾  com.tclpython", TEXT);
        addProjectItem(project, "                  MainActivity.java", BLUE);
        addProjectItem(project, "            ▾  python", TEXT);
        addProjectItem(project, "               🐍 main.py", GREEN);
        addProjectItem(project, "            ▾  res", TEXT);
        addProjectItem(project, "   ▾  Gradle Scripts", TEXT);
        addProjectItem(project, "      build.gradle", TEXT);

        workspace.addView(
                project,
                new LinearLayout.LayoutParams(
                        dp(205),
                        -1
                )
        );

        View border = new View(this);
        border.setBackgroundColor(BORDER);

        workspace.addView(border, lp(1, -1));
    }

    private void addProjectItem(
            LinearLayout parent,
            String name,
            int color
    ) {
        TextView item = makeText(name, 11, color);

        item.setPadding(dp(7), 0, dp(2), 0);
        item.setSingleLine(true);

        item.setOnClickListener(v -> {
            if (name.contains("main.py")) {
                editor.setText(
                        "print(\"Hello, TCL Python!\")\n\n"
                                + "name = \"Python\"\n"
                                + "print(\"Hello\", name)"
                );
            }
        });

        parent.addView(item, lp(-1, 29));
    }

    // EDITOR

    private void buildEditor(LinearLayout workspace) {
        LinearLayout editorArea = new LinearLayout(this);

        editorArea.setOrientation(LinearLayout.VERTICAL);
        editorArea.setBackgroundColor(BG);

        buildEditorTabs(editorArea);

        LinearLayout codeRow = new LinearLayout(this);
        codeRow.setOrientation(LinearLayout.HORIZONTAL);
        codeRow.setBackgroundColor(BG);

        LinearLayout numbers = new LinearLayout(this);
        numbers.setOrientation(LinearLayout.VERTICAL);
        numbers.setPadding(0, dp(8), 0, 0);
        numbers.setBackgroundColor(BG);

        lineNumberView = makeText("1", 13, Color.GRAY);
        lineNumberView.setTypeface(Typeface.MONOSPACE);
        lineNumberView.setGravity(
                Gravity.TOP | Gravity.RIGHT
        );
        lineNumberView.setPadding(0, 0, dp(12), 0);

        numbers.addView(lineNumberView, lp(-1, -1));

        codeRow.addView(numbers, lp(43, -1));

        editor = new EditText(this);

        editor.setTextColor(WHITE);
        editor.setTextSize(14);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setGravity(Gravity.TOP | Gravity.LEFT);

        editor.setPadding(
                dp(8),
                dp(8),
                dp(12),
                dp(12)
        );

        editor.setBackgroundColor(Color.TRANSPARENT);

        editor.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                        | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        );

        editor.setSingleLine(false);
        editor.setHorizontallyScrolling(true);

        editor.setText(
                "print(\"Hello, TCL Python!\")\n\n"
                        + "name = \"Python\"\n"
                        + "print(\"Hello\", name)\n"
        );

        editor.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {}

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                updateLineNumbers();
            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (!highlighting) {
                    highlighting = true;
                    highlightCode(editable);
                    highlighting = false;
                }
            }
        });

        codeRow.addView(
                editor,
                new LinearLayout.LayoutParams(
                        0,
                        -1,
                        1
                )
        );

        editorArea.addView(
                codeRow,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1
                )
        );

        workspace.addView(
                editorArea,
                new LinearLayout.LayoutParams(
                        0,
                        -1,
                        1
                )
        );
    }

    private void buildEditorTabs(LinearLayout editorArea) {
        HorizontalScrollView scroll =
                new HorizontalScrollView(this);

        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setBackgroundColor(DARK);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);

        TextView tab = makeText(
                "🐍  main.py     ×",
                12,
                WHITE
        );

        tab.setGravity(Gravity.CENTER);
        tab.setPadding(dp(12), 0, dp(12), 0);
        tab.setBackgroundColor(BG);

        tabs.addView(tab, lp(-2, 38));

        scroll.addView(tabs);

        editorArea.addView(scroll, lp(-1, 38));

        View divider = new View(this);
        divider.setBackgroundColor(BORDER);

        editorArea.addView(divider, lp(-1, 1));
    }

    // LINE NUMBERS

    private void updateLineNumbers() {
        if (editor == null || lineNumberView == null) {
            return;
        }

        int count = editor.getLineCount();

        StringBuilder numbers = new StringBuilder();

        for (int i = 1; i <= count; i++) {
            numbers.append(i);

            if (i < count) {
                numbers.append("\n");
            }
        }

        lineNumberView.setText(numbers.toString());
    }

    // SYNTAX HIGHLIGHTING

    private void highlightCode(Editable editable) {
        ForegroundColorSpan[] spans =
                editable.getSpans(
                        0,
                        editable.length(),
                        ForegroundColorSpan.class
                );

        for (ForegroundColorSpan span : spans) {
            editable.removeSpan(span);
        }

        applyPattern(
                editable,
                "\\b(def|class|return|if|else|elif|for|while|"
                        + "in|import|from|as|try|except|finally|"
                        + "with|pass|break|continue|and|or|not|"
                        + "is|lambda|yield|raise|global|nonlocal)\\b",
                PURPLE
        );

        applyPattern(
                editable,
                "\\b(True|False|None)\\b",
                ORANGE
        );

        applyPattern(
                editable,
                "\\b(print|len|range|str|int|float|list|dict|"
                        + "set|tuple|open|input|type|super)\\b",
                BLUE
        );

        applyPattern(
                editable,
                "\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*'",
                GREEN
        );

        applyPattern(
                editable,
                "#[^\\n]*",
                Color.rgb(128, 128, 128)
        );

        applyPattern(
                editable,
                "\\b[0-9]+(\\.[0-9]+)?\\b",
                YELLOW
        );
    }

    private void applyPattern(
            Editable editable,
            String expression,
            int color
    ) {
        Pattern pattern = Pattern.compile(expression);
        Matcher matcher = pattern.matcher(editable);

        while (matcher.find()) {
            editable.setSpan(
                    new ForegroundColorSpan(color),
                    matcher.start(),
                    matcher.end(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
    }

    // BOTTOM BAR

    private void buildBottomBar() {
        HorizontalScrollView scroll =
                new HorizontalScrollView(this);

        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setBackgroundColor(DARK);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);

        String[] items = {
                "Problems",
                "Run",
                "Debug",
                "Terminal",
                "Python Packages",
                "TODO",
                "Services"
        };

        for (String name : items) {
            TextView button = makeButton(name);

            button.setOnClickListener(v -> {
                if (name.equals("Terminal")
                        || name.equals("Run")) {
                    showTerminal();
                } else {
                    toast(name + " пока не реализован");
                }
            });

            bottom.addView(button, lp(-2, 39));
        }

        scroll.addView(bottom);
        mainLayout.addView(scroll, lp(-1, 39));
    }

    // FLOATING TERMINAL

    private void buildTerminal() {
        terminalPanel = new LinearLayout(this);

        terminalPanel.setOrientation(LinearLayout.VERTICAL);
        terminalPanel.setBackground(
                makeBorder(DARK, BORDER, 7)
        );
        terminalPanel.setElevation(dp(12));

        terminalWidth = dp(430);
        terminalHeight = dp(270);

        LinearLayout titleBar = new LinearLayout(this);

        titleBar.setOrientation(LinearLayout.HORIZONTAL);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        titleBar.setPadding(dp(10), 0, dp(5), 0);
        titleBar.setBackgroundColor(PANEL);

        terminalTitle = makeText("Terminal", 12, WHITE);
        terminalTitle.setTypeface(null, Typeface.BOLD);

        titleBar.addView(
                terminalTitle,
                new LinearLayout.LayoutParams(
                        0,
                        -1,
                        1
                )
        );

        TextView minimize = makeButton("—");

        minimize.setOnClickListener(v ->
                terminalPanel.setVisibility(View.GONE)
        );

        titleBar.addView(minimize, lp(35, 38));

        TextView close = makeButton("×");

        close.setOnClickListener(v ->
                terminalPanel.setVisibility(View.GONE)
        );

        titleBar.addView(close, lp(35, 38));

        terminalPanel.addView(titleBar, lp(-1, 39));

        // DRAG TERMINAL

        titleBar.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {

                case MotionEvent.ACTION_DOWN:
                    dragX = event.getRawX();
                    dragY = event.getRawY();

                    panelX = terminalPanel.getX();
                    panelY = terminalPanel.getY();

                    return true;

                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - dragX;
                    float dy = event.getRawY() - dragY;

                    float maxX = Math.max(
                            0,
                            stage.getWidth()
                                    - terminalPanel.getWidth()
                    );

                    float maxY = Math.max(
                            0,
                            stage.getHeight()
                                    - terminalPanel.getHeight()
                    );

                    terminalPanel.setX(
                            Math.max(
                                    0,
                                    Math.min(maxX, panelX + dx)
                            )
                    );

                    terminalPanel.setY(
                            Math.max(
                                    0,
                                    Math.min(maxY, panelY + dy)
                            )
                    );

                    return true;
            }

            return true;
        });

        View divider = new View(this);
        divider.setBackgroundColor(BORDER);

        terminalPanel.addView(divider, lp(-1, 1));

        ScrollView outputScroll = new ScrollView(this);

        terminalOutput = makeText(
                "TCL Python Terminal\nReady.\n",
                12,
                TEXT
        );

        terminalOutput.setTypeface(Typeface.MONOSPACE);
        terminalOutput.setGravity(
                Gravity.TOP | Gravity.LEFT
        );
        terminalOutput.setTextIsSelectable(true);

        outputScroll.addView(terminalOutput);

        terminalPanel.addView(
                outputScroll,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1
                )
        );

        TextView resize = makeText("◢", 17, TEXT);

        resize.setGravity(
                Gravity.RIGHT | Gravity.CENTER_VERTICAL
        );

        resize.setPadding(0, 0, dp(8), 0);
        resize.setBackgroundColor(PANEL);

        terminalPanel.addView(resize, lp(-1, 28));

        // RESIZE TERMINAL

        resize.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {

                case MotionEvent.ACTION_DOWN:
                    resizeX = event.getRawX();
                    resizeY = event.getRawY();

                    startWidth = terminalPanel.getWidth();
                    startHeight = terminalPanel.getHeight();

                    return true;

                case MotionEvent.ACTION_MOVE:
                    int width = startWidth
                            + (int) (event.getRawX() - resizeX);

                    int height = startHeight
                            + (int) (event.getRawY() - resizeY);

                    int minWidth = dp(260);
                    int minHeight = dp(160);

                    int maxWidth = Math.max(
                            minWidth,
                            stage.getWidth()
                    );

                    int maxHeight = Math.max(
                            minHeight,
                            stage.getHeight()
                    );

                    terminalWidth = Math.max(
                            minWidth,
                            Math.min(maxWidth, width)
                    );

                    terminalHeight = Math.max(
                            minHeight,
                            Math.min(maxHeight, height)
                    );

                    ViewGroup.LayoutParams params =
                            terminalPanel.getLayoutParams();

                    params.width = terminalWidth;
                    params.height = terminalHeight;

                    terminalPanel.setLayoutParams(params);

                    return true;
            }

            return true;
        });

        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(
                        terminalWidth,
                        terminalHeight,
                        Gravity.TOP | Gravity.RIGHT
                );

        params.setMargins(0, dp(75), dp(12), 0);

        stage.addView(terminalPanel, params);
    }

    private void showTerminal() {
        terminalPanel.setVisibility(View.VISIBLE);
        terminalPanel.bringToFront();
    }

    // RUN PYTHON

    private void runPython() {
        showTerminal();

        String code = editor.getText().toString();

        terminalTitle.setText("Run: main.py");
        terminalOutput.setText("Starting Python...\n");

        try {
            if (!Python.isStarted()) {
                Python.start(new AndroidPlatform(this));
            }

            String result = Python.getInstance()
                    .getModule("main")
                    .callAttr("run", code)
                    .toString();

            terminalOutput.setText(
                    ">>> Running main.py\n\n"
                            + result
                            + "\n\nProcess finished."
            );

        } catch (Exception e) {
            terminalOutput.setText(
                    "Python execution error:\n"
                            + e.toString()
            );
        }
    }

    // COPY

    private void copySelectedText() {
        int start = editor.getSelectionStart();
        int end = editor.getSelectionEnd();

        if (start < 0 || end < 0 || start == end) {
            toast("Сначала выдели текст");
            return;
        }

        String selected = editor.getText()
                .subSequence(
                        Math.min(start, end),
                        Math.max(start, end)
                )
                .toString();

        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(
                        Context.CLIPBOARD_SERVICE
                );

        ClipData clip = ClipData.newPlainText(
                "Python code",
                selected
        );

        clipboard.setPrimaryClip(clip);

        toast("Текст скопирован");
    }

    // PASTE

    private void pasteText() {
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(
                        Context.CLIPBOARD_SERVICE
                );

        if (clipboard == null
                || !clipboard.hasPrimaryClip()) {
            return;
        }

        ClipData.Item item = clipboard
                .getPrimaryClip()
                .getItemAt(0);

        CharSequence pasted = item.coerceToText(this);

        int start = Math.max(0, editor.getSelectionStart());
        int end = Math.max(0, editor.getSelectionEnd());

        editor.getText().replace(
                Math.min(start, end),
                Math.max(start, end),
                pasted
        );
    }

    // MENUS

    private void showMenu(String menuName, View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);

        if (menuName.equals("File")) {
            popup.getMenu().add("New File");
            popup.getMenu().add("Open");
            popup.getMenu().add("Save");
            popup.getMenu().add("Save All");

        } else if (menuName.equals("Edit")) {
            popup.getMenu().add("Copy");
            popup.getMenu().add("Paste");
            popup.getMenu().add("Select All");
            popup.getMenu().add("Undo");

        } else if (menuName.equals("Run")) {
            popup.getMenu().add("Run 'main.py'");
            popup.getMenu().add("Debug");

        } else {
            popup.getMenu().add("Settings");
            popup.getMenu().add("About TCL Python");
        }

        popup.setOnMenuItemClickListener(item -> {
            String name = item.getTitle().toString();

            switch (name) {

                case "Copy":
                    copySelectedText();
                    break;

                case "Paste":
                    pasteText();
                    break;

                case "Select All":
                    editor.selectAll();
                    break;

                case "Run 'main.py'":
                    runPython();
                    break;

                case "Save":
                case "Save All":
                case "Open":
                case "New File":
                    toast(name + " пока не реализовано");
                    break;

                case "Debug":
                    toast("Отладчик пока не реализован");
                    break;

                case "About TCL Python":
                    new AlertDialog.Builder(this)
                            .setTitle("TCL Python")
                            .setMessage(
                                    "Python IDE for Android\n"
                                            + "Darcula interface"
                            )
                            .setPositiveButton("OK", null)
                            .show();
                    break;

                default:
                    toast(name + " пока не реализовано");
                    break;
            }

            return true;
        });

        popup.show();
    }

    // TOAST

    private void toast(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
