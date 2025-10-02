import type { APIContext } from 'astro';
export const prerender = false;

const BASE = 'http://app:8080';

export async function POST(ctx: APIContext) {
  console.debug('[update provider] BASE=', BASE);
  const ct = ctx.request.headers.get('content-type') || '';
  let id = '';
  let body: { companyName: string; contactName: string; email?: string; phone?: string };
  if (ct.includes('application/json')) {
    const json = await ctx.request.json().catch(() => ({}));
    id = String(json.id ?? '');
    body = {
      companyName: String(json.companyName ?? ''),
      contactName: String(json.contactName ?? ''),
      email: json.email ? String(json.email) : undefined,
      phone: json.phone ? String(json.phone) : undefined,
    };
  } else if (ct.includes('application/x-www-form-urlencoded') || ct.includes('multipart/form-data')) {
    const form = await ctx.request.formData();
    id = String(form.get('id') ?? '');
    body = {
      companyName: String(form.get('companyName') ?? ''),
      contactName: String(form.get('contactName') ?? ''),
      email: String(form.get('email') ?? ''),
      phone: String(form.get('phone') ?? ''),
    };
  } else {
    return new Response('Unsupported Content-Type', { status: 415 });
  }
  const res = await fetch(`${BASE}/api/providers/${id}`, { method:'PUT', headers:{'Content-Type':'application/json','Accept':'application/json'}, body: JSON.stringify(body)}).catch(e => { console.error('[update provider] network error', e); throw e; });
  if (!res.ok) return new Response('Error actualizando', { status: 400 });
  const referer = ctx.request.headers.get('referer') || '/providers/';
  const next = new URL(referer);
  next.searchParams.set('toast','Proveedor actualizado');
  return ctx.redirect(next.toString());
}
