const fs = require('fs');
const path = require('path');

const propsPath = path.resolve(__dirname, '../../env.properties');
const outPath = path.resolve(__dirname, '../src/environments/environment.ts');

const raw = fs.readFileSync(propsPath, 'utf-8');

const vars = {};
for (const line of raw.split('\n')) {
  const trimmed = line.trim();
  if (!trimmed || trimmed.startsWith('#')) continue;
  const eq = trimmed.indexOf('=');
  if (eq < 0) continue;
  vars[trimmed.slice(0, eq).trim()] = trimmed.slice(eq + 1).trim();
}

// Resolve ${VAR} references
function resolve(value) {
  return value.replace(/\$\{(\w+)}/g, (_, key) => vars[key] ?? '');
}
for (const key of Object.keys(vars)) {
  vars[key] = resolve(vars[key]);
}

function toCamelCase(key) {
  return key
    .toLowerCase()
    .replace(/_([a-z])/g, (_, c) => c.toUpperCase());
}

// Only expose frontend-relevant keys
const frontendKeys = [
  'FRONTEND_URL',
  'BACKEND_URL',
  'API_PREFIX',
  'KEYCLOAK_BASE_URL',
  'KEYCLOAK_REALM',
  'KEYCLOAK_ISSUER_URI',
  'KEYCLOAK_CLIENT_ID',
];

const entries = frontendKeys
  .filter((k) => k in vars)
  .map((k) => `  ${toCamelCase(k)}: '${vars[k]}'`)
  .join(',\n');

const content = `// Auto-generated from env.properties — do not edit by hand
export const environment = {
  production: false,
${entries},
};
`;

fs.mkdirSync(path.dirname(outPath), { recursive: true });
fs.writeFileSync(outPath, content, 'utf-8');
console.log('Generated', outPath);
