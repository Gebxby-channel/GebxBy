import { decodeTrie, editDistance } from 'cspell-trie-lib';
import nspell from 'nspell';
import idTrieUrl from '../../node_modules/@cspell/dict-id-id/dict/id-id.trie?url';
import englishAffUrl from '../../node_modules/dictionary-en/index.aff?url';
import englishDicUrl from '../../node_modules/dictionary-en/index.dic?url';

type Dictionaries = {
    indonesianTrie: ReturnType<typeof decodeTrie>;
    englishSpell: ReturnType<typeof nspell>;
};

let dictionaries: Dictionaries | null = null;
let dictionariesPromise: Promise<Dictionaries> | null = null;
const WORD_PATTERN = /[\p{L}]+(?:['\u2018\u2019-][\p{L}]+)*/gu;
const SPELLING_CACHE_LIMIT = 6000;
const spellingCache = new Map<string, boolean>();

const DOMAIN_WORDS = new Set([
    'ashford',
    'biohazard',
    'capcom',
    'cloning',
    'cloningan',
    'codexavernico',
    'direktor',
    'direktornya',
    'dna',
    'edward',
    'evil',
    'game',
    'gamenya',
    'lore',
    'originalnya',
    'project',
    'remake',
    'remakenya',
    'requiem',
    'resident',
    'umbrella',
    'veronica',
    'village',
]);

const AUTOCORRECT_OVERRIDES = new Map<string, string>([
    ['autocorerect', 'autocorrect'],
    ['clonning', 'cloning'],
    ['clonningan', 'cloningan'],
    ['emngarah', 'mengarah'],
    ['indoensia', 'indonesia'],
    ['kecualki', 'kecuali'],
]);

const PARTICLE_SUFFIXES = ['nyalah', 'nyakah', 'nyapun', 'nya', 'lah', 'kah', 'pun', 'ku', 'mu'];
const DERIVATIONAL_SUFFIXES = ['kan', 'an', 'i'];

async function loadDictionary(url: string) {
    const response = await fetch(url);
    if (!response.ok) {
        throw new Error(`Gagal memuat kamus pemeriksa ejaan (${response.status}).`);
    }
    return response.text();
}

export function loadSpellcheckDictionaries() {
    if (!dictionariesPromise) {
        dictionariesPromise = Promise.all([
            loadDictionary(idTrieUrl),
            loadDictionary(englishAffUrl),
            loadDictionary(englishDicUrl),
        ]).then(([idTrieRaw, englishAff, englishDic]) => {
            dictionaries = {
                indonesianTrie: decodeTrie(idTrieRaw),
                englishSpell: nspell(englishAff, englishDic),
            };
            return dictionaries;
        }).catch((error: unknown) => {
            dictionariesPromise = null;
            throw error;
        });
    }
    return dictionariesPromise;
}

export type SpellToken = {
    word: string;
    index: number;
};

export function getSpellTokens(text: string): SpellToken[] {
    const tokens: SpellToken[] = [];
    const wordPattern = new RegExp(WORD_PATTERN.source, WORD_PATTERN.flags);

    for (const match of text.matchAll(wordPattern)) {
        if (typeof match.index !== 'number') {
            continue;
        }
        tokens.push({ word: match[0], index: match.index });
    }

    return tokens;
}

export function isMisspelledWord(word: string) {
    return !isAcceptedWord(word);
}

export function getAutoCorrection(word: string) {
    const normalized = normalizeToken(word);
    if (!normalized || isAcceptedWord(normalized)) {
        return null;
    }

    const lower = normalized.toLowerCase();
    const override = AUTOCORRECT_OVERRIDES.get(lower);
    if (override) {
        return preserveCase(word, override);
    }

    const suggestion = chooseSuggestion(lower);
    return suggestion ? preserveCase(word, suggestion) : null;
}

function isAcceptedWord(word: string) {
    // Until the dictionaries arrive, avoid marking words as incorrect or
    // caching temporary results that would survive dictionary loading.
    if (!dictionaries) {
        return true;
    }
    const normalized = normalizeToken(word);
    if (!normalized || normalized.length <= 1) {
        return true;
    }

    if (/\d/.test(normalized) || /^[A-Z]{2,6}$/.test(normalized)) {
        return true;
    }

    const lower = normalized.toLowerCase();
    const cached = spellingCache.get(lower);
    if (cached !== undefined) {
        return cached;
    }

    const accepted = hasDictionaryWord(lower) || hasAcceptedDerivedForm(lower);
    rememberSpelling(lower, accepted);
    return accepted;
}

function hasDictionaryWord(word: string) {
    return DOMAIN_WORDS.has(word)
        || Boolean(dictionaries?.indonesianTrie.hasWord(word, false))
        || Boolean(dictionaries?.englishSpell.correct(word));
}

function hasAcceptedDerivedForm(word: string) {
    const suffixStripped = stripIndonesianSuffixes(word);
    if (suffixStripped !== word && hasDictionaryWord(suffixStripped)) {
        return true;
    }

    const baseWithoutDerivation = stripDerivationalSuffix(stripIndonesianSuffixes(word));
    if (baseWithoutDerivation !== word && hasDictionaryWord(baseWithoutDerivation)) {
        return true;
    }

    const particleFree = stripIndonesianSuffixes(word);
    if (particleFree.startsWith('ke') && particleFree.endsWith('an') && particleFree.length > 5) {
        const base = particleFree.slice(2, -2);
        if (hasDictionaryWord(base)) {
            return true;
        }
    }

    return false;
}

function stripIndonesianSuffixes(word: string) {
    let stripped = word;
    let changed = true;

    while (changed) {
        changed = false;
        for (const suffix of PARTICLE_SUFFIXES) {
            if (stripped.length > suffix.length + 2 && stripped.endsWith(suffix)) {
                stripped = stripped.slice(0, -suffix.length);
                changed = true;
                break;
            }
        }
    }

    return stripped;
}

function stripDerivationalSuffix(word: string) {
    for (const suffix of DERIVATIONAL_SUFFIXES) {
        if (word.length > suffix.length + 3 && word.endsWith(suffix)) {
            return word.slice(0, -suffix.length);
        }
    }

    return word;
}

function chooseSuggestion(word: string) {
    if (!dictionaries) {
        return null;
    }
    const suggestions = [
        ...dictionaries.indonesianTrie.suggest(word, {
            changeLimit: 4,
            ignoreCase: true,
            numSuggestions: 4,
        }),
        ...dictionaries.englishSpell.suggest(word).slice(0, 4),
    ];

    let best: { word: string; distance: number } | null = null;
    for (const suggestion of suggestions) {
        const normalizedSuggestion = normalizeToken(suggestion).toLowerCase();
        if (!normalizedSuggestion || !hasDictionaryWord(normalizedSuggestion)) {
            continue;
        }

        const distance = editDistance(word, normalizedSuggestion);
        if (!best || distance < best.distance) {
            best = { word: normalizedSuggestion, distance };
        }
    }

    if (!best) {
        return null;
    }

    const maxDistance = word.length >= 8 ? 2 : 1;
    if (best.distance <= maxDistance && word[0] === best.word[0]) {
        return best.word;
    }

    return null;
}

function normalizeToken(word: string) {
    return word
        .normalize('NFC')
        .replace(/[\u2018\u2019]/g, "'")
        .replace(/^-+|-+$/g, '')
        .trim();
}

function preserveCase(source: string, replacement: string) {
    if (source === source.toUpperCase()) {
        return replacement.toUpperCase();
    }

    if (/^[A-Z]/.test(source)) {
        return `${replacement.slice(0, 1).toUpperCase()}${replacement.slice(1)}`;
    }

    return replacement;
}

function rememberSpelling(word: string, accepted: boolean) {
    if (spellingCache.size >= SPELLING_CACHE_LIMIT) {
        const oldest = spellingCache.keys().next().value;
        if (oldest) {
            spellingCache.delete(oldest);
        }
    }
    spellingCache.set(word, accepted);
}
