import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { getCatalog, filterCharacters, filterWords } from './catalog.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PORT = Number(process.env.PORT) || 3000;
const INDEX_HTML_PATH = path.join(__dirname, 'index.html');
const STUDIO_IMG_PATH = path.resolve(__dirname, '../app/src/main/res/drawable-nodpi/img_calligraphy_studio.jpg');

function sendJson(res, statusCode, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(statusCode, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-cache'
  });
  res.end(body);
}

const server = http.createServer((req, res) => {
  try {
    const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
    const pathname = url.pathname;

    if (pathname === '/' || pathname === '/index.html') {
      const html = fs.readFileSync(INDEX_HTML_PATH, 'utf8');
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
      res.end(html);
      return;
    }

    if (pathname === '/assets/studio.jpg' && fs.existsSync(STUDIO_IMG_PATH)) {
      res.writeHead(200, {
        'Content-Type': 'image/jpeg',
        'Cache-Control': 'public, max-age=3600'
      });
      fs.createReadStream(STUDIO_IMG_PATH).pipe(res);
      return;
    }

    if (pathname === '/api/catalog') {
      const catalog = getCatalog();
      const stdParam = url.searchParams.get('standard') === 'HSK20' ? 'HSK20' : 'HSK30';
      const mode = url.searchParams.get('mode') === 'words' ? 'words' : 'chars';
      const levelRaw = url.searchParams.get('level');
      const level = levelRaw ? Number.parseInt(levelRaw, 10) : null;
      const validLevel = Number.isInteger(level) && level >= 1 && level <= 5 ? level : null;
      const query = url.searchParams.get('q') || '';
      const stdData = catalog[stdParam];

      const items =
        mode === 'words'
          ? filterWords(stdData.words, { level: validLevel, query })
          : filterCharacters(stdData.chars, { level: validLevel, query });

      sendJson(res, 200, {
        standard: stdParam,
        mode,
        level: validLevel,
        totalMatches: items.length,
        charCounts: stdData.charCounts,
        wordCounts: stdData.wordCounts,
        totalChars: stdData.chars.length,
        totalWords: stdData.words.length,
        items: items.slice(0, 260)
      });
      return;
    }

    if (pathname.startsWith('/api/stroke/')) {
      const char = decodeURIComponent(pathname.slice('/api/stroke/'.length)).trim();
      const catalog = getCatalog();
      const glyph = catalog.strokes.get(char);
      const entry =
        catalog.HSK30.chars.find((c) => c.character === char) ||
        catalog.HSK20.chars.find((c) => c.character === char) ||
        null;
      if (!glyph && !entry) {
        sendJson(res, 404, { error: 'Character not found' });
        return;
      }
      sendJson(res, 200, {
        character: char,
        entry,
        strokes: glyph ? glyph.strokes : [],
        medians: glyph ? glyph.medians : []
      });
      return;
    }

    if (pathname === '/health') {
      sendJson(res, 200, { ok: true });
      return;
    }

    res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Not Found');
  } catch (err) {
    console.error('Server error:', err);
    sendJson(res, 500, { error: 'Internal server error' });
  }
});

server.listen(PORT, '0.0.0.0', () => {
  const catalog = getCatalog();
  console.log(
    `Hanzi HSK preview server listening on http://0.0.0.0:${PORT} ` +
      `(HSK 3.0: ${catalog.HSK30.chars.length} chars / ${catalog.HSK30.words.length} words)`
  );
});
