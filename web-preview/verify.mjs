import { getCatalog } from './catalog.mjs';

const catalog = getCatalog();

for (const std of ['HSK30', 'HSK20']) {
  const uniChars = new Set(catalog[std].chars.filter((c) => c.level === 5).map((c) => c.character));
  const hskChars = new Set(catalog[std].chars.filter((c) => c.level !== 5).map((c) => c.character));
  for (const ch of uniChars) {
    if (hskChars.has(ch)) {
      throw new Error(`Duplicate character '${ch}' found in both UNI and HSK 1-4 (${std})`);
    }
  }
  const uniWords = new Set(catalog[std].words.filter((w) => w.level === 5).map((w) => w.hanzi));
  const hskWords = new Set(catalog[std].words.filter((w) => w.level !== 5).map((w) => w.hanzi));
  for (const w of uniWords) {
    if (hskWords.has(w)) {
      throw new Error(`Duplicate word '${w}' found in both UNI and HSK 1-4 (${std})`);
    }
  }
}

console.log(
  `Hanzi HSK catalog verified: HSK 3.0 (${catalog.HSK30.chars.length} chars, ${catalog.HSK30.words.length} words) | HSK 2.0 (${catalog.HSK20.chars.length} chars, ${catalog.HSK20.words.length} words) | ${catalog.strokes.size} SVG glyphs.`
);
