"""Verify Compose through the web entry point using synthetic data."""
import json
import sys
import time
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen
from uuid import uuid4

BASE = sys.argv[1].rstrip("/") if len(sys.argv) > 1 else "http://localhost:3000"


def request(path, method="GET", body=None):
    req = Request(
        BASE + path,
        data=json.dumps(body).encode() if body is not None else None,
        method=method,
        headers={"Content-Type": "application/json"},
    )
    with urlopen(req, timeout=15) as result:
        raw = result.read()
        return result.status, json.loads(raw) if raw and path.startswith("/api/") else raw


def eventually(check, timeout=300):
    end = time.monotonic() + timeout
    while time.monotonic() < end:
        try:
            if check():
                return
        except (HTTPError, URLError, TimeoutError):
            pass
        time.sleep(2)
    raise RuntimeError("La vérification a expiré : " + check.__name__)


def main():
    eventually(lambda: b"Espace bancaire" in request("/")[1])
    beneficiaries = "/api/beneficiaries"
    transfers = "/api/transfers"
    eventually(lambda: request(beneficiaries)[0] == 200)
    eventually(lambda: request(transfers)[0] == 200)
    rib = "123456789012345678901234"
    suffix = str(uuid4())[:8]
    state, beneficiary = request(beneficiaries, "POST", {
        "firstName": "Sara", "lastName": "Test " + suffix, "rib": rib, "type": "PHYSIQUE",
    })
    assert state == 202
    eventually(lambda: request(f"{beneficiaries}/{beneficiary['id']}")[1]["id"] == beneficiary["id"])
    state, transfer = request(transfers, "POST", {
        "beneficiaryId": beneficiary["id"], "sourceRib": rib, "amount": 250,
        "type": "NORMAL", "description": "Test Compose",
    })
    assert state == 202
    transfer_path = f"{transfers}/{transfer['id']}"
    eventually(lambda: request(transfer_path)[1]["status"] == "PENDING")
    assert request(transfer_path + "/status", "PATCH", {"status": "EXECUTED"})[0] == 202
    eventually(lambda: request(transfer_path)[1]["status"] == "EXECUTED")
    eventually(lambda: request("/api/chat", "POST", {
        "message": "Combien de bénéficiaires et de virements ?",
    })[1]["answer"])
    print("UI, Gateway, Axon, projections et chatbot vérifiés.")


if __name__ == "__main__":
    main()
