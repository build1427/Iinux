import express from 'express';
import fs from 'fs';
import path from 'path';
import { execSync } from 'child_process';
import zlib from 'zlib';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const ANDROID_ROOT = path.resolve(__dirname, 'android');
const MOBILE_OS_ROOT = path.resolve(__dirname, 'mobile-os');
const DIST_ROOT = path.resolve(__dirname, 'dist');
const PORT = 3000;

interface ProjectFileNode {
  path: string;
  name: string;
  sizeBytes: number;
  lines: number;
  category: string;
}

function classifyFile(relPath: string): string {
  if (relPath.endsWith('.kt')) {
    if (relPath.includes('/test/') || relPath.includes('/androidTest/')) return 'Tests';
    return 'Kotlin Source';
  }
  if (relPath.endsWith('.kts') || relPath.endsWith('.toml') || relPath.endsWith('.properties') || relPath.endsWith('.pro') || relPath.endsWith('.sh')) {
    return 'Gradle & Build';
  }
  if (relPath.endsWith('.xml')) return 'Manifest & Resources';
  if (relPath.endsWith('.md')) return 'Documentation';
  if (
    relPath.endsWith('.ini') ||
    relPath.endsWith('.service') ||
    relPath.endsWith('.json') ||
    relPath.includes('security/')
  ) {
    return 'Mobile OS Config';
  }
  return 'Other';
}

const IGNORED_ANDROID_DIRS = new Set(['build', '.gradle', 'release-artifacts']);

function collectProjectFiles(dir: string, base: string): ProjectFileNode[] {
  if (!fs.existsSync(dir)) return [];
  const results: ProjectFileNode[] = [];
  const entries = fs.readdirSync(dir, { withFileTypes: true }).sort((a, b) => a.name.localeCompare(b.name));

  for (const entry of entries) {
    if (entry.isDirectory() && IGNORED_ANDROID_DIRS.has(entry.name)) {
      continue;
    }
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      results.push(...collectProjectFiles(fullPath, base));
    } else if (entry.isFile()) {
      const relPath = path.relative(base, fullPath).replace(/\\/g, '/');
      const content = fs.readFileSync(fullPath, 'utf-8');
      results.push({
        path: relPath,
        name: entry.name,
        sizeBytes: Buffer.byteLength(content, 'utf-8'),
        lines: content.split('\n').length,
        category: classifyFile(relPath),
      });
    }
  }
  return results;
}

// CRC32 table for pure-Node ZIP builder
const crcTable = (() => {
  const table = new Uint32Array(256);
  for (let i = 0; i < 256; i++) {
    let c = i;
    for (let k = 0; k < 8; k++) {
      c = (c & 1) !== 0 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    }
    table[i] = c >>> 0;
  }
  return table;
})();

function crc32(buf: Buffer): number {
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) {
    c = crcTable[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  }
  return (c ^ 0xffffffff) >>> 0;
}

function createZipFromDirectory(rootDir: string, archivePrefix: string): Buffer {
  const files = collectProjectFiles(rootDir, rootDir);
  const localParts: Buffer[] = [];
  const centralParts: Buffer[] = [];
  let offset = 0;

  for (const file of files) {
    const fullPath = path.join(rootDir, file.path);
    const rawData = fs.readFileSync(fullPath);
    const compressed = zlib.deflateRawSync(rawData);
    const checksum = crc32(rawData);
    const nameBuf = Buffer.from(`${archivePrefix}/${file.path}`, 'utf-8');

    const localHeader = Buffer.alloc(30);
    localHeader.writeUInt32LE(0x04034b50, 0);
    localHeader.writeUInt16LE(20, 4);
    localHeader.writeUInt16LE(0, 6);
    localHeader.writeUInt16LE(8, 8); // deflate
    localHeader.writeUInt16LE(0, 10);
    localHeader.writeUInt16LE(0, 12);
    localHeader.writeUInt32LE(checksum, 14);
    localHeader.writeUInt32LE(compressed.length, 18);
    localHeader.writeUInt32LE(rawData.length, 22);
    localHeader.writeUInt16LE(nameBuf.length, 26);
    localHeader.writeUInt16LE(0, 28);

    localParts.push(localHeader, nameBuf, compressed);

    const centralHeader = Buffer.alloc(46);
    centralHeader.writeUInt32LE(0x02014b50, 0);
    centralHeader.writeUInt16LE(20, 4);
    centralHeader.writeUInt16LE(20, 6);
    centralHeader.writeUInt16LE(0, 8);
    centralHeader.writeUInt16LE(8, 10);
    centralHeader.writeUInt16LE(0, 12);
    centralHeader.writeUInt16LE(0, 14);
    centralHeader.writeUInt32LE(checksum, 16);
    centralHeader.writeUInt32LE(compressed.length, 20);
    centralHeader.writeUInt32LE(rawData.length, 24);
    centralHeader.writeUInt16LE(nameBuf.length, 28);
    centralHeader.writeUInt16LE(0, 30);
    centralHeader.writeUInt16LE(0, 32);
    centralHeader.writeUInt16LE(0, 34);
    centralHeader.writeUInt16LE(0, 36);
    centralHeader.writeUInt32LE(0, 38);
    centralHeader.writeUInt32LE(offset, 42);

    centralParts.push(centralHeader, nameBuf);
    offset += localHeader.length + nameBuf.length + compressed.length;
  }

  const centralDirBuf = Buffer.concat(centralParts);
  const endRecord = Buffer.alloc(22);
  endRecord.writeUInt32LE(0x06054b50, 0);
  endRecord.writeUInt16LE(0, 4);
  endRecord.writeUInt16LE(0, 6);
  endRecord.writeUInt16LE(files.length, 8);
  endRecord.writeUInt16LE(files.length, 10);
  endRecord.writeUInt32LE(centralDirBuf.length, 12);
  endRecord.writeUInt32LE(offset, 16);
  endRecord.writeUInt16LE(0, 20);

  return Buffer.concat([...localParts, centralDirBuf, endRecord]);
}

function checkBinary(name: string): boolean {
  try {
    execSync(`which ${name}`, { stdio: 'ignore' });
    return true;
  } catch {
    return false;
  }
}

function resolveProjectRoot(rootParam: unknown): { name: 'android' | 'mobile-os'; dir: string } {
  if (rootParam === 'mobile-os') {
    return { name: 'mobile-os', dir: MOBILE_OS_ROOT };
  }
  return { name: 'android', dir: ANDROID_ROOT };
}

async function startServer() {
  const app = express();
  app.disable('x-powered-by');
  app.use((_req, res, next) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Referrer-Policy', 'no-referrer');
    next();
  });
  app.use(express.json());

  app.get('/api/environment', (_req, res) => {
    const files = collectProjectFiles(ANDROID_ROOT, ANDROID_ROOT);
    const mobileOsFiles = collectProjectFiles(MOBILE_OS_ROOT, MOBILE_OS_ROOT);
    res.json({
      runtime: 'Node.js + Express + Vite',
      nodeVersion: process.version,
      platform: `${process.platform} (${process.arch})`,
      toolchains: {
        java: checkBinary('java'),
        gradle: checkBinary('gradle'),
        adb: checkBinary('adb'),
        sdkmanager: checkBinary('sdkmanager'),
      },
      androidProjectFiles: files.length,
      mobileOsFiles: mobileOsFiles.length,
      totalLines: files.reduce((sum, f) => sum + f.lines, 0),
      apkCompilationNotice:
        'JDK and Android SDK are not installed in this cloud web container. Download the complete /android project archive and compile in Android Studio or via ./gradlew assembleDebug.',
    });
  });

  app.get('/api/project/tree', (req, res) => {
    const target = resolveProjectRoot(req.query.root);
    const files = collectProjectFiles(target.dir, target.dir);
    res.json({ root: target.name, files });
  });

  app.get('/api/project/file', (req, res) => {
    const requested = typeof req.query.path === 'string' ? req.query.path : '';
    if (!requested) {
      res.status(400).json({ error: 'Missing path query parameter.' });
      return;
    }
    const target = resolveProjectRoot(req.query.root);
    const resolved = path.resolve(target.dir, requested);
    if (!resolved.startsWith(target.dir + path.sep)) {
      res.status(403).json({ error: 'Invalid path.' });
      return;
    }
    if (!fs.existsSync(resolved) || !fs.statSync(resolved).isFile()) {
      res.status(404).json({ error: 'File not found.' });
      return;
    }
    const content = fs.readFileSync(resolved, 'utf-8');
    res.json({ root: target.name, path: requested, content });
  });

  app.get('/api/project/download', (req, res) => {
    const target = resolveProjectRoot(req.query.target);
    if (!fs.existsSync(target.dir)) {
      res.status(404).json({ error: `${target.name} project directory missing.` });
      return;
    }
    const archiveName = target.name === 'mobile-os' ? 'tawfiq-mobile-os' : 'tawfiq-android';
    const zipBuffer = createZipFromDirectory(target.dir, archiveName);
    res.setHeader('Content-Type', 'application/zip');
    res.setHeader('Content-Disposition', `attachment; filename="${archiveName}-project.zip"`);
    res.send(zipBuffer);
  });

  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    app.use(express.static(DIST_ROOT));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(DIST_ROOT, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`TAWFIQ Engineering Console listening on http://0.0.0.0:${PORT}`);
  });
}

startServer();
