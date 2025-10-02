import type { APIContext } from 'astro';
export const prerender = false;

const BASE = 'http://app:8080';

export async function POST(ctx: APIContext) {
  console.debug('[delete provider] BASE=', BASE);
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

  // Validar que el ID no esté vacío
  if (!id || id.trim() === '') {
    console.error('DELETE request failed: ID is empty');
    return new Response('ID requerido', { status: 400 });
  }

  console.log(`Attempting to delete provider with ID: ${id}`);

  try {
    const res = await fetch(`${BASE}/api/providers/${id}`, {
      method: 'DELETE',
      headers: {
        'Content-Type': 'application/json'
      }
    }).catch(e => { console.error('[delete provider] network error', e); throw e; });

    console.log(`Backend response status: ${res.status}`);

    if (!res.ok) {
      const errorText = await res.text().catch(() => 'Error desconocido');
      console.error(`Backend error: ${res.status} - ${errorText}`);
      return new Response(`Error eliminando proveedor: ${res.status}`, { status: 400 });
    }

    console.log('Provider deleted successfully');
    const referer = ctx.request.headers.get('referer') || '/providers/';
    const next = new URL(referer);
    next.searchParams.set('toast', 'Proveedor eliminado exitosamente');
    return ctx.redirect(next.toString());

  } catch (error) {
    console.error('Network error during delete:', error);
    return new Response('Error de conexión', { status: 500 });
  }
}
