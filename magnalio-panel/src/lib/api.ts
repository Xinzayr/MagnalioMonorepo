import type { PageResponse, Payment, PaymentStatus, Provider } from "../types/models";

// Soporte dual: PUBLIC_API_BASE_URL (visible al navegador) e INTERNAL_API_BASE_URL (uso SSR dentro del contenedor)
// Prioridades:
//  - En navegador: window.__PUBLIC_API_BASE_URL || import.meta.env.PUBLIC_API_BASE_URL || fallback localhost
//  - En SSR: process.env.INTERNAL_API_BASE_URL || import.meta.env.INTERNAL_API_BASE_URL || process.env.PUBLIC_API_BASE_URL || import.meta.env.PUBLIC_API_BASE_URL || BACKEND_API_URL || localhost
// Permitimos inyección opcional de variable global si se desea en un script.
// @ts-ignore
const isBrowser = typeof window !== 'undefined';
// @ts-ignore
const globalPublic = isBrowser ? (window.__PUBLIC_API_BASE_URL || undefined) : undefined;
// @ts-ignore
const runtimePublic = !isBrowser && typeof process !== 'undefined' ? process.env.PUBLIC_API_BASE_URL : undefined;
// @ts-ignore
const runtimeInternal = !isBrowser && typeof process !== 'undefined' ? (process.env.INTERNAL_API_BASE_URL || process.env.BACKEND_API_URL) : undefined;
// Build-time vars
const buildPublic = (import.meta as any).env?.PUBLIC_API_BASE_URL;
const buildInternal = (import.meta as any).env?.INTERNAL_API_BASE_URL;
const buildLegacy = (import.meta as any).env?.BACKEND_API_URL;

const BASE = isBrowser
  ? (globalPublic || buildPublic || 'http://localhost:8080')
  : (runtimeInternal || buildInternal || runtimePublic || buildPublic || buildLegacy || 'http://localhost:8080');

// Exponer para debug (no afecta producción)
// @ts-ignore
if (!isBrowser) { console.debug('[api.ts] BASE seleccionado:', BASE); }

async function fetchJSON<T>(url: string, init?: RequestInit): Promise<T> {
  const res = await fetch(url, {
    ...init,
    cache: 'no-store',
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
  listAll: () => fetchJSON<Provider[]>(`${BASE}/api/providers?__ts=${Date.now()}`),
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
  list: (status?: PaymentStatus) => {
    const q = new URLSearchParams();
    if (status) { q.set('status', status); }
    q.set('__ts', String(Date.now()));
    const qs = q.toString();
    return fetchJSON<Payment[]>(`${BASE}/api/payments?${qs}`);
  },
  listByProvider: (providerId: string) =>
    fetchJSON<Payment[]>(`${BASE}/api/payments/by-provider/${providerId}`),
  listPage: (p: { status?: PaymentStatus; providerId?: string; page?: number; size?: number; sort?: 'createdAt'|'paidAt'|'amount'|'status'; dir?: 'ASC'|'DESC'; }) => {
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
  submitApproval: (id: string) =>
    fetchJSON<Payment>(`${BASE}/api/payments/${id}/submit-approval`, { method: 'POST' }),
};
