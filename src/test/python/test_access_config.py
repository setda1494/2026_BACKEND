import contextlib
import io
import json
from pathlib import Path
import runpy
import shutil
import sys
import tempfile
import unittest
from unittest.mock import patch

SOURCE = Path(__file__).resolve().parents[3] / 'scripts/configure-access.py'

class ConfigureAccessTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.root = Path(self.directory.name)
        (self.root / 'scripts').mkdir()
        self.script = self.root / 'scripts/configure-access.py'
        shutil.copy2(SOURCE, self.script)
    def tearDown(self):
        self.directory.cleanup()
    def configure(self, flag, secret):
        output = io.StringIO()
        with patch.object(sys, 'argv', [str(self.script), flag]), patch('builtins.input', return_value='student@gmail.com'), patch('getpass.getpass', return_value=secret), contextlib.redirect_stdout(output):
            runpy.run_path(str(self.script), run_name='__main__')
        return output.getvalue()
    def test_gmail_settings_stay_private_and_secret_is_not_printed(self):
        secret = 'abcdefghijklmnop'
        output = self.configure('--mail', secret)
        file = self.root / '.runtime/mail.json'
        self.assertEqual(json.loads(file.read_text())['SMTP_PASSWORD'], secret)
        self.assertEqual(file.stat().st_mode & 0o777, 0o600)
        self.assertEqual(file.parent.stat().st_mode & 0o777, 0o700)
        self.assertNotIn(secret, output)
    def test_tunnel_token_stays_in_file_and_is_not_printed(self):
        token = 'test-only-token-' + 'a' * 40
        output = self.configure('--tunnel', token)
        file = self.root / '.runtime/cloudflare-token'
        self.assertEqual(file.read_text().strip(), token)
        self.assertEqual(file.stat().st_mode & 0o777, 0o600)
        self.assertNotIn(token, output)
    def test_symlink_cannot_redirect_mail_settings_write(self):
        private = self.root / '.runtime'; private.mkdir()
        outside = self.root / 'original.txt'; outside.write_text('preserve')
        (private / 'mail.json').symlink_to(outside)
        with contextlib.redirect_stderr(io.StringIO()), self.assertRaises(SystemExit):
            self.configure('--mail', 'abcdefghijklmnop')
        self.assertEqual(outside.read_text(), 'preserve')
    def test_kasi_key_is_saved_without_echo_and_stays_private(self):
        key = 'test-only-kasi-key-' + 'a' * 40
        output = self.configure('--kasi', key)
        file = self.root / '.runtime/kasi-key'
        self.assertEqual(file.read_text().strip(), key)
        self.assertEqual(file.stat().st_mode & 0o777, 0o600)
        self.assertNotIn(key, output)
    def test_kasi_symlink_cannot_redirect_secret_write(self):
        private = self.root / '.runtime'; private.mkdir()
        outside = self.root / 'keep.txt'; outside.write_text('preserve')
        (private / 'kasi-key').symlink_to(outside)
        with contextlib.redirect_stderr(io.StringIO()), self.assertRaises(SystemExit):
            self.configure('--kasi', 'test-only-kasi-key-' + 'a' * 40)
        self.assertEqual(outside.read_text(), 'preserve')

if __name__ == '__main__':
    unittest.main()
