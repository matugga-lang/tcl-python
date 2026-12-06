
package com.tclpython;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.Spannable;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    // ==========================================
    // COLORS - DARCULA
    // ==========================================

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

    // ==========================================
    // INTERFACE
    // ==========================================

    private FrameLayout stage;
    private LinearLayout root;

    private LinearLayout projectPanel;
    private LinearLayout editorPanel;
    private LinearLayout terminalPanel;
    private LinearLayout tabsPanel;

    private LinearLayout editorRow;

    private EditText editor;

    private TextView terminalOutput;
    private TextView fileTitle;

    private LineNumberView lineNumberView;
    private MiniMapView miniMapView;

    // ==========================================
    // FILE SYSTEM
    // ==========================================

    private Uri projectUri;
    private Uri currentDirectoryUri;
    private Uri currentFileUri;

    private final List<OpenTab> openTabs = new ArrayList<>();

    private int selectedTab = -1;

    private static class OpenTab {
        Uri uri;
        String name;
        String content;

        OpenTab(Uri uri, String name, String content) {
            this.uri = uri;
            this.name = name;
            this.content = content;
        }
    }

    // ==========================================
    // STATE
    // ==========================================

    private boolean loadingText = false;
    private boolean modified = false;
    private boolean terminalVisible = false;

    private float dragStartX;
    private float dragStartY;
    private float terminalStartX;
    private float terminalStartY;

    // ==========================================
    // HELPERS
    // ==========================================

    private int dp(float value) {
        return (int) (
                value * getResources().getDisplayMetrics().density
                        + 0.5f
        );
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(
                w < 0 ? w : dp(w),
                h < 0 ? h : dp(h)
        );
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private GradientDrawable outlined(int color, int stroke) {
        GradientDrawable d = shape(color, 5);
        d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private TextView button(String value) {
        TextView t = text(value, 12, TEXT);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(9), 0, dp(9), 0);
        t.setBackgroundResource(
                android.R.drawable.list_selector_background
        );
        return t;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    // ==========================================
    // START
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(DARK);
        getWindow().setNavigationBarColor(DARK);

        buildInterface();
        loadSavedProject();
    }

    // ==========================================
    // MAIN INTERFACE
    // ==========================================

    private void buildInterface() {
        stage = new FrameLayout(this);
        stage.setBackgroundColor(BG);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        stage.addView(
                root,
                new FrameLayout.LayoutParams(-1, -1)
        );

        buildMenu();
        buildToolbar();
        buildWorkspace();
        buildTerminal();
        buildStatusBar();

        setContentView(stage);

        terminalPanel.setVisibility(View.GONE);
    }

    // ==========================================
    // MENU
    // ==========================================

    private void buildMenu() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setBackgroundColor(DARK);

        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.HORIZONTAL);

        String[] names = {
                "File", "Edit", "View", "Navigate",
                "Code", "Run", "Tools", "Window", "Help"
        };

        for (String name : names) {
            TextView item = button(name);
            item.setOnClickListener(v -> showMenu(name, v));
            menu.addView(item, lp(-2, 40));
        }

        scroll.addView(menu);
        root.addView(scroll, lp(-1, 40));
    }

    private void showMenu(String name, View anchor) {
        android.widget.PopupMenu popup =
                new android.widget.PopupMenu(this, anchor);

        switch (name) {
            case "File":
                popup.getMenu().add("New Python File");
                popup.getMenu().add("New Folder");
                popup.getMenu().add("Open Project");
                popup.getMenu().add("Save");
                break;

            case "Edit":
                popup.getMenu().add("Copy");
                popup.getMenu().add("Paste");
                popup.getMenu().add("Select All");
                break;

            case "View":
                popup.getMenu().add("Project");
                popup.getMenu().add("Terminal");
                break;

            case "Run":
                popup.getMenu().add("Run");
                break;

            case "Navigate":
                popup.getMenu().add("Go to line");
                popup.getMenu().add("Next tab");
                popup.getMenu().add("Previous tab");
                break;

            case "Tools":
                popup.getMenu().add("Python Packages");
                popup.getMenu().add("Settings");
                break;

            default:
                popup.getMenu().add("About TCL Python");
                break;
        }

        popup.setOnMenuItemClickListener(item -> {
            handleMenuAction(item.getTitle().toString());
            return true;
        });

        popup.show();
    }

    private void handleMenuAction(String action) {
        switch (action) {
            case "New Python File":
                createFile();
                break;

            case "New Folder":
                createFolder();
                break;

            case "Open Project":
                chooseProject();
                break;

            case "Save":
                saveCurrentFile();
                break;

            case "Copy":
                copyText();
                break;

            case "Paste":
                pasteText();
                break;

            case "Select All":
                editor.selectAll();
                break;

            case "Project":
                projectPanel.setVisibility(
                        projectPanel.getVisibility() == View.VISIBLE
                                ? View.GONE : View.VISIBLE
                );
                break;

            case "Terminal":
                toggleTerminal();
                break;

            case "Run":
                runPython();
                break;

            case "Go to line":
                goToLine();
                break;

            case "Next tab":
                switchTab(1);
                break;

            case "Previous tab":
                switchTab(-1);
                break;

            case "Python Packages":
                showPackagesInfo();
                break;

            case "Settings":
                showSettings();
                break;

            case "About TCL Python":
                new AlertDialog.Builder(this)
                        .setTitle("TCL Python IDE")
                        .setMessage(
                                "TCL Python IDE 2.0\n"
                                        + "Python development for Android."
                        )
                        .setPositiveButton("OK", null)
                        .show();
                break;
        }
    }

    // ==========================================
    // TOOLBAR
    // ==========================================

    private void buildToolbar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), 0, dp(8), 0);
        bar.setBackgroundColor(PANEL);

        TextView logo = text("  TCL Python", 14, WHITE);
        logo.setTypeface(null, Typeface.BOLD);

        bar.addView(logo, lp(-2, 46));

        View spacer = new View(this);

        bar.addView(spacer, new LinearLayout.LayoutParams(
                0, 1, 1
        ));

        TextView newFile = button("+");
        newFile.setTextColor(BLUE);
        newFile.setOnClickListener(v -> createFile());
        bar.addView(newFile, lp(38, 42));

        TextView save = button("Save");
        save.setOnClickListener(v -> saveCurrentFile());
        bar.addView(save, lp(-2, 42));

        TextView run = button("▶");
        run.setTextColor(GREEN);
        run.setOnClickListener(v -> runPython());
        bar.addView(run, lp(42, 42));

        TextView terminal = button("▣");
        terminal.setOnClickListener(v -> toggleTerminal());
        bar.addView(terminal, lp(42, 42));

        root.addView(bar, lp(-1, 46));
    }

    // ==========================================
    // WORKSPACE
    // ==========================================

    private void buildWorkspace() {
        LinearLayout workspace = new LinearLayout(this);
        workspace.setOrientation(LinearLayout.HORIZONTAL);
        workspace.setBackgroundColor(BG);

        projectPanel = new LinearLayout(this);
        projectPanel.setOrientation(LinearLayout.VERTICAL);
        projectPanel.setBackgroundColor(DARK);

        buildProjectPanel();

        workspace.addView(projectPanel, new LinearLayout.LayoutParams(
                dp(205), -1
        ));

        View divider = new View(this);
        divider.setBackgroundColor(BORDER);

        workspace.addView(divider, lp(1, -1));

        editorPanel = new LinearLayout(this);
        editorPanel.setOrientation(LinearLayout.VERTICAL);
        editorPanel.setBackgroundColor(BG);

        buildEditor();

        workspace.addView(editorPanel, new LinearLayout.LayoutParams(
                0, -1, 1
        ));

        root.addView(workspace, new LinearLayout.LayoutParams(
                -1, 0, 1
        ));
    }

    // ==========================================
    // PROJECT PANEL
    // ==========================================

    private void buildProjectPanel() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), 0, dp(5), 0);
        header.setBackgroundColor(PANEL);

        TextView title = text("PROJECT", 11, WHITE);
        title.setTypeface(null, Typeface.BOLD);

        header.addView(title, new LinearLayout.LayoutParams(
                0, dp(38), 1
        ));

        TextView plus = button("+");
        plus.setOnClickListener(v -> createFile());
        header.addView(plus, lp(34, 34));

        TextView folder = button("▣");
        folder.setOnClickListener(v -> createFolder());
        header.addView(folder, lp(34, 34));

        projectPanel.addView(header, lp(-1, 38));

        ScrollView scroll = new ScrollView(this);

        LinearLayout tree = new LinearLayout(this);
        tree.setOrientation(LinearLayout.VERTICAL);
        tree.setPadding(0, dp(5), 0, dp(10));

        scroll.addView(tree);

        projectPanel.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1
        ));

        TextView open = button("+ Open project folder");
        open.setTextColor(BLUE);
        open.setOnClickListener(v -> chooseProject());

        projectPanel.addView(open, lp(-1, 42));
    }

    private LinearLayout getTreeContainer() {
        ScrollView scroll = (ScrollView) projectPanel.getChildAt(1);
        return (LinearLayout) scroll.getChildAt(0);
    }

    private void refreshProjectTree() {
        LinearLayout tree = getTreeContainer();
        tree.removeAllViews();

        if (projectUri == null) {
            TextView empty = text(
                    "  No project opened\n\n  Open a folder to begin.",
                    12,
                    TEXT
            );

            empty.setGravity(Gravity.TOP);
            empty.setPadding(dp(8), dp(12), dp(5), 0);

            tree.addView(empty, lp(-1, 90));
            return;
        }

        TextView rootItem = text(
                "▾  " + getDisplayName(projectUri),
                12,
                WHITE
        );

        rootItem.setTypeface(null, Typeface.BOLD);
        rootItem.setPadding(dp(8), 0, 0, 0);

        tree.addView(rootItem, lp(-1, 32));

        addDirectoryContents(tree, projectUri, 1);
    }

    private void addDirectoryContents(
            LinearLayout parent,
            Uri directory,
            int depth
    ) {
        if (depth > 3) return;

        List<Uri> children = listChildren(directory);

        for (Uri child : children) {
            String name = getDisplayName(child);
            boolean folder = isDirectory(child);

            TextView item = text(
                    (folder ? "▸  📁 " : "   🐍 ") + name,
                    11,
                    folder ? TEXT : BLUE
            );

            item.setSingleLine(true);
            item.setPadding(dp(8 + depth * 8), 0, dp(3), 0);

            item.setOnClickListener(v -> {
                if (folder) {
                    currentDirectoryUri = child;
                    refreshProjectTree();
                } else {
                    openFile(child);
                }
            });

            item.setOnLongClickListener(v -> {
                showFileActions(child, folder);
                return true;
            });

            parent.addView(item, lp(-1, 29));

            if (folder && depth < 2) {
                addDirectoryContents(parent, child, depth + 1);
            }
        }
    }

    private Uri documentUri(Uri uri) {
        if (projectUri != null && uri.equals(projectUri)) {
            String id = DocumentsContract.getTreeDocumentId(projectUri);

            return DocumentsContract.buildDocumentUriUsingTree(
                    projectUri,
                    id
            );
        }

        return uri;
    }

    private List<Uri> listChildren(Uri directory) {
        List<Uri> result = new ArrayList<>();

        try {
            String documentId = DocumentsContract.getDocumentId(
                    documentUri(directory)
            );

            Uri childrenUri =
                    DocumentsContract.buildChildDocumentsUriUsingTree(
                            projectUri,
                            documentId
                    );

            String[] columns = {
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID
            };

            try (Cursor cursor = getContentResolver().query(
                    childrenUri,
                    columns,
                    null,
                    null,
                    null
            )) {
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        String id = cursor.getString(0);

                        Uri child =
                                DocumentsContract.buildDocumentUriUsingTree(
                                        projectUri,
                                        id
                                );

                        result.add(child);
                    }
                }
            }

        } catch (Exception e) {
            toast("Не удалось прочитать папку");
        }

        return result;
    }

    private boolean isDirectory(Uri uri) {
        try {
            String type = getContentResolver().getType(
                    documentUri(uri)
            );

            return DocumentsContract.Document.MIME_TYPE_DIR.equals(type);

        } catch (Exception e) {
            return false;
        }
    }

    private String getDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(
                documentUri(uri),
                new String[]{
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME
                },
                null,
                null,
                null
        )) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(0);
            }

        } catch (Exception ignored) {
        }

        return "Unknown";
    }

    private void showFileActions(Uri uri, boolean folder) {
        String[] actions = {
                "Open",
                "Rename",
                "Delete"
        };

        new AlertDialog.Builder(this)
                .setTitle(getDisplayName(uri))
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        if (folder) {
                            currentDirectoryUri = uri;
                            refreshProjectTree();
                        } else {
                            openFile(uri);
                        }
                    } else if (which == 1) {
                        renameItem(uri);
                    } else {
                        deleteItem(uri);
                    }
                })
                .show();
    }

    // ==========================================
    // OPEN PROJECT
    // ==========================================

    private void chooseProject() {
        Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT_TREE
        );

        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        );

        startActivityForResult(intent, 100);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100
                && resultCode == RESULT_OK
                && data != null) {

            Uri uri = data.getData();

            try {
                getContentResolver().takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                );

                projectUri = uri;
                currentDirectoryUri = uri;

                openTabs.clear();
                selectedTab = -1;
                currentFileUri = null;
                modified = false;

                loadingText = true;
                editor.setText("");
                loadingText = false;

                fileTitle.setText("No file opened");

                getPreferences(MODE_PRIVATE)
                        .edit()
                        .putString("project_uri", uri.toString())
                        .apply();

                refreshProjectTree();
                refreshTabs();
                refreshEditorHelpers();

                toast("Project opened");

            } catch (Exception e) {
                toast("Не удалось открыть проект");
            }
        }
    }

    private void loadSavedProject() {
        String saved = getPreferences(MODE_PRIVATE)
                .getString("project_uri", null);

        if (saved == null) {
            refreshProjectTree();
            return;
        }

        try {
            projectUri = Uri.parse(saved);
            currentDirectoryUri = projectUri;

            Uri rootDocument = documentUri(projectUri);

            try (Cursor cursor = getContentResolver().query(
                    rootDocument,
                    new String[]{
                            DocumentsContract.Document.COLUMN_DOCUMENT_ID
                    },
                    null,
                    null,
                    null
            )) {
                if (cursor == null || !cursor.moveToFirst()) {
                    throw new Exception("Project unavailable");
                }
            }

            refreshProjectTree();

        } catch (Exception e) {
            projectUri = null;
            currentDirectoryUri = null;
            refreshProjectTree();
        }
    }

    // ==========================================
    // CREATE FILE
    // ==========================================

    private void createFile() {
        if (projectUri == null) {
            toast("Сначала открой проект");
            return;
        }

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("example.py");

        new AlertDialog.Builder(this)
                .setTitle("New Python File")
                .setView(input)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) return;

                    if (!name.endsWith(".py")) {
                        name += ".py";
                    }

                    createDocument(
                            currentDirectoryUri,
                            "text/x-python",
                            name
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createFolder() {
        if (projectUri == null) {
            toast("Сначала открой проект");
            return;
        }

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("folder_name");

        new AlertDialog.Builder(this)
                .setTitle("New Folder")
                .setView(input)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (!name.isEmpty()) {
                        createDocument(
                                currentDirectoryUri,
                                DocumentsContract.Document.MIME_TYPE_DIR,
                                name
                        );
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createDocument(
            Uri directory,
            String mime,
            String name
    ) {
        try {
            String parentId = DocumentsContract.getDocumentId(
                    documentUri(directory)
            );

            Uri result = DocumentsContract.createDocument(
                    getContentResolver(),
                    DocumentsContract.buildDocumentUriUsingTree(
                            projectUri,
                            parentId
                    ),
                    mime,
                    name
            );

            if (result != null) {
                refreshProjectTree();

                if (!DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    openFile(result);
                } else {
                    toast("Folder created");
                }
            }

        } catch (Exception e) {
            toast("Не удалось создать файл или папку");
        }
    }

    // ==========================================
    // OPEN FILE
    // ==========================================

    private void openFile(Uri uri) {
        for (int i = 0; i < openTabs.size(); i++) {
            if (openTabs.get(i).uri.equals(uri)) {
                selectTab(i);
                return;
            }
        }

        try {
            String content = readFile(uri);
            String name = getDisplayName(uri);

            openTabs.add(new OpenTab(uri, name, content));
            selectTab(openTabs.size() - 1);

        } catch (Exception e) {
            toast("Не удалось открыть файл");
        }
    }

    private String readFile(Uri uri) throws Exception {
        StringBuilder result = new StringBuilder();

        try (
                InputStream input =
                        getContentResolver().openInputStream(uri);

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(input, "UTF-8")
                )
        ) {
            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line).append("\n");
            }
        }

        return result.toString();
    }

    // ==========================================
    // SAVE FILE
    // ==========================================

    private void saveCurrentFile() {
        if (selectedTab < 0 || selectedTab >= openTabs.size()) {
            toast("Нет открытого файла");
            return;
        }

        OpenTab tab = openTabs.get(selectedTab);

        try {
            String content = editor.getText().toString();

            try (OutputStream output =
                         getContentResolver().openOutputStream(
                                 tab.uri,
                                 "wt"
                         )) {

                if (output == null) {
                    throw new Exception("Output stream unavailable");
                }

                output.write(content.getBytes("UTF-8"));
                output.flush();
            }

            tab.content = content;
            modified = false;

            updateFileTitle();
            toast("File saved");

        } catch (Exception e) {
            toast("Ошибка сохранения файла");
        }
    }

    // ==========================================
    // RENAME
    // ==========================================

    private void renameItem(Uri uri) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(getDisplayName(uri));

        new AlertDialog.Builder(this)
                .setTitle("Rename")
                .setView(input)
                .setPositiveButton("Rename", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) return;

                    try {
                        Uri newUri =
                                DocumentsContract.renameDocument(
                                        getContentResolver(),
                                        uri,
                                        name
                                );

                        if (newUri != null) {
                            for (OpenTab tab : openTabs) {
                                if (tab.uri.equals(uri)) {
                                    tab.uri = newUri;
                                    tab.name = name;
                                }
                            }

                            refreshProjectTree();
                            refreshTabs();
                            updateFileTitle();

                            toast("Renamed");
                        }

                    } catch (Exception e) {
                        toast("Не удалось переименовать");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==========================================
    // DELETE
    // ==========================================

    private void deleteItem(Uri uri) {
        new AlertDialog.Builder(this)
                .setTitle("Delete?")
                .setMessage("Удалить " + getDisplayName(uri) + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    try {
                        DocumentsContract.deleteDocument(
                                getContentResolver(),
                                uri
                        );

                        for (int i = openTabs.size() - 1; i >= 0; i--) {
                            if (openTabs.get(i).uri.equals(uri)) {
                                openTabs.remove(i);
                            }
                        }

                        if (openTabs.isEmpty()) {
                            selectedTab = -1;
                            currentFileUri = null;
                            modified = false;

                            loadingText = true;
                            editor.setText("");
                            loadingText = false;

                        } else {
                            selectedTab = Math.min(
                                    selectedTab,
                                    openTabs.size() - 1
                            );
                            selectTab(selectedTab);
                        }

                        refreshProjectTree();
                        refreshTabs();
                        refreshEditorHelpers();

                        toast("Deleted");

                    } catch (Exception e) {
                        toast("Не удалось удалить");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==========================================
    // EDITOR + LINE NUMBERS + MINIMAP
    // ==========================================

    private void buildEditor() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(DARK);

        tabsPanel = new LinearLayout(this);
        tabsPanel.setOrientation(LinearLayout.HORIZONTAL);

        HorizontalScrollView tabScroll =
                new HorizontalScrollView(this);

        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.addView(tabsPanel);

        header.addView(tabScroll, lp(-1, 38));

        fileTitle = text("No file opened", 11, TEXT);
        fileTitle.setPadding(dp(10), 0, dp(5), 0);

        header.addView(fileTitle, lp(-1, 28));

        editorPanel.addView(header, lp(-1, 66));

        View line = new View(this);
        line.setBackgroundColor(BORDER);

        editorPanel.addView(line, lp(-1, 1));

        // Main editor row
        editorRow = new LinearLayout(this);
        editorRow.setOrientation(LinearLayout.HORIZONTAL);
        editorRow.setBackgroundColor(BG);

        // Line numbers on the left
        lineNumberView = new LineNumberView(this);
        lineNumberView.setBackgroundColor(DARK);

        editorRow.addView(
                lineNumberView,
                new LinearLayout.LayoutParams(dp(42), -1)
        );

        // Python editor
        editor = new EditText(this);

        editor.setText("");
        editor.setTextColor(WHITE);
        editor.setHint("Start coding in Python...");
        editor.setHintTextColor(Color.GRAY);
        editor.setTextSize(14);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setGravity(Gravity.TOP | Gravity.LEFT);
        editor.setPadding(dp(10), dp(12), dp(12), dp(12));
        editor.setBackgroundColor(BG);
        editor.setSingleLine(false);
        editor.setHorizontallyScrolling(true);

        editor.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                        | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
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
                if (!loadingText && selectedTab >= 0) {
                    modified = true;
                    updateFileTitle();
                }

                refreshEditorHelpers();
            }

            @Override
            public void afterTextChanged(Editable e) {
                if (!loadingText) {
                    applySyntaxHighlighting(e);
                }

                refreshEditorHelpers();
            }
        });

        editorRow.addView(editor, new LinearLayout.LayoutParams(
                0, -1, 1
        ));

        // Minimap on the right
        miniMapView = new MiniMapView(this);
        miniMapView.setBackgroundColor(Color.rgb( thirtySafe(), thirtySafe(), thirtySafe() ));

        editorRow.addView(
                miniMapView,
                new LinearLayout.LayoutParams(dp(58), -1)
        );

        editorPanel.addView(editorRow, new LinearLayout.LayoutParams(
                -1, 0, 1
        ));

        // Keep line numbers synchronized with editor scrolling
        editor.getViewTreeObserver().addOnScrollChangedListener(
                new ViewTreeObserver.OnScrollChangedListener() {
                    @Override
                    public void onScrollChanged() {
                        if (lineNumberView != null) {
                            lineNumberView.scrollTo(0, editor.getScrollY());
                            lineNumberView.invalidate();
                        }

                        if (miniMapView != null) {
                            miniMapView.invalidate();
                        }
                    }
                }
        );
    }

    private int thirtySafe() {
        return 30;
    }

    private void refreshEditorHelpers() {
        if (lineNumberView != null) {
            lineNumberView.invalidate();
        }

        if (miniMapView != null) {
            miniMapView.invalidate();
        }
    }

    // ==========================================
    // LINE NUMBER VIEW
    // ==========================================

    private class LineNumberView extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public LineNumberView(Context context) {
            super(context);

            paint.setColor(Color.rgb(110, 110, 110));
            paint.setTextSize(dp(11));
            paint.setTypeface(Typeface.MONOSPACE);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            if (editor == null) return;

            canvas.drawColor(DARK);

            int lineCount = editor.getLineCount();
            int lineHeight = editor.getLineHeight();

            if (lineHeight <= 0) return;

            float baselineOffset =
                    (lineHeight - (paint.descent() - paint.ascent())) / 2f
                            - paint.ascent();

            for (int i = 0; i < lineCount; i++) {
                float y = editor.getPaddingTop()
                        + i * lineHeight
                        + baselineOffset
                        - editor.getScrollY();

                if (y < -lineHeight || y > getHeight() + lineHeight) {
                    continue;
                }

                String number = String.valueOf(i + 1);

                canvas.drawText(
                        number,
                        getWidth() - dp(7) - paint.measureText(number),
                        y,
                        paint
                );
            }

            paint.setColor(BORDER);
            canvas.drawLine(
                    getWidth() - dp(1),
                    0,
                    getWidth() - dp(1),
                    getHeight(),
                    paint
            );

            paint.setColor(Color.rgb(110, 110, 110));
        }
    }

    // ==========================================
    // MINIMAP VIEW
    // ==========================================

    private class MiniMapView extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final int mapBackground = Color.rgb(30, 30, 30);
        private final int mapText = Color.rgb(115, 125, 140);
        private final int visibleLine = Color.rgb(75, 85, 100);

        public MiniMapView(Context context) {
            super(context);

            paint.setTypeface(Typeface.MONOSPACE);
            paint.setTextSize(dp(3));
            paint.setColor(mapText);

            setClickable(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            canvas.drawColor(mapBackground);

            if (editor == null) return;

            String code = editor.getText().toString();
            String[] lines = code.split("\n", -1);

            int count = Math.max(1, lines.length);

            float lineHeight = Math.max(
                    dp(3),
                    (float) getHeight() / count
            );

            paint.setTextSize(Math.max(dp(2), dp(3)));

            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];

                if (line.trim().isEmpty()) continue;

                String preview = line.trim();

                if (preview.length() > 50) {
                    preview = preview.substring(0, 50);
                }

                float y = i * lineHeight + lineHeight;

                paint.setColor(mapText);

                canvas.drawText(
                        preview,
                        dp(4),
                        y,
                        paint
                );
            }

            // Show approximate visible editor area
            int totalLines = Math.max(1, editor.getLineCount());
            int firstVisible = Math.max(
                    0,
                    editor.getScrollY() / Math.max(1, editor.getLineHeight())
            );

            int visibleLines = Math.max(
                    1,
                    editor.getHeight() / Math.max(1, editor.getLineHeight())
            );

            float top = (float) firstVisible / totalLines * getHeight();
            float bottom = (float) (firstVisible + visibleLines)
                    / totalLines * getHeight();

            paint.setColor(visibleLine);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));

            canvas.drawRect(
                    dp(1),
                    top,
                    getWidth() - dp(1),
                    Math.min(getHeight(), bottom),
                    paint
            );

            paint.setStyle(Paint.Style.FILL);
        }

        private void jumpToPosition(float y) {
            if (editor == null) return;

            String code = editor.getText().toString();
            String[] lines = code.split("\n", -1);

            int lineCount = Math.max(1, lines.length);

            int targetLine = (int) (
                    (y / Math.max(1, getHeight())) * lineCount
            );

            targetLine = Math.max(
                    0,
                    Math.min(targetLine, lineCount - 1)
            );

            int position = 0;

            for (int i = 0; i < targetLine; i++) {
                position += lines[i].length() + 1;
            }

            position = Math.min(position, editor.length());

            editor.requestFocus();
            editor.setSelection(position);

            android.text.Layout layout = editor.getLayout();

            if (layout != null) {
                int line = layout.getLineForOffset(position);
                int lineTop = layout.getLineTop(line);

                editor.scrollTo(
                        editor.getScrollX(),
                        Math.max(0, lineTop - editor.getHeight() / 3)
                );
            }

            refreshEditorHelpers();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_MOVE:
                    jumpToPosition(event.getY());
                    return true;

                case MotionEvent.ACTION_UP:
                    jumpToPosition(event.getY());
                    performClick();
                    return true;
            }

            return true;
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }
    }

    // ==========================================
    // PYTHON SYNTAX HIGHLIGHTING
    // ==========================================

    private void applySyntaxHighlighting(Editable editable) {
        ForegroundColorSpan[] oldSpans =
                editable.getSpans(
                        0,
                        editable.length(),
                        ForegroundColorSpan.class
                );

        for (ForegroundColorSpan span : oldSpans) {
            editable.removeSpan(span);
        }

        String code = editable.toString();

        highlightPattern(
                editable,
                code,
                "\\b(def|class|return|if|elif|else|for|while|"
                        + "break|continue|pass|import|from|as|"
                        + "try|except|finally|raise|with|"
                        + "lambda|yield|global|nonlocal|"
                        + "assert|del|async|await|in|is|not|and|or)\\b",
                PURPLE
        );

        highlightPattern(
                editable,
                code,
                "\\b(True|False|None)\\b",
                ORANGE
        );

        highlightPattern(
                editable,
                code,
                "\\b(print|input|len|range|str|int|float|"
                        + "list|dict|set|tuple|open|type|"
                        + "super|self|enumerate|zip|map|"
                        + "filter|sum|min|max|abs|round)\\b",
                BLUE
        );

        highlightPattern(
                editable,
                code,
                "\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*'",
                GREEN
        );

        highlightPattern(
                editable,
                code,
                "#[^\\n]*",
                Color.rgb(128, 128, 128)
        );

        highlightPattern(
                editable,
                code,
                "\\b\\d+(\\.\\d+)?\\b",
                ORANGE
        );
    }

    private void highlightPattern(
            Editable editable,
            String code,
            String expression,
            int color
    ) {
        Matcher matcher = Pattern.compile(expression).matcher(code);

        while (matcher.find()) {
            editable.setSpan(
                    new ForegroundColorSpan(color),
                    matcher.start(),
                    matcher.end(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
    }

    // ==========================================
    // TABS
    // ==========================================

    private void selectTab(int index) {
        if (index < 0 || index >= openTabs.size()) return;

        if (selectedTab >= 0 && selectedTab < openTabs.size()) {
            openTabs.get(selectedTab).content =
                    editor.getText().toString();
        }

        selectedTab = index;
        currentFileUri = openTabs.get(index).uri;

        loadingText = true;

        editor.setText(openTabs.get(index).content);
        editor.setSelection(editor.length());

        loadingText = false;
        modified = false;

        applySyntaxHighlighting(editor.getText());

        updateFileTitle();
        refreshTabs();
        refreshEditorHelpers();
    }

    private void refreshTabs() {
        tabsPanel.removeAllViews();

        for (int i = 0; i < openTabs.size(); i++) {
            final int index = i;

            TextView tab = button(
                    openTabs.get(i).name + "  ×"
            );

            tab.setBackgroundColor(
                    i == selectedTab ? BG : DARK
            );

            tab.setTextColor(
                    i == selectedTab ? WHITE : TEXT
            );

            tab.setOnClickListener(v -> {
                if (index == selectedTab) {
                    closeTab(index);
                } else {
                    selectTab(index);
                }
            });

            tabsPanel.addView(tab, lp(-2, 38));
        }
    }

    private void closeTab(int index) {
        if (index < 0 || index >= openTabs.size()) return;

        if (index == selectedTab && modified) {
            new AlertDialog.Builder(this)
                    .setTitle("Unsaved changes")
                    .setMessage(
                            "Сохранить изменения перед закрытием?"
                    )
                    .setPositiveButton("Save", (d, w) -> {
                        saveCurrentFile();
                        removeTab(index);
                    })
                    .setNegativeButton("Discard", (d, w) ->
                            removeTab(index))
                    .setNeutralButton("Cancel", null)
                    .show();
        } else {
            removeTab(index);
        }
    }

    private void removeTab(int index) {
        openTabs.remove(index);

        if (openTabs.isEmpty()) {
            selectedTab = -1;
            currentFileUri = null;
            modified = false;

            loadingText = true;
            editor.setText("");
            loadingText = false;

            fileTitle.setText("No file opened");

        } else {
            selectedTab = Math.min(index, openTabs.size() - 1);
            selectTab(selectedTab);
        }

        refreshTabs();
        refreshEditorHelpers();
    }

    private void updateFileTitle() {
        if (selectedTab < 0 || selectedTab >= openTabs.size()) {
            fileTitle.setText("No file opened");
            return;
        }

        String name = openTabs.get(selectedTab).name;

        fileTitle.setText(
                "  " + name + (modified ? "  ●" : "")
        );
    }

    private void switchTab(int direction) {
        if (openTabs.isEmpty()) return;

        int next = selectedTab + direction;

        if (next < 0) next = openTabs.size() - 1;
        if (next >= openTabs.size()) next = 0;

        selectTab(next);
    }

    // ==========================================
    // FLOATING TERMINAL - PURE BLACK
    // ==========================================

    private void buildTerminal() {
        terminalPanel = new LinearLayout(this);
        terminalPanel.setOrientation(LinearLayout.VERTICAL);
        terminalPanel.setBackground(outlined(Color.BLACK, BORDER));
        terminalPanel.setElevation(dp(16));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(PANEL);
        header.setPadding(dp(10), 0, dp(5), 0);

        TextView title = text(
                "TERMINAL  ·  TCL PYTHON",
                11,
                WHITE
        );

        title.setTypeface(null, Typeface.BOLD);

        header.addView(title, new LinearLayout.LayoutParams(
                0, dp(40), 1
        ));

        TextView close = button("×");
        close.setOnClickListener(v -> toggleTerminal());

        header.addView(close, lp(42, 38));

        View.OnTouchListener dragListener =
                new View.OnTouchListener() {

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {

                    case MotionEvent.ACTION_DOWN:
                        dragStartX = event.getRawX();
                        dragStartY = event.getRawY();

                        terminalStartX = terminalPanel.getX();
                        terminalStartY = terminalPanel.getY();

                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float newX = terminalStartX
                                + event.getRawX() - dragStartX;

                        float newY = terminalStartY
                                + event.getRawY() - dragStartY;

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

                        newX = Math.max(0, Math.min(newX, maxX));
                        newY = Math.max(0, Math.min(newY, maxY));

                        FrameLayout.LayoutParams params =
                                (FrameLayout.LayoutParams)
                                        terminalPanel.getLayoutParams();

                        params.gravity = Gravity.TOP | Gravity.START;
                        params.leftMargin = (int) newX;
                        params.topMargin = (int) newY;

                        terminalPanel.setLayoutParams(params);

                        return true;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                }

                return true;
            }
        };

        title.setOnTouchListener(dragListener);
        header.setOnTouchListener(dragListener);

        terminalPanel.addView(header, lp(-1, 40));

        terminalOutput = text("", 12, Color.WHITE);
        terminalOutput.setTypeface(Typeface.MONOSPACE);
        terminalOutput.setGravity(Gravity.TOP | Gravity.LEFT);
        terminalOutput.setPadding(
                dp(12), dp(10), dp(12), dp(10)
        );
        terminalOutput.setBackgroundColor(Color.BLACK);

        terminalOutput.setTextIsSelectable(true);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        scroll.addView(terminalOutput);

        terminalPanel.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1
        ));

        FrameLayout.LayoutParams terminalParams =
                new FrameLayout.LayoutParams(
                        dp(420),
                        dp(300),
                        Gravity.BOTTOM | Gravity.END
                );

        terminalParams.setMargins(
                dp(8), dp(8), dp(12), dp(38)
        );

        stage.addView(terminalPanel, terminalParams);

        stage.post(() -> {
            int availableWidth = stage.getWidth();
            int availableHeight = stage.getHeight();

            if (availableWidth <= 0 || availableHeight <= 0) {
                return;
            }

            int terminalWidth = Math.min(
                    dp(520),
                    (int) (availableWidth * 0.58f)
            );

            int terminalHeight = Math.min(
                    dp(420),
                    (int) (availableHeight * 0.48f)
            );

            terminalWidth = Math.max(
                    dp(300),
                    Math.min(terminalWidth, availableWidth)
            );

            terminalHeight = Math.max(
                    dp(220),
                    Math.min(terminalHeight, availableHeight)
            );

            FrameLayout.LayoutParams params =
                    (FrameLayout.LayoutParams)
                            terminalPanel.getLayoutParams();

            params.width = terminalWidth;
            params.height = terminalHeight;

            terminalPanel.setLayoutParams(params);
        });

        terminalPanel.setVisibility(View.GONE);
    }

    private void toggleTerminal() {
        terminalVisible = !terminalVisible;

        terminalPanel.setVisibility(
                terminalVisible ? View.VISIBLE : View.GONE
        );
    }

    // ==========================================
    // RUN PYTHON - CLEAN TERMINAL
    // ==========================================

    private void runPython() {
        if (selectedTab >= 0) {
            saveCurrentFile();
        }

        String code = editor.getText().toString();

        if (code.trim().isEmpty()) {
            return;
        }

        if (!terminalVisible) {
            toggleTerminal();
        }

        terminalOutput.setText("");

        new Thread(() -> {
            String result;

            try {
                if (!Python.isStarted()) {
                    Python.start(new AndroidPlatform(this));
                }

                result = Python.getInstance()
                        .getModule("main")
                        .callAttr("run", code)
                        .toString();

            } catch (Exception e) {
                result = "Python error:\n" + e.toString();
            }

            final String output = result;

            runOnUiThread(() -> {
                terminalOutput.setText(output);
            });

        }).start();
    }

    // ==========================================
    // KEYBOARD SHORTCUTS
    // ==========================================

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN
                && event.isCtrlPressed()) {

            int key = event.getKeyCode();

            if (key == KeyEvent.KEYCODE_J) {
                toggleTerminal();
                return true;
            }

            if (key == KeyEvent.KEYCODE_S) {
                saveCurrentFile();
                return true;
            }

            if (key == KeyEvent.KEYCODE_N) {
                createFile();
                return true;
            }

            if (key == KeyEvent.KEYCODE_O) {
                chooseProject();
                return true;
            }

            if (key == KeyEvent.KEYCODE_R) {
                runPython();
                return true;
            }

            if (key == KeyEvent.KEYCODE_TAB) {
                switchTab(1);
                return true;
            }

            if (key == KeyEvent.KEYCODE_C) {
                copyText();
                return true;
            }

            if (key == KeyEvent.KEYCODE_V) {
                pasteText();
                return true;
            }

            if (key == KeyEvent.KEYCODE_A) {
                editor.selectAll();
                return true;
            }

            if (key == KeyEvent.KEYCODE_W) {
                closeTab(selectedTab);
                return true;
            }
        }

        return super.dispatchKeyEvent(event);
    }

    // ==========================================
    // COPY / PASTE
    // ==========================================

    private void copyText() {
        int start = editor.getSelectionStart();
        int end = editor.getSelectionEnd();

        if (start < 0 || end < 0 || start == end) {
            toast("Сначала выдели текст");
            return;
        }

        String value = editor.getText()
                .subSequence(
                        Math.min(start, end),
                        Math.max(start, end)
                ).toString();

        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(
                        Context.CLIPBOARD_SERVICE
                );

        clipboard.setPrimaryClip(
                ClipData.newPlainText("Python", value)
        );
    }

    private void pasteText() {
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(
                        Context.CLIPBOARD_SERVICE
                );

        if (clipboard == null || !clipboard.hasPrimaryClip()) {
            return;
        }

        CharSequence value = clipboard.getPrimaryClip()
                .getItemAt(0)
                .coerceToText(this);

        int start = Math.max(0, editor.getSelectionStart());
        int end = Math.max(0, editor.getSelectionEnd());

        editor.getText().replace(
                Math.min(start, end),
                Math.max(start, end),
                value
        );
    }

    // ==========================================
    // GO TO LINE
    // ==========================================

    private void goToLine() {
        EditText input = new EditText(this);

        input.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER
        );

        input.setHint("Line number");

        new AlertDialog.Builder(this)
                .setTitle("Go to line")
                .setView(input)
                .setPositiveButton("Go", (d, w) -> {
                    try {
                        int line = Integer.parseInt(
                                input.getText().toString()
                        );

                        String[] lines = editor.getText()
                                .toString().split("\n", -1);

                        int position = 0;

                        for (int i = 0;
                             i < Math.min(line - 1, lines.length);
                             i++) {

                            position += lines[i].length() + 1;
                        }

                        position = Math.min(
                                position,
                                editor.length()
                        );

                        editor.setSelection(position);

                        android.text.Layout layout = editor.getLayout();

                        if (layout != null) {
                            int lineIndex = layout.getLineForOffset(position);
                            editor.scrollTo(
                                    editor.getScrollX(),
                                    Math.max(0, layout.getLineTop(lineIndex))
                            );
                        }

                    } catch (Exception e) {
                        toast("Неверный номер строки");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==========================================
    // PYTHON PACKAGES
    // ==========================================

    private void showPackagesInfo() {
        new AlertDialog.Builder(this)
                .setTitle("Python Packages")
                .setMessage(
                        "Python работает через Chaquopy.\n\n"
                                + "Совместимость сторонних библиотек "
                                + "зависит от Android и конфигурации "
                                + "сборки приложения.\n\n"
                                + "Полноценный менеджер пакетов "
                                + "будет добавлен отдельно."
                )
                .setPositiveButton("OK", null)
                .show();
    }

    // ==========================================
    // SETTINGS
    // ==========================================

    private void showSettings() {
        new AlertDialog.Builder(this)
                .setTitle("Editor Settings")
                .setItems(
                        new String[]{
                                "Font size",
                                "Show keyboard",
                                "Darcula theme"
                        },
                        (dialog, which) -> {
                            if (which == 0) {
                                changeFontSize();

                            } else if (which == 1) {
                                editor.requestFocus();

                                InputMethodManager imm =
                                        (InputMethodManager)
                                                getSystemService(
                                                        INPUT_METHOD_SERVICE
                                                );

                                imm.showSoftInput(
                                        editor,
                                        InputMethodManager.SHOW_IMPLICIT
                                );

                            } else {
                                toast("Darcula уже включена");
                            }
                        }
                )
                .show();
    }

    private void changeFontSize() {
        EditText input = new EditText(this);

        input.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER
        );

        input.setText("14");

        new AlertDialog.Builder(this)
                .setTitle("Font size")
                .setView(input)
                .setPositiveButton("Apply", (d, w) -> {
                    try {
                        int size = Integer.parseInt(
                                input.getText().toString()
                        );

                        if (size >= 8 && size <= 30) {
                            editor.setTextSize(size);
                            refreshEditorHelpers();
                        } else {
                            toast("Размер должен быть от 8 до 30");
                        }

                    } catch (Exception e) {
                        toast("Неверный размер");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==========================================
    // STATUS BAR
    // ==========================================

    private void buildStatusBar() {
        LinearLayout status = new LinearLayout(this);
        status.setOrientation(LinearLayout.HORIZONTAL);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setPadding(dp(8), 0, dp(8), 0);
        status.setBackgroundColor(PANEL);

        TextView left = text("TCL Python", 10, TEXT);

        status.addView(left, new LinearLayout.LayoutParams(
                0, dp(27), 1
        ));

        TextView right = text(
                "Python 3.13   UTF-8",
                10,
                TEXT
        );

        status.addView(right, lp(-2, 27));

        root.addView(status, lp(-1, 27));
    }
}
