import type { APIContext } from 'astro';
export const prerender = false;

export async function POST(ctx: APIContext) {
  const BASE = import.meta.env.BACKEND_API_URL ?? 'http://localhost:8080';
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
    
    // Llamar al callback de aprobación con approved=true
    const res = await fetch(`${BASE}/api/payments/${id}/approval-callback?approved=true`, { 
      method: 'POST' 
    });
    
    const referer = ctx.request.headers.get('referer') || '/approvals/';
    const next = new URL(referer);
    if (!res.ok) {
      let detailText = '';
      try { detailText = await res.text(); } catch {}
      next.searchParams.set('toast', detailText || 'Error aprobando el pago');
      return ctx.redirect(next.toString());
    }
    next.searchParams.set('toast','Pago aprobado exitosamente');
    return ctx.redirect(next.toString());
  } catch {
    const next = new URL('/approvals/', ctx.url);
    next.searchParams.set('toast','No se pudo conectar con el backend');
    return ctx.redirect(next.toString());
  }
}