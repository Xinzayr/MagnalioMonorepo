# Magnalio Panel (Astro)

UI simple y funcional para gestionar Proveedores y Pagos contra el backend Magnalio.

## Configuración

1. Copia `.env.example` a `.env` y ajusta `PUBLIC_API_BASE_URL` si tu backend no está en `http://localhost:8080`.
2. Instala dependencias y arranca:

```pwsh
pnpm install
pnpm dev
```

UI en `http://localhost:4321` (o el puerto mostrado por Astro).

## Características

- Providers: buscar, ordenar, paginar, crear/editar/eliminar, alternar activo.
- Payments: filtrar por status/proveedor, ordenar, paginar, crear, pagar y cancelar (maneja 409).
- Payments: filtrar por status (CREATED/PAID/CANCELLED) y proveedor, ordenar, paginar, crear, pagar y cancelar (maneja 400/404/409).

## Estructura

- `src/pages/providers/` y `src/pages/payments/`: páginas y endpoints de acciones.
- `src/lib/api.ts`: cliente fetch.
- `src/types/models.ts`: tipos TS.
- `src/layouts/BaseLayout.astro`: layout + navbar.
- `src/styles/globals.css`: estilo minimal oscuro.
