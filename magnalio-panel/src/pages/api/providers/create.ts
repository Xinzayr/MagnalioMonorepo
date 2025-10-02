import type { APIContext } from 'astro';
export const prerender = false;

const BASE = 'http://app:8080';

export async function POST(ctx: APIContext) {
  // Debug base
  console.debug('[create provider] BASE=', BASE);
  const ct = (ctx.request.headers.get('content-type') || '').toLowerCase();
  let body: { companyName: string; contactName: string; email?: string; phone?: string } = { companyName: '', contactName: '' };
  if (ct.includes('application/json')) {
    const json = await ctx.request.json().catch(() => ({}));
    const companyName = String(json.companyName ?? '').trim();
    const contactName = String(json.contactName ?? '').trim();
    const email = (json.email ? String(json.email) : '').trim();
    const phone = (json.phone ? String(json.phone) : '').trim();
  body = { companyName, contactName, email: email || undefined, phone: phone || undefined };
  } else if (ct.includes('application/x-www-form-urlencoded') || ct.includes('multipart/form-data') || ct.includes('text/plain')) {
    const form = await ctx.request.formData();
    const companyName = String(form.get('companyName') ?? '').trim();
    const contactName = String(form.get('contactName') ?? '').trim();
    const email = String(form.get('email') ?? '').trim();
    const phone = String(form.get('phone') ?? '').trim();
  body = { companyName, contactName, email: email || undefined, phone: phone || undefined };
  } else {
    // Fallback: intenta formData, luego JSON y por último URLSearchParams desde texto
    try {
      const form = await ctx.request.formData();
      const companyName = String(form.get('companyName') ?? '').trim();
      const contactName = String(form.get('contactName') ?? '').trim();
      const email = String(form.get('email') ?? '').trim();
      const phone = String(form.get('phone') ?? '').trim();
  body = { companyName, contactName, email: email || undefined, phone: phone || undefined };
    } catch {
      try {
        const json = await ctx.request.json();
        const companyName = String((json as any).companyName ?? '').trim();
        const contactName = String((json as any).contactName ?? '').trim();
        const email = ((json as any).email ? String((json as any).email) : '').trim();
        const phone = ((json as any).phone ? String((json as any).phone) : '').trim();
  body = { companyName, contactName, email: email || undefined, phone: phone || undefined };
      } catch {
        const text = await ctx.request.text();
        const params = new URLSearchParams(text);
        const companyName = String(params.get('companyName') ?? '').trim();
        const contactName = String(params.get('contactName') ?? '').trim();
        const email = String(params.get('email') ?? '').trim();
        const phone = String(params.get('phone') ?? '').trim();
        body = { companyName, contactName, email: email || undefined, phone: phone || undefined };
      }
    }
  }
  // Validación mínima
  if (!body.companyName || !body.contactName) {
    const next = new URL('/providers/', ctx.url);
    next.searchParams.set('toast', 'Company y Contact son requeridos');
    return ctx.redirect(next.toString());
  }
  try {
    const res = await fetch(`${BASE}/api/providers`, { method:'POST', headers:{'Content-Type':'application/json','Accept':'application/json'}, body: JSON.stringify(body)}).catch(e => {
      console.error('[create provider] network error', e);
      throw e;
    });
    if (!res.ok) {
      let detailText = '';
      try { detailText = await res.text(); } catch {}
      const next = new URL('/providers/', ctx.url);
      const msg = detailText || 'Error creando proveedor';
      next.searchParams.set('toast', msg);
      return ctx.redirect(next.toString());
    }
  } catch (err: any) {
    console.error('[create provider] catch error', err);
    const next = new URL('/providers/', ctx.url);
    next.searchParams.set('toast', 'No se pudo conectar con el backend');
    return ctx.redirect(next.toString());
  }
  const next = new URL('/providers/', ctx.url);
  next.searchParams.set('toast','Proveedor creado');
  return ctx.redirect(next.toString());
}
