import os
import csv
import json
import random
import string
import uuid
from datetime import datetime

from locust import HttpUser, task, between, events


# Directorio para resultados
RESULTS_DIR = os.path.join(os.path.dirname(__file__), "results")
REQUESTS_CSV = os.path.join(RESULTS_DIR, "requests.csv")
SUMMARY_JSON = os.path.join(RESULTS_DIR, "summary.json")

_csv_file = None
_csv_writer = None


def _ensure_results_dir():
    os.makedirs(RESULTS_DIR, exist_ok=True)


@events.test_start.add_listener
def on_test_start(environment, **kwargs):
    global _csv_file, _csv_writer
    _ensure_results_dir()
    file_exists = os.path.exists(REQUESTS_CSV)
    _csv_file = open(REQUESTS_CSV, mode="a", newline="", encoding="utf-8")
    _csv_writer = csv.writer(_csv_file)
    if not file_exists:
        _csv_writer.writerow([
            "timestamp",
            "request_type",
            "name",
            "method",
            "status_code",
            "response_time_ms",
            "response_length",
            "exception",
        ])


@events.request.add_listener
def on_request(request_type=None, name=None, response_time=0, response_length=0, response=None, context=None, exception=None, **kwargs):
    if _csv_writer:
        _csv_writer.writerow([
            datetime.utcnow().isoformat(),
            request_type or "",
            name or "",
            (context or {}).get("method", ""),
            getattr(response, "status_code", "") if response is not None else "",
            int(response_time) if response_time is not None else "",
            int(response_length) if response_length is not None else "",
            str(exception) if exception else "",
        ])


@events.test_stop.add_listener
def on_test_stop(environment, **kwargs):
    global _csv_file
    try:
        stats = environment.stats
        data = {
            "start_time": datetime.utcfromtimestamp(stats.start_time).isoformat() if stats.start_time else None,
            "end_time": datetime.utcnow().isoformat(),
            "num_requests": stats.num_requests,
            "num_failures": stats.num_failures,
            "entries": {},
        }
        for (method, name), entry in stats.entries.items():
            data["entries"][f"{method} {name}"] = {
                "request_count": getattr(entry, "num_requests", 0),
                "failures": getattr(entry, "num_failures", 0),
                "avg_response_time_ms": getattr(entry, "avg_response_time", None),
                "min_response_time_ms": getattr(entry, "min_response_time", None),
                "max_response_time_ms": getattr(entry, "max_response_time", None),
                "median_response_time_ms": getattr(entry, "median_response_time", None),
                "rps": getattr(entry, "current_rps", None),
                "avg_content_length": getattr(entry, "avg_content_length", None),
            }
        _ensure_results_dir()
        with open(SUMMARY_JSON, "w", encoding="utf-8") as f:
            json.dump(data, f, indent=2)
    finally:
        if _csv_file:
            _csv_file.close()
            _csv_file = None


def random_company():
    return "Co " + "".join(random.choices(string.ascii_uppercase, k=5))


def random_person():
    return random.choice(["Ana", "Luis", "Carla", "Miguel", "Sofía", "Diego"]) + " " + random.choice(["P.", "R.", "L.", "G."])


def random_email():
    return f"testing+{uuid.uuid4().hex[:8]}@example.com"


def random_phone():
    return f"555-{random.randint(100,999)}-{random.randint(1000,9999)}"


class MagnalioUser(HttpUser):
    """
    Simula flujos del backend:
    - Crear proveedor (on_start) y listados
    - Crear pago para ese proveedor y pagarlo
    - Listar pagos

    Config:
    - Host: variable de entorno MAGNALIO_BASE_URL (por defecto http://localhost:8080)
    - Espera: 0.5 a 2.0 segundos entre requests
    """

    wait_time = between(0.5, 2.0)
    host = os.environ.get("MAGNALIO_BASE_URL", "http://localhost:8080")

    def on_start(self):
        # Crea un proveedor propio para este usuario de carga
        payload = {
            "companyName": random_company(),
            "contactName": random_person(),
            "email": random_email(),
            "phone": random_phone(),
        }
        headers = {"Content-Type": "application/json"}
        with self.client.post(
            "/api/providers",
            json=payload,
            headers=headers,
            name="POST /api/providers",
            context={"method": "POST"},
            catch_response=True,
        ) as resp:
            if 200 <= resp.status_code < 300:
                try:
                    self.provider_id = resp.json().get("id")
                except Exception:
                    resp.failure("No JSON en respuesta de crear provider")
            else:
                resp.failure(f"Fallo creando provider: {resp.status_code}")
                self.provider_id = None

        # Fallback: intentar tomar un provider existente si no se pudo crear
        if not getattr(self, "provider_id", None):
            with self.client.get(
                "/api/providers",
                name="GET /api/providers",
                context={"method": "GET"},
                catch_response=True,
            ) as resp:
                if resp.status_code == 200:
                    try:
                        data = resp.json()
                        if data:
                            self.provider_id = data[0].get("id")
                    except Exception:
                        resp.failure("No JSON en listado de providers")

    @task(3)
    def list_providers(self):
        self.client.get(
            "/api/providers",
            name="GET /api/providers",
            context={"method": "GET"},
        )

    @task(5)
    def create_payment_and_pay(self):
        if not getattr(self, "provider_id", None):
            return
        headers = {"Content-Type": "application/json"}
        payload = {
            "providerId": self.provider_id,
            "amount": round(random.uniform(10, 1000), 2),
            "description": f"Pago de prueba {uuid.uuid4().hex[:6]}",
        }
        with self.client.post(
            "/api/payments",
            json=payload,
            headers=headers,
            name="POST /api/payments",
            context={"method": "POST"},
            catch_response=True,
        ) as resp:
            if 200 <= resp.status_code < 400:
                try:
                    payment_id = resp.json().get("id")
                except Exception:
                    resp.failure("No JSON en crear pago")
                    return
            else:
                resp.failure(f"Fallo creando pago: {resp.status_code}")
                return

        # Pagarlo
        self.client.post(
            f"/api/payments/{payment_id}/pay",
            name="POST /api/payments/:id/pay",
            context={"method": "POST"},
        )

    @task(2)
    def list_payments(self):
        self.client.get(
            "/api/payments",
            name="GET /api/payments",
            context={"method": "GET"},
        )
