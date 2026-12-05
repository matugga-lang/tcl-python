package com.tclpython;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.*;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.chaquo.python.PyObject;

public class MainActivity extends Activity {

    int bg = Color.rgb(43, 43, 43);
    int panel = Color.rgb(49, 51, 53);
    int white = Color.rgb(220, 220, 220);

    EditText editor;
    TextView output;

    TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(white);
        t.setTextSize(size);
        t.setPadding(10, 8, 10, 8);
        return t;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);

        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(panel);

        TextView logo = text("TCL Python IDE", 18);
        logo.setTypeface(null, Typeface.BOLD);
        top.addView(logo, new LinearLayout.LayoutParams(0, 55, 1));

        Button run = new Button(this);
        run.setText("▶ Run");
        run.setTextColor(Color.WHITE);
        run.setAllCaps(false);
        run.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(Color.rgb(54, 105, 75))
        );
        top.addView(run);
        root.addView(top);

        LinearLayout workspace = new LinearLayout(this);
        workspace.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout project = new LinearLayout(this);
        project.setOrientation(LinearLayout.VERTICAL);
        project.setPadding(5, 5, 5, 5);
        project.setBackgroundColor(panel);

        TextView projectTitle = text("PROJECT", 12);
        projectTitle.setTypeface(null, Typeface.BOLD);
        project.addView(projectTitle);
        project.addView(text("📁 TCL Python", 13));
        project.addView(text("   📁 project", 13));
        project.addView(text("   📄 main.py", 13));

        workspace.addView(project, new LinearLayout.LayoutParams(
            125, LinearLayout.LayoutParams.MATCH_PARENT
        ));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);

        TextView tab = text("  main.py", 13);
        tab.setBackgroundColor(panel);
        right.addView(tab);

        editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setTextColor(Color.rgb(169, 183, 198));
        editor.setHintTextColor(Color.GRAY);
        editor.setHint("Напиши Python-код...");
        editor.setTextSize(15);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setPadding(12, 12, 12, 12);
        editor.setBackgroundColor(bg);
        editor.setMinLines(8);

        right.addView(editor, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 3
        ));

        TextView consoleTitle = text("RUN  |  CONSOLE", 12);
        consoleTitle.setTypeface(null, Typeface.BOLD);
        consoleTitle.setBackgroundColor(panel);
        right.addView(consoleTitle);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(panel);

        output = text("Здесь появится результат запуска.", 13);
        output.setTypeface(Typeface.MONOSPACE);
        scroll.addView(output);

        right.addView(scroll, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1
        ));

        workspace.addView(right, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 1
        ));

        root.addView(workspace, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1
        ));

        run.setOnClickListener(v -> {
            try {
                PyObject result = Python.getInstance()
                    .getModule("main")
                    .callAttr("run", editor.getText().toString());

                output.setText(result.toString());
            } catch (Exception e) {
                output.setText("ERROR:\n" + e.toString());
            }
        });

        setContentView(root);
    }
}
