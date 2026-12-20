// 构建后把静态资源复制进 standalone 目录，使 node .next/standalone/server.js 可直接运行。
// 不使用 fs.cpSync：Node 24.11 在 Windows 上复制该目录会异常退出（0xC0000409）。
import { existsSync, mkdirSync, readdirSync, copyFileSync } from "node:fs";
import { join } from "node:path";

function copyDirectory(source, target) {
  if (!existsSync(source)) {
    return;
  }
  mkdirSync(target, { recursive: true });
  for (const entry of readdirSync(source, { withFileTypes: true })) {
    const sourcePath = join(source, entry.name);
    const targetPath = join(target, entry.name);
    if (entry.isDirectory()) {
      copyDirectory(sourcePath, targetPath);
    } else {
      copyFileSync(sourcePath, targetPath);
    }
  }
}

copyDirectory(".next/static", ".next/standalone/.next/static");
copyDirectory("public", ".next/standalone/public");
