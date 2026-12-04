package com.tclpython;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.chaquo.python.Python;
import com.chaquo.python.PyException;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16, 16, 16, 16);

        EditText code = new EditText(this);
        code.setGravity(48);
        code.setHint("Напиши Python-код...");
        code.setMinLines(10);
        layout.addView(code);

        Button run = new Button(this);
        run.setText("ЗАПУСТИТЬ");
        layout.addView(run);

        TextView output = new TextView(this);
        output.setText("Результат появится здесь");
        layout.addView(output);

        run.setOnClickListener(v -> {
            try {
                Python py = Python.getInstance();
                py.getBuiltins().callAttr("exec", code.getText().toString());
                output.setText("Код выполнен!");
            } catch (PyException e) {
                output.setText(e.toString());
            }
        });

        setContentView(layout);
    }
}
