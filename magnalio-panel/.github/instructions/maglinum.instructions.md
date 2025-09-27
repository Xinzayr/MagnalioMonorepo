---
applyTo: '**'
---
# Magnalio — Instrucciones para UI con Astro (Frontend)

Objetivo
- Crear una interfaz en Astro, sin login, suficiente para gestionar Proveedores y Pagos usando el backend Magnalio.
- Debe cubrir listado, búsqueda, paginación, ordenamiento, creación/edición/borrado (proveedores), crear/pagar/cancelar (pagos) y manejo básico de errores.
- Correr en http://localhost:4321 y consumir el backend en http://localhost:8080 (CORS ya permitido).

Stack y dependencias mínimas
- Astro (TypeScript estricto)
- Opcional UI: Tailwind CSS para estilos rápidos
- Islands opcionales: React solo si hace falta para formularios modales; preferir Astro nativo para simplicidad

Variables de entorno
- Archivo: `.env` (crear) y `.env.example` (commitear)
```
BACKEND_API_URL=http://localhost:8080
```

Estructura propuesta
- frontend/
  - src/
    - layouts/
      - BaseLayout.astro
    - pages/
      - index.astro                    (redirige a /providers)
      - providers/index.astro          (listado/búsqueda/paginación/orden + crear/editar/borrar/toggle activo)
      - payments/index.astro           (listado/filtros/paginación/orden + crear/pagar/cancelar)
    - components/
      - Table.astro                    (tabla simple reutilizable)
      - Pagination.astro               (controles de paginación)
      - SortHeader.astro               (cabecera con orden asc/desc)
      - ProviderForm.astro             (form crear/editar proveedor)
      - PaymentForm.astro              (form crear pago)
      - StatusBadge.astro              (PENDING/PAID)
      - Toast.astro                    (notificaciones discreta aria-live)
    - lib/
      - api.ts                         (cliente fetch, manejo de errores)
      - querystring.ts                 (helper para construir querys)
    - types/
      - models.ts                      (tipos TS de DTOs y paginación)
    - styles/
      - globals.css                    (o Tailwind)
  - public/
  - astro.config.mjs
  - tsconfig.json
  - package.json
  - .env.example

Tipos (alineados al backend)
```ts
// src/types/models.ts
export type UUID = string;

export interface Provider {
  id: UUID;
  companyName: string;
  contactName: string;
  email?: string;
  phone?: string;
  active: boolean;
}

export type PaymentStatus = 'PENDING' | 'PAID';

export interface Payment {
  id: UUID;
  providerId: UUID;
  providerCompanyName: string;
  amount: number;
  status: PaymentStatus;
  createdAt: string; // ISO
  paidAt?: string;   // ISO
  description: string;
}

// Paginación (adaptar según respuesta del backend)
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number; // página actual (0-based)
  size: number;
}
```

Cliente API (fetch con manejo de errores)
```ts
// src/lib/api.ts
const BASE = import.meta.env.BACKEND_API_URL ?? 'http://localhost:8080';

async function fetchJSON<T>(url: string, init?: RequestInit): Promise<T> {
  const res = await fetch(url, {
    ...init,
    headers: {
      Accept: 'application/json',
      ...(init?.headers ?? {}),
    },
  });
  if (!res.ok) {
    let detail: any = undefined;
    try { detail = await res.json(); } catch {}
    const message = detail?.message || `HTTP ${res.status}`;
    const error = new Error(message) as any;
    error.status = res.status;
    error.detail = detail;
    throw error;
  }
  return res.status !== 204 ? (await res.json()) as T : (undefined as T);
}

export const ProvidersAPI = {
  listAll: () => fetchJSON<Provider[]>(`${BASE}/api/providers`),
  listPage: (p: { search?: string; page?: number; size?: number; sort?: string; dir?: 'ASC'|'DESC'; }) => {
    const q = new URLSearchParams();
    if (p.search) q.set('search', p.search);
    q.set('page', String(p.page ?? 0));
    q.set('size', String(p.size ?? 10));
    if (p.sort) q.set('sort', p.sort);
    if (p.dir) q.set('dir', p.dir);
    return fetchJSON<PageResponse<Provider>>(`${BASE}/api/providers/page?${q.toString()}`);
  },
  create: (body: Partial<Provider> & { companyName: string; contactName: string; }) =>
    fetchJSON<Provider>(`${BASE}/api/providers`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    }),
  update: (id: string, body: Partial<Provider>) =>
    fetchJSON<Provider>(`${BASE}/api/providers/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    }),
  remove: (id: string) =>
    fetchJSON<void>(`${BASE}/api/providers/${id}`, { method: 'DELETE' }),
  toggleActive: (id: string, active: boolean) =>
    fetchJSON<Provider>(`${BASE}/api/providers/${id}/status?active=${active}`, { method: 'PUT' }),
};

export const PaymentsAPI = {
  list: (status?: 'PENDING'|'PAID') => {
    const qs = status ? `?status=${status}` : '';
    return fetchJSON<Payment[]>(`${BASE}/api/payments${qs}`);
  },
  listByProvider: (providerId: string) =>
    fetchJSON<Payment[]>(`${BASE}/api/payments/by-provider/${providerId}`),
  listPage: (p: { status?: 'PENDING'|'PAID'; providerId?: string; page?: number; size?: number; sort?: 'createdAt'|'paidAt'|'amount'|'status'; dir?: 'ASC'|'DESC'; }) => {
    const q = new URLSearchParams();
    if (p.status) q.set('status', p.status);
    if (p.providerId) q.set('providerId', p.providerId);
    q.set('page', String(p.page ?? 0));
    q.set('size', String(p.size ?? 10));
    if (p.sort) q.set('sort', p.sort);
    if (p.dir) q.set('dir', p.dir);
    return fetchJSON<PageResponse<Payment>>(`${BASE}/api/payments/page?${q.toString()}`);
  },
  create: (body: { providerId: string; amount: number; description: string; }) =>
    fetchJSON<Payment>(`${BASE}/api/payments`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    }),
  pay: (id: string) =>
    fetchJSON<Payment>(`${BASE}/api/payments/${id}/pay`, { method: 'POST' }),
  cancel: (id: string) =>
    fetchJSON<Payment>(`${BASE}/api/payments/${id}/cancel`, { method: 'POST' }),
};
```

Páginas y UX (requisitos)
- Layout
  - BaseLayout.astro con Navbar: “Magnalio” | Providers | Payments
- Providers (/providers)
  - Controles: search (debounce 300ms), page (0-based), size (10/20/50), sort (companyName|contactName|email|active), dir (ASC|DESC)
  - Tabla: companyName, contactName, email, phone, active (switch), acciones (Editar, Eliminar)
  - Acciones:
    - Crear/Editar mediante ProviderForm (inline o modal sencillo)
    - Eliminar con confirmación
    - Alternar activo con PUT /{id}/status?active=
  - Estado: cargas/errores, toasts de éxito, query params reflejados en URL
- Payments (/payments)
  - Controles: status (All|PENDING|PAID), providerId (select opcional), page/size, sort (createdAt|paidAt|amount|status), dir
  - Tabla: providerCompanyName, description, amount, status (badge), createdAt, paidAt, acciones (Pagar si PENDING, Cancelar si PENDING)
  - Acciones:
    - Crear pago: PaymentForm con providerId, amount (>0), description
    - Pagar/Cancelar: manejar 409 Conflict mostrando mensaje del backend
  - Estado: cargas/errores, toasts, URL con filtros

Accesibilidad y feedback
- Formularios con label y descripción de errores (mapea 400 con errores por campo cuando el backend los provea)
- Toast con aria-live="polite"
- Estados de “sin resultados” claros

Estilos
- Puede ser Tailwind o CSS simple; prioriza claridad. Badge verde/amarillo para PAID/PENDING.

Comandos de setup y ejecución
```bash
# 1) Crear proyecto (si aún no existe):
npm create astro@latest frontend -- --template basics --typescript --yes
cd frontend

# 2) (Opcional) Tailwind
npx astro add tailwind

# 3) Variables de entorno
cp .env.example .env
# editar .env si el backend no está en 8080

# 4) Levantar
npm install
npm run dev
# UI: http://localhost:4321
```

Tareas para Copilot (commits pequeños)
1) Bootstrap Astro + TS, BaseLayout, redirect en index.astro a /providers; .env.example
2) Tipos y cliente API (src/types/models.ts, src/lib/api.ts, src/lib/querystring.ts)
3) Página Providers: listado con búsqueda/paginación/orden + crear/editar/eliminar + toggle activo
4) Página Payments: listado con filtros/paginación/orden + crear + pagar/cancelar
5) Componentes comunes: Table, Pagination, SortHeader, StatusBadge, Toast
6) Estilo básico y manejo de errores (400/404/409/500)
7) README frontend con instrucciones

Criterios de aceptación
- Providers: buscar por nombre, ordenar, paginar, crear/editar/eliminar, alternar activo. La URL refleja filtros.
- Payments: filtrar por status y provider, ordenar, paginar, crear, pagar y cancelar con manejo de 409.
- Configurable por BACKEND_API_URL (por defecto http://localhost:8080).
- Sin errores uncaught en consola y UI responsive básica.

Notas
- Usa AbortController para cancelar búsquedas cuando el usuario escribe rápido (debounce).
- Mantén el mínimo JS en la página; usa islands solo donde sea necesario (formularios/acciones).
- Si deseas tipos a partir de Swagger, opcional: openapi-typescript sobre /v3/api-docs (no obligatorio).

Fin. Con esto Copilot puede generar la UI completa y tú podrás ajustarla rápido.