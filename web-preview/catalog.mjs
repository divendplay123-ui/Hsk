import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const HSK_RES_DIR = path.resolve(__dirname, '../app/src/main/resources/hsk');

const TONE_MAP = {
  'ā': 'a', 'á': 'a', 'ǎ': 'a', 'à': 'a',
  'ē': 'e', 'é': 'e', 'ě': 'e', 'è': 'e',
  'ī': 'i', 'í': 'i', 'ǐ': 'i', 'ì': 'i',
  'ō': 'o', 'ó': 'o', 'ǒ': 'o', 'ò': 'o',
  'ū': 'u', 'ú': 'u', 'ǔ': 'u', 'ù': 'u',
  'ǖ': 'v', 'ǘ': 'v', 'ǚ': 'v', 'ǜ': 'v', 'ü': 'v'
};

export function normalizePinyin(input) {
  let out = '';
  for (const ch of String(input || '').toLowerCase()) {
    out += TONE_MAP[ch] ?? ch;
  }
  return out;
}

export function compactPinyin(normalized) {
  return normalized.replace(/[\s'’-]/g, '');
}

export function pinyinMatches(pinyin, query) {
  const normQ = normalizePinyin(query.trim());
  if (!normQ) return true;
  const compactQ = compactPinyin(normQ);
  const normP = normalizePinyin(pinyin);
  if (normP.includes(normQ)) return true;
  if (!compactQ) return false;
  const compactP = compactPinyin(normP);
  if (compactP.includes(compactQ)) return true;
  return compactP.replaceAll('v', 'u').includes(compactQ.replaceAll('v', 'u'));
}

export function parseExamples(raw) {
  if (!raw) return [];
  const result = [];
  for (const segment of raw.split(';')) {
    const trimmed = segment.trim();
    if (!trimmed) continue;
    const pipeCount = (trimmed.match(/\|/g) || []).length;
    const tildeCount = (trimmed.match(/~/g) || []).length;
    const delim = pipeCount >= 2 ? '|' : tildeCount >= 2 ? '~' : null;
    if (delim) {
      const idx1 = trimmed.indexOf(delim);
      const idx2 = trimmed.indexOf(delim, idx1 + 1);
      result.push({
        hanzi: trimmed.slice(0, idx1).trim(),
        pinyin: trimmed.slice(idx1 + 1, idx2).trim(),
        meaningRu: trimmed.slice(idx2 + 1).trim()
      });
    } else if (result.length > 0) {
      result[result.length - 1].meaningRu += `; ${trimmed}`;
    }
  }
  return result;
}

export function loadCharacters(filename) {
  const fullPath = path.join(HSK_RES_DIR, filename);
  const content = fs.readFileSync(fullPath, 'utf8');
  const entries = [];
  for (const rawLine of content.split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line) continue;
    const parts = line.split('\t');
    if (parts.length < 6) continue;
    entries.push({
      character: parts[0].trim(),
      level: Number.parseInt(parts[1].trim(), 10) || 1,
      pinyin: parts[2].trim(),
      meaningRu: parts[3].trim(),
      strokeCode: parts[4].trim(),
      strokeCount: parts[4].trim().length,
      radical: parts[5].trim(),
      examples: parseExamples(parts[6] ? parts[6].trim() : '')
    });
  }
  return entries;
}

export function loadWords(filename) {
  const fullPath = path.join(HSK_RES_DIR, filename);
  const content = fs.readFileSync(fullPath, 'utf8');
  const words = [];
  for (const rawLine of content.split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line) continue;
    const parts = line.split('\t');
    if (parts.length < 6) continue;
    const number = Number.parseInt(parts[0].trim(), 10);
    if (Number.isNaN(number)) continue;
    words.push({
      number,
      level: Number.parseInt(parts[1].trim(), 10) || 1,
      hanzi: parts[2].trim(),
      pinyin: parts[3].trim(),
      pos: parts[4].trim(),
      meaningRu: parts[5].trim(),
      meaningEn: parts[6] ? parts[6].trim() : ''
    });
  }
  return words;
}

export function loadStrokeSvgs(filename = 'hanzi_strokes_svg.tsv') {
  const fullPath = path.join(HSK_RES_DIR, filename);
  const content = fs.readFileSync(fullPath, 'utf8');
  const map = new Map();
  for (const rawLine of content.split(/\r?\n/)) {
    if (!rawLine.trim()) continue;
    const parts = rawLine.split('\t');
    if (parts.length < 2) continue;
    const char = parts[0].trim();
    const strokes = parts[1].split('|').map((s) => s.trim()).filter(Boolean);
    const medians = parts[2]
      ? parts[2].split('|').map((m) =>
          m.trim().split(/\s+/).filter(Boolean).map((pair) => {
            const [x, y] = pair.split(',').map(Number);
            return [x, y];
          })
        )
      : [];
    map.set(char, { character: char, strokes, medians });
  }
  return map;
}

export function countByLevel(items) {
  const counts = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
  for (const item of items) {
    if (counts[item.level] !== undefined) {
      counts[item.level] += 1;
    }
  }
  return counts;
}

let cachedCatalog = null;

export function getCatalog() {
  if (cachedCatalog) return cachedCatalog;
  const hsk30Chars = loadCharacters('hsk_chars.tsv');
  const hsk30Words = loadWords('hsk_words.tsv');
  const hsk20Chars = loadCharacters('hsk20_chars.tsv');
  const hsk20Words = loadWords('hsk20_words.tsv');
  const strokes = loadStrokeSvgs();

  cachedCatalog = {
    HSK30: {
      chars: hsk30Chars,
      words: hsk30Words,
      charCounts: countByLevel(hsk30Chars),
      wordCounts: countByLevel(hsk30Words)
    },
    HSK20: {
      chars: hsk20Chars,
      words: hsk20Words,
      charCounts: countByLevel(hsk20Chars),
      wordCounts: countByLevel(hsk20Words)
    },
    strokes
  };
  return cachedCatalog;
}

export function filterCharacters(chars, { level = null, query = '' } = {}) {
  const q = query.trim();
  return chars.filter((entry) => {
    if (level !== null && entry.level !== level) return false;
    if (!q) return true;
    return (
      entry.character.includes(q) ||
      entry.meaningRu.toLowerCase().includes(q.toLowerCase()) ||
      pinyinMatches(entry.pinyin, q) ||
      entry.examples.some(
        (ex) =>
          ex.hanzi.includes(q) ||
          ex.meaningRu.toLowerCase().includes(q.toLowerCase()) ||
          pinyinMatches(ex.pinyin, q)
      )
    );
  });
}

export function filterWords(words, { level = null, query = '' } = {}) {
  const q = query.trim();
  return words.filter((word) => {
    if (level !== null && word.level !== level) return false;
    if (!q) return true;
    return (
      word.hanzi.includes(q) ||
      word.meaningRu.toLowerCase().includes(q.toLowerCase()) ||
      word.meaningEn.toLowerCase().includes(q.toLowerCase()) ||
      pinyinMatches(word.pinyin, q) ||
      String(word.number) === q
    );
  });
}
