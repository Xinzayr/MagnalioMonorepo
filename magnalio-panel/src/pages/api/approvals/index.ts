// Stub simple para el flujo de aprobaciones.
// Responde a POST /api/approvals con un objeto { id: <uuid> }
// Ignora la carga útil pero la registra para depuración.
// Esto permite que el backend cambie estado a PENDING_APPROVAL sin depender de un microservicio real.
export const prerender = false;

function uuidv4() {
  // Generador simple (no criptográficamente seguro) suficiente para stub
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => {
    const r = (Math.random() * 16) | 0;
    const v = c === 'x' ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

export async function POST({ request }: { request: Request }) {
  let bodyText = '';
  try { bodyText = await request.text(); } catch {}
  // eslint-disable-next-line no-console
  console.debug('[approvals-stub] solicitud recibida body=', bodyText);
  const id = uuidv4();
  return new Response(JSON.stringify({ id }), {
    status: 201,
    headers: { 'Content-Type': 'application/json' }
  });
}

export async function GET() {
  return new Response(JSON.stringify({ message: 'approvals stub ok' }), {
    status: 200,
    headers: { 'Content-Type': 'application/json' }
  });
}
