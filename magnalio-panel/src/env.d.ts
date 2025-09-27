/// <reference types="astro/client" />

interface ImportMetaEnv {
  readonly BACKEND_API_URL?: string;
  readonly PUBLIC_API_BASE_URL?: string;
}
interface ImportMeta {
  readonly env: ImportMetaEnv;
}
