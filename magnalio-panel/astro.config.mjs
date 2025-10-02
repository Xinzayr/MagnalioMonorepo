// @ts-check
import node from '@astrojs/node';
import { defineConfig } from 'astro/config';

// https://astro.build/config
export default defineConfig({
	server: { host: true, port: 4321 },
	output: 'server',
	adapter: node({ mode: 'standalone' })
});
