import test from 'node:test';
import assert from 'node:assert/strict';
import {
  getCatalog,
  filterCharacters,
  filterWords,
  pinyinMatches
} from './catalog.mjs';

const LESSON_15_CHARS = ['样', '热', '冷', '雨', '来', '以', '爱', '些', '果', '冰', '喂', '睡', '觉', '视', '喜', '欢'];

test('HSK 3.0 and HSK 2.0 catalog counts match Lessons 1-15 with zero duplicates', () => {
  const catalog = getCatalog();

  // HSK 3.0
  assert.deepEqual(catalog.HSK30.wordCounts, { 1: 300, 2: 200, 3: 500, 4: 1000, 5: 75 });
  assert.equal(catalog.HSK30.words.length, 2075);
  assert.deepEqual(catalog.HSK30.charCounts, { 1: 81, 2: 115, 3: 268, 4: 435, 5: 206 });
  assert.equal(catalog.HSK30.chars.length, 1105);

  // HSK 2.0
  assert.deepEqual(catalog.HSK20.wordCounts, { 1: 150, 2: 150, 3: 300, 4: 600, 5: 97 });
  assert.equal(catalog.HSK20.words.length, 1297);
  assert.deepEqual(catalog.HSK20.charCounts, { 1: 21, 2: 156, 3: 250, 4: 441, 5: 206 });
  assert.equal(catalog.HSK20.chars.length, 1074);

  for (const std of ['HSK30', 'HSK20']) {
    const uniChars = new Set(catalog[std].chars.filter((c) => c.level === 5).map((c) => c.character));
    const hskChars = new Set(catalog[std].chars.filter((c) => c.level !== 5).map((c) => c.character));
    for (const ch of uniChars) {
      assert.equal(hskChars.has(ch), false, `Duplicate char ${ch} in ${std}`);
    }
    for (const ch of LESSON_15_CHARS) {
      assert.equal(uniChars.has(ch), true, `Missing Lesson 15 char ${ch} in ${std} UNI`);
      assert.equal(catalog.strokes.has(ch), true, `Missing SVG stroke data for ${ch}`);
    }

    const uniWords = new Set(catalog[std].words.filter((w) => w.level === 5).map((w) => w.hanzi));
    const hskWords = new Set(catalog[std].words.filter((w) => w.level !== 5).map((w) => w.hanzi));
    for (const w of uniWords) {
      assert.equal(hskWords.has(w), false, `Duplicate word ${w} in ${std}`);
    }
  }
});

test('Pinyin search and level filtering work across characters and words', () => {
  const catalog = getCatalog();
  assert.equal(pinyinMatches('shuìjiào', 'shuijiao'), true);
  assert.equal(pinyinMatches('xǐ huan', 'xihuan'), true);

  const uniBing = filterCharacters(catalog.HSK30.chars, { level: 5, query: 'bing' });
  assert.ok(uniBing.some((c) => c.character === '冰'));

  const uniWords30 = filterWords(catalog.HSK30.words, { level: 5, query: 'xiaojie' });
  assert.ok(uniWords30.some((w) => w.hanzi === '小姐'));

  const uniWords20 = filterWords(catalog.HSK20.words, { level: 5, query: 'zhexie' });
  assert.ok(uniWords20.some((w) => w.hanzi === '这些'));
});
