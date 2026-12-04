package com.tclpython;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.chaquo.python.PyException;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 20, 20, 20);

        TextView title = new TextView(this);
        title.setText("TCL Python");
        title.setTextSize(26);
        layout.addView(title);

        EditText code = new EditText(this);
        code.setHint("Напиши Python-код...");
        code.setGravity(Gravity.TOP);
        code.setMinLines(10);
        layout.addView(code);

        Button run = new Button(this);
        run.setText("ЗАПУСТИТЬ");
        layout.addView(run);

        TextView output = new TextView(this);
        output.setText("Результат появится здесь");
        output.setTextSize(16);
        layout.addView(output);

        run.setOnClickListener(v -> {
            try {
                Python.getInstance()
                    .getModule("main")
                    .callAttr("run", code.getText().toString());

                output.setText("Код выполнен!");
            } catch (PyException e) {
                output.setText(e.toString());
            }
        });

        setContentView(layout);
    }
}
