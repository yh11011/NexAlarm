import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const srcDir = path.resolve(__dirname, '..', 'src');

const FORBIDDEN = [
  { term: '行程群組', reason: '統一改稱「組合」' },
  { term: '群組', reason: '統一改稱「組合」' },
  { term: '付費版', reason: '統一改稱「Pro」' },
  { term: 'Premium', reason: '統一改稱「Pro」' },
  { term: '9:41', reason: '勿使用 iPhone 招牌時間，改用 Android 07:00' },
  { term: 'ChatGPT', reason: 'AI 畫面保持品牌中立' },
  { term: 'Gemini', reason: 'AI 畫面保持品牌中立' },
  { term: 'Claude', reason: 'AI 畫面保持品牌中立' },
];

function walk(dir) {
  const out = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) out.push(...walk(full));
    else if (/\.(ts|tsx)$/.test(entry.name)) out.push(full);
  }
  return out;
}

let violations = 0;
for (const file of walk(srcDir)) {
  const content = fs.readFileSync(file, 'utf8');
  const lines = content.split('\n');
  lines.forEach((line, idx) => {
    // Allow comments documenting why a rule exists
    const trimmed = line.trim();
    if (trimmed.startsWith('//') || trimmed.startsWith('*') || trimmed.startsWith('/*')) {
      return;
    }
    for (const rule of FORBIDDEN) {
      if (line.includes(rule.term)) {
        console.error(
          `[lint-copy] ${path.relative(srcDir, file)}:${idx + 1} contains forbidden "${rule.term}" (${rule.reason})`,
        );
        violations++;
      }
    }
  });
}

if (violations > 0) {
  console.error(`\nFailed with ${violations} copy violation(s).`);
  process.exit(1);
}

console.log('lint-copy passed: zero forbidden terms in src/');
