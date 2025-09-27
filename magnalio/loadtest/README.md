# Pruebas de rendimiento con Locust

## Requisitos
- Python 3.9+
- Instalar Locust:
  ```powershell
  pip install locust
  ```

## Ejecutar (UI web)
```powershell
cd .\loadtest
locust -f .\locustfile.py --host http://localhost:8080
```
- UI: http://localhost:8089

## Ejecutar (headless)
```powershell
cd .\loadtest
locust -f .\locustfile.py --headless --users 100 --spawn-rate 10 --run-time 5m --host http://localhost:8080
```

## Resultados
- CSV: `loadtest/results/requests.csv`
- Resumen JSON: `loadtest/results/summary.json`
