export function buildUrl(basePath: string, params: Record<string, any>) {
  const url = new URL(basePath, 'http://x');
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') url.searchParams.set(k, String(v));
  });
  return url.pathname + url.search;
}
