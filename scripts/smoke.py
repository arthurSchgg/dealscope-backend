"""Read-only smoke test for the local Compose deployment; no external requests."""
import json
import os
import sys
from urllib.request import Request, urlopen
from urllib.error import HTTPError
from urllib.parse import urlsplit

BASE = os.getenv("DEALSCOPE_BASE_URL", "http://127.0.0.1:8080").rstrip("/")
parsed = urlsplit(BASE)
if parsed.scheme not in ("http", "https") or parsed.hostname not in ("127.0.0.1", "localhost", "::1"):
    sys.exit("Use a loopback URL for this smoke test.")
TOKEN = os.getenv("DEALSCOPE_API_TOKEN")
if not TOKEN:
    sys.exit("Set DEALSCOPE_API_TOKEN locally before running.")

def call(path, method="GET", data=None, authenticated=True):
    headers = {"Accept":"application/json"}
    if authenticated:
        headers["Authorization"] = "Bearer " + TOKEN
    body = json.dumps(data).encode() if data is not None else None
    if body is not None:
        headers["Content-Type"] = "application/json"
    request = Request(BASE + path, data=body, method=method, headers=headers)
    with urlopen(request, timeout=15) as response:
        return json.loads(response.read())

try:
    call("/api/v1/monitors", authenticated=False)
except HTTPError as err:
    assert err.code == 401, err.code
else:
    raise AssertionError("Unauthenticated API access was unexpectedly allowed")

for path in ("/api/v1/dashboard","/api/v1/live/sources","/api/v1/monitors",
             "/api/v1/favorites","/api/v1/notifications","/api/v1/integrations/status"):
    call(path)
    print("OK", path)
assert isinstance(call("/api/v1/products/search","POST",{"limit":10}),list)
print("OK local search; no live queries or emails triggered")
