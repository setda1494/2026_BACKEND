import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest

SOURCE = Path(__file__).resolve().parents[3] / 'scripts/run-configured.py'

class ImmutableRuntimeTest(unittest.TestCase):
    def test_later_build_cannot_change_running_archive(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / 'scripts').mkdir()
            shutil.copy2(SOURCE, root / 'scripts/run-configured.py')
            built = root / 'build/libs/university-life-platform-0.1.0.jar'
            built.parent.mkdir(parents=True)
            built.write_bytes(b'original release archive')
            private = root / '.runtime'; private.mkdir()
            key = private / 'kasi-key'; key.write_text('test-only-kasi-key-1234567890\n'); key.chmod(0o600)
            java = root / '.tools/zulu-test/Contents/Home/bin/java'
            java.parent.mkdir(parents=True)
            java.write_text('#!/bin/sh\nprintf "%s" "$2" > "$CAPTURE"\n[ "$KASI_SERVICE_KEY" = "test-only-kasi-key-1234567890" ]\n')
            java.chmod(0o700)
            capture = root / 'runtime-path.txt'
            result = subprocess.run([sys.executable, str(root / 'scripts/run-configured.py')], env={**os.environ, 'CAPTURE': str(capture)}, capture_output=True, text=True)
            self.assertEqual(result.returncode, 0, result.stderr)
            running = Path(capture.read_text())
            self.assertEqual(running.parent, (root / '.runtime').resolve())
            self.assertEqual(running.read_bytes(), b'original release archive')
            built.write_bytes(b'next development build')
            self.assertEqual(running.read_bytes(), b'original release archive')

if __name__ == '__main__':
    unittest.main()
