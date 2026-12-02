import importlib.util
import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch

spec = importlib.util.spec_from_file_location('backup', Path(__file__).resolve().parents[3] / 'scripts/database-backup.py')
backup = importlib.util.module_from_spec(spec)
spec.loader.exec_module(backup)

class BackupTest(unittest.TestCase):
    def test_round_trip_and_existing_archive_preserved(self):
        with tempfile.TemporaryDirectory() as folder:
            db = Path(folder) / 'sample.mv.db'
            db.write_bytes(b'synthetic fixture only')
            archive = Path(folder) / 'backup.zip'
            with patch.object(backup, 'offline'):
                self.assertEqual(backup.backup(db, archive)['integrity'], 'verified')
                self.assertEqual(archive.stat().st_mode & 0o777, 0o600)
                with self.assertRaises(ValueError): backup.backup(db, archive)
            with zipfile.ZipFile(archive, 'w') as bundle:
                bundle.writestr('database.mv.db', b'corrupt')
                bundle.writestr('manifest.json', json.dumps({'format': 1, 'sha256': 'wrong', 'bytes': 7}))
            with self.assertRaises(ValueError): backup.verify(archive)
    def test_rejects_extra_files_and_open_database(self):
        with tempfile.TemporaryDirectory() as folder:
            archive = Path(folder) / 'bad.zip'
            with zipfile.ZipFile(archive, 'w') as bundle: bundle.writestr('../escape', b'bad')
            with self.assertRaises(ValueError): backup.verify(archive)
            class Result: returncode = 0; stdout = b'123'
            with patch.object(backup.shutil, 'which', return_value='/usr/sbin/lsof'), patch.object(backup.subprocess, 'run', return_value=Result()):
                with self.assertRaises(ValueError): backup.offline(Path(folder)/'any.mv.db')

if __name__ == '__main__': unittest.main()
