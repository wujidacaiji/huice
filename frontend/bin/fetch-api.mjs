import { writeFileSync, mkdirSync } from 'node:fs';
import { dirname } from 'node:path';

const url = process.argv[2] || 'http://127.0.0.1:8080/v3/api-docs';
const output = process.argv[3] || 'spec/server.json';

const res = await fetch(url);
if (!res.ok) {
  console.error(`Failed to fetch ${url}: ${res.status} ${res.statusText}`);
  process.exit(1);
}

const body = await res.text();
mkdirSync(dirname(output), { recursive: true });
writeFileSync(output, body, 'utf-8');
console.log(`Fetched ${url} -> ${output}`);
