// @ts-ignore tipos proporcionados por Astro
import type { APIContext } from 'astro';
export const prerender = false;

export async function POST(ctx: APIContext) {
  // @ts-ignore process disponible
  const BASE = (typeof process !== 'undefined' && (process.env.INTERNAL_API_BASE_URL || process.env.BACKEND_API_URL)) || 'http://app:8080';
  // eslint-disable-next-line no-console
  console.debug('[payments-api][cancel] BASE=', BASE);
  const ct = ctx.request.headers.get('content-type') || '';
  let id = '';
  if (ct.includes('application/json')) {
    const json = await ctx.request.json().catch(() => ({}));
    id = String(json.id ?? '');
  } else if (ct.includes('application/x-www-form-urlencoded') || ct.includes('multipart/form-data')) {
    const form = await ctx.request.formData();
    id = String(form.get('id') ?? '');
  } else {
    return new Response('Unsupported Content-Type', { status: 415 });
  }
  const res = await fetch(`${BASE}/api/payments/${id}/cancel`, { method:'POST' });
  if (!res.ok) {
    let detailText = '';
    try { detailText = await res.text(); } catch {}
    // eslint-disable-next-line no-console
    console.error('[payments-api][cancel] backend error status=', res.status, 'detail=', detailText);
    const referer = ctx.request.headers.get('referer') || '/payments/';
    const next = new URL(referer);
    const msg = detailText || (res.status === 409 ? 'Conflicto al cancelar' : 'Error cancelando');
    next.searchParams.set('toast', msg);
    return ctx.redirect(next.toString());
  }
  const referer = ctx.request.headers.get('referer') || '/payments/';
  const next = new URL(referer);
  next.searchParams.set('toast','Pago cancelado');
  return ctx.redirect(next.toString());
}
