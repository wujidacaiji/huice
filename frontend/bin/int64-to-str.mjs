/**
 * 将 openapi spec 中的 int64 类型转换为 string
 * 避免前端 JavaScript 精度丢失问题
 * 
 * 用法: node bin/int64-to-str.mjs
 */
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const specDir = path.resolve(__dirname, '../spec');

function transformInt64ToStr(obj) {
  if (Array.isArray(obj)) {
    obj.forEach(item => transformInt64ToStr(item));
  } else if (obj && typeof obj === 'object') {
    if (obj.type === 'integer' && obj.format === 'int64') {
      obj.type = 'string';
      delete obj.format;
    }
    for (const key of Object.keys(obj)) {
      transformInt64ToStr(obj[key]);
    }
  }
}

const files = fs.readdirSync(specDir).filter(f => f.endsWith('.json'));

for (const file of files) {
  const filePath = path.join(specDir, file);
  const content = JSON.parse(fs.readFileSync(filePath, 'utf-8'));
  transformInt64ToStr(content);
  fs.writeFileSync(filePath, JSON.stringify(content, null, 2), 'utf-8');
  console.log(`✓ ${file}: int64 -> string`);
}
