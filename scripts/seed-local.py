"""Load development fixtures into the locally running Compose MySQL container."""
import argparse
from pathlib import Path
import subprocess

parser = argparse.ArgumentParser()
parser.add_argument("--performance", action="store_true",
                    help="also add 120,000 synthetic notifications to the local database")
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
files = ["dev-users.sql"] + (["seed-performance.sql", "verify-performance.sql"] if args.performance else [])
for name in files:
    with (root / "scripts" / name).open("rb") as source:
        subprocess.run(["docker", "compose", "exec", "-T", "mysql", "sh", "-c",
                        'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u push_app push_notification_db'],
                       cwd=root, stdin=source, check=True)
