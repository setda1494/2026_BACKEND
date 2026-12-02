#!/usr/bin/env python3
"""Explicit offline H2 backup; verifies integrity, never overwrites a database."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

MAX_SIZE = 1024 * 1024 * 1024


def digest(stream):
    value = hashlib.sha256()
    total = 0
    while chunk := stream.read(1024 * 1024):
        total += len(chunk)
        if total > MAX_SIZE:
            raise ValueError('Backup exceeds 1 GiB limit')
        value.update(chunk)
    return value.hexdigest(), total


def verify(archive):
    with zipfile.ZipFile(archive) as bundle:
        if sorted(bundle.namelist()) != ['database.mv.db', 'manifest.json']:
            raise ValueError('Unexpected archive files')
        if bundle.getinfo('manifest.json').file_size > 4096:
            raise ValueError('Invalid backup manifest')
        manifest = json.loads(bundle.read('manifest.json'))
        with bundle.open('database.mv.db') as stream:
            sha, size = digest(stream)
        if manifest != {'format': 1, 'sha256': sha, 'bytes': size}:
            raise ValueError('Backup checksum mismatch')
    return {'integrity': 'verified', 'bytes': size, 'databaseRestore': 'not-tested'}


def offline(database):
    executable = shutil.which('lsof')
    if not executable:
        raise ValueError('lsof is required to reject open database files')
    check = subprocess.run([executable, '-t', '--', str(database)], capture_output=True)
    if check.returncode != 1 or check.stdout.strip():
        raise ValueError('Database is open or offline state could not be checked; stop its server first')


def backup(database, target):
    database = database.resolve(strict=True)
    if not database.name.endswith('.mv.db') or database.stat().st_size > MAX_SIZE:
        raise ValueError('Expected an offline H2 .mv.db file of at most 1 GiB')
    target = target.absolute()
    if target.exists():
        raise ValueError('Backup target already exists')
    offline(database)
    with tempfile.TemporaryDirectory(prefix='campus-backup-', dir=target.parent) as temp:
        temp = Path(temp)
        copied = temp / 'database.mv.db'
        shutil.copyfile(database, copied)
        offline(database)
        with copied.open('rb') as stream:
            sha, size = digest(stream)
        with database.open('rb') as stream:
            if digest(stream) != (sha, size):
                raise ValueError('Database changed during backup')
        candidate = temp / 'backup.zip'
        with zipfile.ZipFile(candidate, 'w', zipfile.ZIP_DEFLATED) as bundle:
            bundle.write(copied, 'database.mv.db')
            bundle.writestr('manifest.json', json.dumps({'format': 1, 'sha256': sha, 'bytes': size}))
        result = verify(candidate)
        # Exclusive create protects an existing backup if a second process wins.
        with target.open('xb') as output, candidate.open('rb') as source:
            target.chmod(0o600)
            shutil.copyfileobj(source, output)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest='command', required=True)
    create = commands.add_parser('create')
    create.add_argument('database', type=Path)
    create.add_argument('archive', type=Path)
    create.add_argument('--offline-confirm', action='store_true', required=True,
                        help='Confirm the application is stopped and will remain stopped throughout backup')
    check = commands.add_parser('verify')
    check.add_argument('archive', type=Path)
    args = parser.parse_args()
    try:
        result = verify(args.archive) if args.command == 'verify' else backup(args.database, args.archive)
    except (OSError, ValueError, zipfile.BadZipFile, KeyError):
        parser.exit(1, 'Backup failed: check offline state, file paths, permissions and archive integrity. No database was overwritten.\n')
    print(json.dumps(result))


if __name__ == '__main__':
    main()
