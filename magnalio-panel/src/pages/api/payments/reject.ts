// @ts-ignore tipos proporcionados por Astro
import type { APIContext } from 'astro';
export const prerender = false;

export async function POST(ctx: APIContext) {
  // @ts-ignore process disponible
  const BASE = (typeof process !== 'undefined' && (process.env.INTERNAL_API_BASE_URL || process.env.BACKEND_API_URL)) || 'http://app:8080';
  // eslint-disable-next-line no-console
  console.debug('[payments-api][reject] BASE=', BASE);
  try {
    const ct = ctx.request.headers.get('content-type') || '';
    let id = '';
    if (ct.includes('application/json')) {
      const json: any = await ctx.request.json().catch(() => ({}));
      id = String(json.id ?? '');
    } else {
      const form = await ctx.request.formData();
      const fid = form.get('id');
      id = typeof fid === 'string' ? fid : '';
    }
    if (!id) {
      const next = new URL('/approvals/', ctx.url);
      next.searchParams.set('toast','ID de pago inválido');
      return ctx.redirect(next.toString());
    }

    // Llamar al callback de aprobación con approved=false
    const res = await fetch(`${BASE}/api/payments/${id}/approval-callback?approved=false`, { method: 'POST' });

    const referer = ctx.request.headers.get('referer') || '/approvals/';
    const next = new URL(referer);
    if (!res.ok) {
      let detailText = '';
      try { detailText = await res.text(); } catch {}
      // eslint-disable-next-line no-console
      console.error('[payments-api][reject] backend error status=', res.status, 'detail=', detailText);
      next.searchParams.set('toast', detailText || 'Error rechazando el pago');
      return ctx.redirect(next.toString());
    }
    next.searchParams.set('toast','Pago rechazado');
    return ctx.redirect(next.toString());
  } catch {
    // eslint-disable-next-line no-console
    console.error('[payments-api][reject] network error');
    const next = new URL('/approvals/', ctx.url);
    next.searchParams.set('toast','No se pudo conectar con el backend');
    return ctx.redirect(next.toString());
  }
}
