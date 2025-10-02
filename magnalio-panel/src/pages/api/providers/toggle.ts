import type { APIContext } from 'astro';
export const prerender = false;

const BASE = 'http://app:8080';

export async function POST(ctx: APIContext) {
  console.debug('[toggle provider] BASE=', BASE);
  const ct = ctx.request.headers.get('content-type') || '';
  let id = '';
  let active = false;
  if (ct.includes('application/json')) {
    const json = await ctx.request.json().catch(() => ({}));
    id = String(json.id ?? '');
    active = String(json.active) === 'true' || json.active === true;
  } else if (ct.includes('application/x-www-form-urlencoded') || ct.includes('multipart/form-data')) {
    const form = await ctx.request.formData();
    id = String(form.get('id') ?? '');
    active = String(form.get('active')) === 'true';
  } else {
    return new Response('Unsupported Content-Type', { status: 415 });
  }
  const res = await fetch(`${BASE}/api/providers/${id}/status?active=${active}`, { method:'PUT' }).catch(e => { console.error('[toggle provider] network error', e); throw e; });
  if (!res.ok) return new Response('Error estado', { status: 400 });
  const referer = ctx.request.headers.get('referer') || '/providers/';
  const next = new URL(referer);
  next.searchParams.set('toast','Estado actualizado');
  return ctx.redirect(next.toString());
}
