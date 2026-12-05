
package com.tclpython;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.KeyEvent;
import android.widget.*;
import android.content.res.ColorStateList;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.chaquo.python.PyObject;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    // ==========================================
    // TCL PYTHON IDE - PYCHARM STYLE
    // ==========================================

    private final int BG = Color.rgb(43, 43, 43);
    private final int PANEL = Color.rgb(49, 51, 53);
    private final int PANEL2 = Color.rgb(60, 63, 65);
    private final int EDITOR_BG = Color.rgb(43, 43, 43);
    private final int TEXT = Color.rgb(187, 187, 187);
    private final int MUTED = Color.rgb(128, 128, 128);
    private final int BLUE = Color.rgb(55, 110, 160);
    private final int GREEN = Color.rgb(106, 171, 115);
    private final int ORANGE = Color.rgb(204, 120, 50);
    private final int PURPLE = Color.rgb(204, 120, 196);
    private final int YELLOW = Color.rgb(255, 198, 109);

    private EditText editor;
    private TextView lineNumbers;
    private TextView consoleOutput;
    private LinearLayout consolePanel;
    private FrameLayout stage;
    private boolean highlighting = false;

    private int dp(float value) {
        return (int) (value *
            getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(9), dp(4), dp(9), dp(4));
        return t;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(12);
        b.setTextColor(TEXT);
        b.setAllCaps(false);
        b.setMinHeight(dp(34));
        b.setMinimumHeight(dp(34));
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setBackgroundTintList(
            ColorStateList.valueOf(PANEL2)
        );
        return b;
    }

    private LinearLayout.LayoutParams lp(
        int width, int height
    ) {
        return new LinearLayout.LayoutParams(
            width < 0 ? width : dp(width),
            height < 0 ? height : dp(height)
        );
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

    // ==========================================
    // MAIN INTERFACE
    // ==========================================

    private void buildInterface() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        // TOP MENU

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(PANEL);

        TextView logo = text("  TCL", 17, TEXT);
        logo.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(logo, lp(-2, 44));

        TextView pythonLogo = text("Python", 15, YELLOW);
        top.addView(pythonLogo, lp(-2, 44));

        HorizontalScrollView menuScroll = new HorizontalScrollView(this);
        menuScroll.setHorizontalScrollBarEnabled(false);

        LinearLayout menus = new LinearLayout(this);
        menus.setGravity(Gravity.CENTER_VERTICAL);

        String[] menuNames = {
            "File", "Edit", "View", "Navigate",
            "Code", "Refactor", "Run", "Tools",
            "Git", "Window", "Help"
        };

        for (String name : menuNames) {
            TextView item = text(name, 12, TEXT);
            item.setPadding(dp(8), 0, dp(8), 0);
            item.setOnClickListener(v -> showMenu(name));
            menus.addView(item, lp(-2, 44));
        }

        menuScroll.addView(menus);

        top.addView(menuScroll,
            new LinearLayout.LayoutParams(0, dp(44), 1));

        root.addView(top);

        // TOOLBAR

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(PANEL);
        toolbar.setPadding(dp(5), 0, dp(5), 0);

        TextView projectName = text(
            "▾  TCL Python Project", 12, TEXT
        );

        toolbar.addView(projectName, lp(-2, 42));

        View spacer = new View(this);
        toolbar.addView(spacer,
            new LinearLayout.LayoutParams(0, 1, 1));

        TextView runConfig = text(
            "main.py  ▾", 12, TEXT
        );
        toolbar.addView(runConfig, lp(-2, 42));

        Button runButton = button("▶");
        runButton.setTextColor(GREEN);
        toolbar.addView(runButton, lp(48, 36));

        Button debugButton = button("🐞");
        toolbar.addView(debugButton, lp(48, 36));

        root.addView(toolbar);

        // MAIN WORKSPACE

        stage = new FrameLayout(this);

        LinearLayout workspace = new LinearLayout(this);
        workspace.setOrientation(LinearLayout.HORIZONTAL);

        // LEFT TOOL WINDOW BAR

        LinearLayout leftBar = new LinearLayout(this);
        leftBar.setOrientation(LinearLayout.VERTICAL);
        leftBar.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        leftBar.setBackgroundColor(Color.rgb(48, 50, 52));

        TextView projectIcon = text("▤", 22, TEXT);
        TextView searchIcon = text("⌕", 23, TEXT);
        TextView settingsIcon = text("⚙", 21, TEXT);

        leftBar.addView(projectIcon, lp(48, 48));
        leftBar.addView(searchIcon, lp(48, 48));

        View leftSpace = new View(this);
        leftBar.addView(leftSpace,
            new LinearLayout.LayoutParams(1, 0, 1));

        leftBar.addView(settingsIcon, lp(48, 48));

        workspace.addView(leftBar, lp(48, -1));

        // PROJECT PANEL

        LinearLayout projectPanel = new LinearLayout(this);
        projectPanel.setOrientation(LinearLayout.VERTICAL);
        projectPanel.setBackgroundColor(PANEL);

        LinearLayout projectHeader = new LinearLayout(this);
        projectHeader.setGravity(Gravity.CENTER_VERTICAL);

        TextView projectTitle = text("PROJECT", 11, TEXT);
        projectTitle.setTypeface(Typeface.DEFAULT_BOLD);

        projectHeader.addView(projectTitle,
            new LinearLayout.LayoutParams(0, dp(42), 1));

        TextView more = text("⋮", 20, TEXT);
        projectHeader.addView(more, lp(35, 42));

        projectPanel.addView(projectHeader);

        View separator = new View(this);
        separator.setBackgroundColor(Color.rgb(65, 65, 65));
        projectPanel.addView(separator, lp(-1, 1));

        TextView rootFolder = text(
            "▾  TCL-PYTHON", 12, TEXT
        );
        rootFolder.setTypeface(Typeface.DEFAULT_BOLD);
        projectPanel.addView(rootFolder, lp(-1, 34));

        TextView appFolder = text(
            "   ▾  app", 12, TEXT
        );
        projectPanel.addView(appFolder, lp(-1, 30));

        TextView sourceFolder = text(
            "      ▾  src", 12, TEXT
        );
        projectPanel.addView(sourceFolder, lp(-1, 30));

        TextView mainFolder = text(
            "         ▾  main", 12, TEXT
        );
        projectPanel.addView(mainFolder, lp(-1, 30));

        TextView javaFolder = text(
            "            ▸  java", 12, TEXT
        );
        projectPanel.addView(javaFolder, lp(-1, 30));

        TextView pythonFolder = text(
            "            ▸  python", 12, TEXT
        );
        projectPanel.addView(pythonFolder, lp(-1, 30));

        TextView mainFile = text(
            "      🐍  main.py", 12, YELLOW
        );
        mainFile.setBackgroundColor(Color.rgb(65, 68, 72));
        projectPanel.addView(mainFile, lp(-1, 32));

        TextView manifest = text(
            "      ◇  AndroidManifest.xml", 11, TEXT
        );
        projectPanel.addView(manifest, lp(-1, 30));

        TextView gradle = text(
            "  ▸  Gradle Scripts", 12, TEXT
        );
        projectPanel.addView(gradle, lp(-1, 32));

        workspace.addView(projectPanel, lp(175, -1));

        // EDITOR AREA

        LinearLayout editorArea = new LinearLayout(this);
        editorArea.setOrientation(LinearLayout.VERTICAL);
        editorArea.setBackgroundColor(EDITOR_BG);

        // EDITOR TAB

        LinearLayout tabs = new LinearLayout(this);
        tabs.setBackgroundColor(PANEL);
        tabs.setGravity(Gravity.CENTER_VERTICAL);

        TextView activeTab = text(
            "🐍  main.py   ×", 12, TEXT
        );
        activeTab.setBackgroundColor(EDITOR_BG);
        activeTab.setPadding(dp(14), 0, dp(14), 0);

        tabs.addView(activeTab, lp(-2, 38));

        editorArea.addView(tabs);

        // EDITOR WITH LINE NUMBERS

        LinearLayout codeArea = new LinearLayout(this);
        codeArea.setOrientation(LinearLayout.HORIZONTAL);
        codeArea.setBackgroundColor(EDITOR_BG);

        lineNumbers = text("1\n2\n3", 13, MUTED);
        lineNumbers.setGravity(Gravity.TOP | Gravity.RIGHT);
        lineNumbers.setTypeface(Typeface.MONOSPACE);
        lineNumbers.setPadding(dp(10), dp(13), dp(10), 0);
        lineNumbers.setBackgroundColor(EDITOR_BG);

        codeArea.addView(lineNumbers, lp(42, -1));

        editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setTextColor(Color.rgb(220, 220, 220));
        editor.setHintTextColor(MUTED);
        editor.setHint("# Write your Python code here");
        editor.setTextSize(13);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setPadding(dp(8), dp(13), dp(12), dp(12));
        editor.setBackgroundColor(EDITOR_BG);
        editor.setSingleLine(false);
        editor.setHorizontallyScrolling(true);
        editor.setTextIsSelectable(true);

        editor.setText(
            "def main():\n" +
            "    print(\"Hello from TCL Python!\")\n" +
            "    print(10 + 20)\n" +
            "\n" +
            "main()\n"
        );

        codeArea.addView(editor,
            new LinearLayout.LayoutParams(0, -1, 1));

        editorArea.addView(codeArea,
            new LinearLayout.LayoutParams(-1, 0, 1));

        // BOTTOM TOOL WINDOW STRIP

        LinearLayout bottomTools = new LinearLayout(this);
        bottomTools.setOrientation(LinearLayout.HORIZONTAL);
        bottomTools.setBackgroundColor(PANEL);
        bottomTools.setGravity(Gravity.CENTER_VERTICAL);

        String[] toolNames = {
            "Run", "Terminal", "Problems",
            "Python Packages", "TODO"
        };

        for (String name : toolNames) {
            TextView tool = text(name, 11, TEXT);
            bottomTools.addView(tool, lp(-2, 38));

            tool.setOnClickListener(v -> {
                if (name.equals("Terminal") || name.equals("Run")) {
                    showConsole();
                } else {
                    Toast.makeText(
                        this,
                        name + " panel will be added",
                        Toast.LENGTH_SHORT
                    ).show();
                }
            });
        }

        editorArea.addView(bottomTools);
        workspace.addView(editorArea,
            new LinearLayout.LayoutParams(0, -1, 1));

        stage.addView(workspace,
            new FrameLayout.LayoutParams(-1, -1));

        createFloatingConsole();

        root.addView(stage,
            new LinearLayout.LayoutParams(-1, 0, 1));

        // STATUS BAR

        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setBackgroundColor(Color.rgb(55, 90, 125));

        TextView statusLeft = text(
            "  TCL Python  |  Python 3.13", 10, Color.WHITE
        );

        status.addView(statusLeft,
            new LinearLayout.LayoutParams(0, dp(24), 1));

        TextView statusRight = text(
            "UTF-8   Spaces: 4   Ln 1", 10, Color.WHITE
        );

        status.addView(statusRight, lp(-2, 24));
        root.addView(status);

        setContentView(root);

        // EVENTS

        runButton.setOnClickListener(v -> runPython());

        debugButton.setOnClickListener(v ->
            Toast.makeText(
                this,
                "Debug mode will be implemented separately",
                Toast.LENGTH_SHORT
            ).show()
        );

        projectIcon.setOnClickListener(v -> {
            projectPanel.setVisibility(
                projectPanel.getVisibility() == View.VISIBLE
                    ? View.GONE : View.VISIBLE
            );
        });

        searchIcon.setOnClickListener(v ->
            Toast.makeText(
                this,
                "Search will be added",
                Toast.LENGTH_SHORT
            ).show()
        );

        settingsIcon.setOnClickListener(v ->
            Toast.makeText(
                this,
                "Settings will be added",
                Toast.LENGTH_SHORT
            ).show()
        );

        editor.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                CharSequence s, int start, int count, int after
            ) {}

            @Override
            public void onTextChanged(
                CharSequence s, int start, int before, int count
            ) {
                updateLineNumbers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
                highlightCode();
            }
        });

        updateLineNumbers(editor.getText().toString());
    }

    // ==========================================
    // LINE NUMBERS
    // ==========================================

    private void updateLineNumbers(String code) {

        if (lineNumbers == null) return;

        int count = 1;

        for (int i = 0; i < code.length(); i++) {
            if (code.charAt(i) == '\n') count++;
        }

        StringBuilder numbers = new StringBuilder();

        for (int i = 1; i <= count; i++) {
            numbers.append(i);

            if (i < count) {
                numbers.append("\n");
            }
        }

        lineNumbers.setText(numbers.toString());
    }

    // ==========================================
    // BASIC PYTHON SYNTAX HIGHLIGHTING
    // ==========================================

    private void highlightCode() {

        if (highlighting || editor == null) return;

        highlighting = true;

        try {

            String code = editor.getText().toString();
            int cursor = editor.getSelectionStart();

            SpannableStringBuilder styled =
                new SpannableStringBuilder(code);

            // Python keywords

            colorPattern(styled,
                "\\b(def|class|return|if|elif|else|for|while|" +
                "in|is|not|and|or|import|from|as|try|except|" +
                "finally|with|pass|break|continue|lambda|" +
                "yield|raise|global|nonlocal|assert|del)\\b",
                PURPLE
            );

            // Built-in functions

            colorPattern(styled,
                "\\b(print|input|len|range|str|int|float|" +
                "list|dict|tuple|set|open|super|type|self)\\b",
                YELLOW
            );

            // Strings

            colorPattern(styled,
                "\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*'",
                GREEN
            );

            // Comments

            colorPattern(styled,
                "#[^\\n]*",
                MUTED
            );

            // Numbers

            colorPattern(styled,
                "\\b[0-9]+(\\.[0-9]+)?\\b",
                ORANGE
            );

            editor.setText(styled);

            if (cursor >= 0 && cursor <= editor.length()) {
                editor.setSelection(cursor);
            }

        } catch (Exception ignored) {
        }

        highlighting = false;
    }

    private void colorPattern(
        SpannableStringBuilder text,
        String regex,
        int color
    ) {

        Matcher matcher = Pattern.compile(regex).matcher(text);

        while (matcher.find()) {
            text.setSpan(
                new ForegroundColorSpan(color),
                matcher.start(),
                matcher.end(),
                0
            );
        }
    }

    // ==========================================
    // FLOATING TERMINAL
    // ==========================================

    private void createFloatingConsole() {

        consolePanel = new LinearLayout(this);
        consolePanel.setOrientation(LinearLayout.VERTICAL);
        consolePanel.setBackground(background(
            Color.rgb(35, 36, 38), 8
        ));
        consolePanel.setElevation(dp(18));
        consolePanel.setClipToOutline(true);

        // TERMINAL HEADER

        LinearLayout titleBar = new LinearLayout(this);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        titleBar.setBackgroundColor(Color.rgb(60, 63, 65));

        TextView title = text(
            "  TERMINAL  |  Python Output", 12, TEXT
        );
        title.setTypeface(Typeface.DEFAULT_BOLD);

        titleBar.addView(title,
            new LinearLayout.LayoutParams(0, dp(42), 1));

        Button close = button("×");
        titleBar.addView(close, lp(42, 38));

        consolePanel.addView(titleBar);

        // TERMINAL OUTPUT

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        consoleOutput = text(
            "TCL Python Terminal\n" +
            "Python 3.13\n\n" +
            "Ready.\n" +
            "Press Run to execute main.py.",
            13,
            Color.rgb(210, 210, 210)
        );

        consoleOutput.setGravity(Gravity.TOP | Gravity.LEFT);
        consoleOutput.setTypeface(Typeface.MONOSPACE);
        consoleOutput.setPadding(dp(12), dp(10), dp(12), dp(10));

        scroll.addView(consoleOutput);

        consolePanel.addView(scroll,
            new LinearLayout.LayoutParams(-1, 0, 1));

        // RESIZE HANDLE

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        bottom.setBackgroundColor(Color.rgb(48, 49, 51));

        TextView resize = text("◢", 18, MUTED);
        resize.setGravity(Gravity.CENTER);
        bottom.addView(resize, lp(42, 30));

        consolePanel.addView(bottom);

        int screenWidth =
            getResources().getDisplayMetrics().widthPixels;

        int initialWidth = Math.min(
            dp(430),
            screenWidth - dp(25)
        );

        FrameLayout.LayoutParams params =
            new FrameLayout.LayoutParams(
                initialWidth,
                dp(270),
                Gravity.TOP | Gravity.RIGHT
            );

        params.setMargins(0, dp(70), dp(10), 0);

        stage.addView(consolePanel, params);

        // DRAG TERMINAL BY HEADER

        titleBar.setOnTouchListener(
            new View.OnTouchListener() {

                float downX;
                float downY;
                int startX;
                int startY;

                @Override
                public boolean onTouch(
                    View view, MotionEvent event
                ) {

                    FrameLayout.LayoutParams p =
                        (FrameLayout.LayoutParams)
                            consolePanel.getLayoutParams();

                    if (event.getAction() ==
                        MotionEvent.ACTION_DOWN) {

                        downX = event.getRawX();
                        downY = event.getRawY();

                        startX = consolePanel.getLeft();
                        startY = consolePanel.getTop();

                        p.gravity = Gravity.TOP | Gravity.LEFT;
                        p.leftMargin = startX;
                        p.topMargin = startY;
                        p.rightMargin = 0;
                        p.bottomMargin = 0;

                        consolePanel.setLayoutParams(p);

                        return true;
                    }

                    if (event.getAction() ==
                        MotionEvent.ACTION_MOVE) {

                        int dx = (int) (
                            event.getRawX() - downX
                        );

                        int dy = (int) (
                            event.getRawY() - downY
                        );

                        int maxX = Math.max(
                            0,
                            stage.getWidth() -
                            consolePanel.getWidth()
                        );

                        int maxY = Math.max(
                            0,
                            stage.getHeight() -
                            consolePanel.getHeight()
                        );

                        p.leftMargin = Math.max(
                            0,
                            Math.min(maxX, startX + dx)
                        );

                        p.topMargin = Math.max(
                            0,
                            Math.min(maxY, startY + dy)
                        );

                        consolePanel.setLayoutParams(p);

                        return true;
                    }

                    return event.getAction() ==
                        MotionEvent.ACTION_UP ||
                        event.getAction() ==
                        MotionEvent.ACTION_CANCEL;
                }
            }
        );

        // RESIZE TERMINAL

        resize.setOnTouchListener(
            new View.OnTouchListener() {

                float downX;
                float downY;
                int startWidth;
                int startHeight;

                @Override
                public boolean onTouch(
                    View view, MotionEvent event
                ) {

                    FrameLayout.LayoutParams p =
                        (FrameLayout.LayoutParams)
                            consolePanel.getLayoutParams();

                    if (event.getAction() ==
                        MotionEvent.ACTION_DOWN) {

                        downX = event.getRawX();
                        downY = event.getRawY();

                        startWidth = consolePanel.getWidth();
                        startHeight = consolePanel.getHeight();

                        return true;
                    }

                    if (event.getAction() ==
                        MotionEvent.ACTION_MOVE) {

                        int dx = (int) (
                            event.getRawX() - downX
                        );

                        int dy = (int) (
                            event.getRawY() - downY
                        );

                        int minWidth = dp(240);
                        int minHeight = dp(150);

                        int maxWidth = Math.max(
                            minWidth,
                            stage.getWidth() - p.leftMargin
                        );

                        int maxHeight = Math.max(
                            minHeight,
                            stage.getHeight() - p.topMargin
                        );

                        p.width = Math.max(
                            minWidth,
                            Math.min(maxWidth, startWidth + dx)
                        );

                        p.height = Math.max(
                            minHeight,
                            Math.min(maxHeight, startHeight + dy)
                        );

                        consolePanel.setLayoutParams(p);

                        return true;
                    }

                    return event.getAction() ==
                        MotionEvent.ACTION_UP ||
                        event.getAction() ==
                        MotionEvent.ACTION_CANCEL;
                }
            }
        );

        close.setOnClickListener(v ->
            consolePanel.setVisibility(View.GONE)
        );
    }

    private void showConsole() {
        if (consolePanel != null) {
            consolePanel.setVisibility(View.VISIBLE);
        }
    }

    // ==========================================
    // RUN PYTHON
    // ==========================================

    private void runPython() {

        try {

            String code = editor.getText().toString();

            consoleOutput.setText("Running main.py...\n\n");

            showConsole();

            PyObject result = Python.getInstance()
                .getModule("main")
                .callAttr("run", code);

            consoleOutput.setText(result.toString());

        } catch (Exception e) {

            consoleOutput.setText(
                "PYTHON ERROR:\n\n" + e.toString()
            );

            showConsole();
        }
    }

    // ==========================================
    // MENUS
    // ==========================================

    private void showMenu(String menuName) {

        String[] items;

        switch (menuName) {

            case "File":
                items = new String[] {
                    "New File",
                    "Open",
                    "Save",
                    "Save All",
                    "Run main.py",
                    "Exit"
                };
                break;

            case "Edit":
                items = new String[] {
                    "Undo",
                    "Redo",
                    "Cut",
                    "Copy",
                    "Paste",
                    "Select All"
                };
                break;

            case "View":
                items = new String[] {
                    "Project",
                    "Terminal",
                    "Editor",
                    "Appearance"
                };
                break;

            case "Run":
                items = new String[] {
                    "Run main.py",
                    "Debug main.py",
                    "Stop"
                };
                break;

            default:
                items = new String[] {
                    menuName + " tools",
                    "More features will be added"
                };
                break;
        }

        new android.app.AlertDialog.Builder(this)
            .setTitle(menuName)
            .setItems(items, (dialog, which) -> {

                String selected = items[which];

                if (selected.equals("Run main.py")) {
                    runPython();
                } else if (selected.equals("Terminal")) {
                    showConsole();
                } else if (selected.equals("Select All")) {
                    editor.selectAll();
                } else if (selected.equals("Copy")) {
                    editor.copy();
                } else if (selected.equals("Cut")) {
                    editor.cut();
                } else if (selected.equals("Paste")) {
                    editor.paste();
                } else if (selected.equals("Undo")) {
                    Toast.makeText(
                        this,
                        "Undo will be added",
                        Toast.LENGTH_SHORT
                    ).show();
                } else if (selected.equals("Save") ||
                           selected.equals("Save All")) {
                    Toast.makeText(
                        this,
                        "File saving will be connected next",
                        Toast.LENGTH_SHORT
                    ).show();
                } else {
                    Toast.makeText(
                        this,
                        selected,
                        Toast.LENGTH_SHORT
                    ).show();
                }

            })
            .show();
    }

    // ==========================================
    // KEYBOARD SHORTCUTS
    // ==========================================

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {

        if (keyCode == KeyEvent.KEYCODE_F10 &&
            event.isShiftPressed()) {

            runPython();
            return true;
        }

        if (keyCode == KeyEvent.KEYCODE_S &&
            event.isCtrlPressed()) {

            Toast.makeText(
                this,
                "Saving will be connected next",
                Toast.LENGTH_SHORT
            ).show();

            return true;
        }

        return super.onKeyDown(keyCode, event);
    }
}
