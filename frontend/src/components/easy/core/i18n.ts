type TranslationHandle = (word: string, ...args: any[]) => string;

let languageTranslation: TranslationHandle | null = null;

function setTranslationHandle(translationHandle: TranslationHandle) {
  languageTranslation = translationHandle;
}

// 缓存一部分正则, 减少对象构建
const regs = [
  new RegExp('(?<!\\\\)\\{0(?<!\\\\)\\}', 'g'),
  new RegExp('(?<!\\\\)\\{1(?<!\\\\)\\}', 'g'),
  new RegExp('(?<!\\\\)\\{2(?<!\\\\)\\}', 'g'),
  new RegExp('(?<!\\\\)\\{3(?<!\\\\)\\}', 'g'),
  new RegExp('(?<!\\\\)\\{4(?<!\\\\)\\}', 'g')
];

function translationWords<T extends any[] = any[]>(
  words: undefined,
  ...args: T
): undefined;
function translationWords<T extends any[] = any[]>(
  words: string,
  ...args: T
): string;
function translationWords<T extends any[] = any[]>(
  words: string | undefined,
  ...args: T
) {
  if (words === undefined) {
    return undefined;
  }
  if (languageTranslation) {
    words = languageTranslation(words, ...args);
  }
  if (args.length) {
    for (let i = 0; i < args.length; i++) {
      const reg =
        i < regs.length
          ? regs[i]
          : new RegExp(`(?<!\\\\)\\{${i}(?<!\\\\)\\}`, 'g');

      words = words.replace(reg, args[i]);
    }
  }
  return words;
}

export { setTranslationHandle, translationWords as $t };

export type { TranslationHandle };
