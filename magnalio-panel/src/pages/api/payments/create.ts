// @ts-ignore Astro runtime provee tipos, suprimir advertencia en análisis aislado
import type { APIContext } from 'astro';
export const prerender = false;

export async function POST(ctx: APIContext) {
  // @ts-ignore process está disponible en runtime Node del adapter
  const BASE = (typeof process !== 'undefined' && (process.env.INTERNAL_API_BASE_URL || process.env.BACKEND_API_URL)) || 'http://app:8080';
  // Log sólo en entorno SSR (no navegador) para diagnosticar
  // eslint-disable-next-line no-console
  console.debug('[payments-api][create] BASE=', BASE);
  const ct = (ctx.request.headers.get('content-type') || '').toLowerCase();
  let body: { providerId: string; amount: number; description: string } = { providerId: '', amount: 0, description: '' };
  try {
    if (ct.includes('application/json')) {
      const json = await ctx.request.json().catch(() => ({}));
      body = {
        providerId: String(json.providerId ?? '').trim(),
        amount: Number(json.amount ?? 0),
        description: String(json.description ?? '').trim(),
      };
    } else if (ct.includes('application/x-www-form-urlencoded') || ct.includes('multipart/form-data') || ct.includes('text/plain')) {
      const form = await ctx.request.formData();
      body = {
        providerId: String(form.get('providerId') ?? '').trim(),
        amount: Number(form.get('amount') ?? 0),
        description: String(form.get('description') ?? '').trim(),
      };
    } else {
      // Fallback final: intentar leer texto y parsear URLSearchParams
      const text = await ctx.request.text().catch(() => '');
      const params = new URLSearchParams(text);
      body = {
        providerId: String(params.get('providerId') ?? '').trim(),
        amount: Number(params.get('amount') ?? 0),
        description: String(params.get('description') ?? '').trim(),
      };
    }

    // Validación mínima
    if (!body.providerId || !body.description || !(body.amount > 0)) {
      const next = new URL('/payments/', ctx.url);
      next.searchParams.set('toast', 'Completa proveedor, descripción y monto > 0');
      return ctx.redirect(next.toString());
    }

    const res = await fetch(`${BASE}/api/payments`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
      body: JSON.stringify(body),
    });
    if (!res.ok) {
      let detailText = '';
      try { detailText = await res.text(); } catch {}
      // eslint-disable-next-line no-console
      console.error('[payments-api][create] backend error status=', res.status, 'detail=', detailText);
      const next = new URL('/payments/', ctx.url);
      next.searchParams.set('toast', detailText || 'Error creando pago');
      return ctx.redirect(next.toString());
    }
  } catch {
    // eslint-disable-next-line no-console
    console.error('[payments-api][create] network error al conectar con backend');
    const next = new URL('/payments/', ctx.url);
    next.searchParams.set('toast', 'No se pudo conectar con el backend');
    return ctx.redirect(next.toString());
  }

  const next = new URL('/payments/', ctx.url);
  next.searchParams.set('toast','Pago creado');
  return ctx.redirect(next.toString());
}
