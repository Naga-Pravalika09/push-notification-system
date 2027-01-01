"""Generate local secrets once; never overwrite an existing .env."""
import base64
import os
from pathlib import Path
import secrets

path = Path(__file__).resolve().parents[1] / ".env"
try:
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
except FileExistsError:
    raise SystemExit(".env already exists; not overwritten.")
with os.fdopen(fd, "w") as out:
    out.write(f"MYSQL_ROOT_PASSWORD={secrets.token_hex(24)}\n")
    out.write(f"DB_PASSWORD={secrets.token_hex(24)}\n")
    out.write(f"JWT_SECRET={base64.b64encode(secrets.token_bytes(32)).decode()}\n")
print("Created local .env. Do not commit it.")
