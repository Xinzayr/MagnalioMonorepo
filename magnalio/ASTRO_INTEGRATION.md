# Guía de Integración con Astro (Frontend)

Esta guía describe cómo consumir el backend Magnalio desde una interfaz Astro (sin login). Incluye base URL, endpoints, formatos de entrada/salida, CORS y ejemplos de consumo.

## Base URL y Estado
- Base API: `http://localhost:8080`
- Comprobar perfil/DB activos: `GET /api/status`
  - Respuesta de ejemplo:
    ```json
    {
      "activeProfiles": "local-pg",
      "datasourceUrl": "jdbc:postgresql://localhost:45432/maglinum",
      "serverPort": "8080",
      "eurekaDefaultZone": "http://localhost:8761/eureka",
      "db": "PostgreSQL"
    }
    ```
  - Si `db` muestra `H2`, el backend está usando memoria (no persistente). Para Postgres, iniciar con el perfil `local-pg` (ver sección "Ejecución").

## CORS
- Permitido: `http://localhost:4321` (Astro por defecto)
- Ruta aplicada: `/api/**`
- Métodos: `GET, POST, PUT, DELETE, OPTIONS`

## Entidades y DTOs
- Provider
  ```json
  {
    "id": "UUID",
    "companyName": "string",
    "contactName": "string",
    "email": "string",
    "phone": "string",
    "active": true
  }
  ```
- PaymentCreateDTO (request)
  ```json
  {
    "providerId": "UUID",
    "amount": 123.45,
    "description": "string"
  }
  ```
- PaymentResponseDTO (response)
  ```json
  {
    "id": "UUID",
    "providerId": "UUID",
    "amount": 123.45,
    "status": "CREATED|PAID|CANCELLED",
    "createdAt": "2025-09-10T12:34:56.000Z",
    "paidAt": "2025-09-10T12:35:10.000Z",
    "description": "string"
  }
  ```

## Endpoints
- Providers
  - `GET /api/providers` → `Provider[]`
  - `POST /api/providers` (body `Provider` sin `id` ni `active`) → `201 Created` + `Provider`
  - `PUT /api/providers/{id}/status?active=true|false` → `200 OK` + `Provider`
- Payments
  - `GET /api/payments` → `PaymentResponseDTO[]`
  - `POST /api/payments` (body `PaymentCreateDTO`) → `201 Created` + `PaymentResponseDTO`
  - `POST /api/payments/{id}/pay` → `200 OK` + `PaymentResponseDTO`
  - `POST /api/payments/{id}/cancel` → `200 OK` + `PaymentResponseDTO`

## Códigos de estado y errores
- `400 Bad Request`:
  - `POST /api/payments` con `providerId` inexistente
  - `POST /api/payments/{id}/pay` si el `status` != `CREATED`
  - `POST /api/payments/{id}/cancel` si el `status` == `PAID`
- `404 Not Found`:
  - `pay`/`cancel` sobre `id` inexistente

## Ejemplos (fetch desde Astro)
- Lista de proveedores
  ```ts
  const BASE = import.meta.env.PUBLIC_API_BASE_URL ?? 'http://localhost:8080';
  export async function listProviders() {
    const res = await fetch(`${BASE}/api/providers`, { credentials: 'omit' });
    if (!res.ok) throw new Error(`GET providers ${res.status}`);
    return res.json();
  }
  ```
- Crear proveedor
  ```ts
  export async function createProvider(p: {companyName:string;contactName:string;email?:string;phone?:string;}) {
    const res = await fetch(`${BASE}/api/providers`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(p)
    });
    if (!res.ok) throw new Error(`POST provider ${res.status}`);
    return res.json();
  }
  ```
- Lista de pagos
  ```ts
  export async function listPayments() {
    const res = await fetch(`${BASE}/api/payments`);
    if (!res.ok) throw new Error(`GET payments ${res.status}`);
    return res.json();
  }
  ```
- Crear y pagar un pago
  ```ts
  export async function createPayment(dto: {providerId:string;amount:number;description?:string;}) {
    const res = await fetch(`${BASE}/api/payments`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(dto)
    });
    if (!res.ok) throw new Error(`POST payment ${res.status}`);
    return res.json();
  }

  export async function payPayment(id: string) {
    const res = await fetch(`${BASE}/api/payments/${id}/pay`, { method: 'POST' });
    if (!res.ok) throw new Error(`POST pay ${res.status}`);
    return res.json();
  }
  ```

## Ejecución (Backend)
1) Postgres en Docker (puerto 45432):
```powershell
cd c:\Users\Zayn\Downloads\magnalio\magnalio
docker compose up -d
```
2) Backend con Postgres:
- VS Code: ejecutar configuración `Run Magnalio (local-pg)`
- Terminal PowerShell:
```powershell
cd c:\Users\Zayn\Downloads\magnalio\magnalio
$env:SPRING_PROFILES_ACTIVE="local-pg"
.\mvnw.cmd spring-boot:run
```
3) Verificar estado:
```
http://localhost:8080/api/status
http://localhost:8080/swagger-ui.html
```

## Notas
- Perfil rápido (H2): `-Dspring.profiles.active=dev` (no persistente)
- Perfil Postgres: `-Dspring.profiles.active=local-pg` (persistente)
- OpenAPI: `GET /v3/api-docs`, UI: `/swagger-ui.html`
- CORS: asegúrate de servir Astro desde `http://localhost:4321` (valor admitido por backend)

---
Con esto, el frontend en Astro puede listar/crear proveedores, crear/pagar/cancelar pagos y reflejar datos persistentes en Postgres.
