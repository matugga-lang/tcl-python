import io
import traceback
from contextlib import redirect_stdout, redirect_stderr


def run(code):
    output = io.StringIO()

    try:
        with redirect_stdout(output), redirect_stderr(output):
            exec(code, {})
    except Exception:
        output.write(traceback.format_exc())

    result = output.getvalue()

    if not result:
        result = "Код выполнен без ошибок!"

    return result

