"""Development JWT only; the production decoder does not accept this issuer."""
import argparse
import base64
import hashlib
import hmac
import json
import os
from pathlib import Path
import time
import uuid

parser = argparse.ArgumentParser()
parser.add_argument("--user", type=int, choices=[42, 43, 44, 45, 46], default=45)
args = parser.parse_args()
secret = os.getenv("JWT_SECRET")
if not secret:
    path = Path(__file__).resolve().parents[1] / ".env"
    if path.exists():
        secret = next((line.split("=", 1)[1] for line in path.read_text().splitlines()
                       if line.startswith("JWT_SECRET=")), None)
if not secret:
    raise SystemExit("Run setup-local.py first or provide JWT_SECRET.")
key = base64.b64decode(secret, validate=True)
if len(key) < 32:
    raise SystemExit("JWT_SECRET must contain at least 32 random bytes.")
role = {42: "USER", 43: "SUPPORT", 44: "SERVICE", 45: "OPS", 46: "USER"}[args.user]
def b64(data):
    return base64.urlsafe_b64encode(data).rstrip(b"=")
def encode(data):
    return b64(json.dumps(data, separators=(",", ":")).encode())
now = int(time.time())
unsigned = b".".join([encode({"alg": "HS256", "typ": "JWT"}),
    encode({"sub": str(args.user), "roles": [role], "iss": "push-notification-system",
            "aud": "push-notification-api", "iat": now, "exp": now + 3600, "jti": str(uuid.uuid4())})])
print((unsigned + b"." + b64(hmac.new(key, unsigned, hashlib.sha256).digest())).decode())
