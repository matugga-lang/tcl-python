import io
import traceback
from contextlib import redirect_stdout, redirect_stderr


def run(code):

    output = io.StringIO()

    namespace = {
        "__name__": "__main__"
    }

    try:
        with redirect_stdout(output), redirect_stderr(output):

            compiled_code = compile(
                code,
                "main.py",
                "exec"
            )

            exec(compiled_code, namespace)

    except Exception:
        output.write(traceback.format_exc())

    result = output.getvalue()

    if not result:
        result = "Process finished with exit code 0"

    return result
