"""Writes a copy of yt-dlp's zip with compiled code beside each source, and tries it. Run by Engine.kt."""
import importlib.util
import os
import subprocess
import sys
import zipfile
from importlib._bootstrap_external import _code_to_hash_pyc

source, target = sys.argv[1:]


def version(path):
    run = 'import sys; sys.path.insert(0, sys.argv[1]); import yt_dlp; print(yt_dlp.version.__version__)'
    return subprocess.run([sys.executable, '-c', run, path], check=True, capture_output=True, text=True).stdout


try:
    with zipfile.ZipFile(source) as old, zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED) as new:
        for name in old.namelist():
            data = old.read(name)
            if name.endswith('.pyc'):
                continue  # of another Python version
            if name.endswith('.py'):
                code = compile(data, name, 'exec', dont_inherit=True)
                # Unchecked: source and compiled code only ever change together.
                new.writestr(name + 'c', bytes(_code_to_hash_pyc(code, importlib.util.source_hash(data), False)))
            new.writestr(name, data)
    if version(source) != version(target):
        raise SystemExit('the new file has another version')
except BaseException:
    if os.path.exists(target):
        os.remove(target)
    raise
print(importlib.util.MAGIC_NUMBER.hex())
