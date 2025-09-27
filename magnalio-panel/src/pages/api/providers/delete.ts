import type { APIContext } from 'astro';
export const prerender = false;

export async function POST(ctx: APIContext) {
  const BASE = import.meta.env.BACKEND_API_URL ?? 'http://localhost:8080';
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
  const res = await fetch(`${BASE}/api/providers/${id}`, { method:'DELETE' });
  if (!res.ok) return new Response('Error eliminando', { status: 400 });
  const referer = ctx.request.headers.get('referer') || '/providers/';
  const next = new URL(referer);
  next.searchParams.set('toast','Proveedor eliminado');
  return ctx.redirect(next.toString());
}
