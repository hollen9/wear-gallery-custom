const names = {
  en: 'English', 'zh-TW': '繁體中文', 'zh-CN': '简体中文', ja: '日本語',
  ko: '한국어', th: 'ไทย', vi: 'Tiếng Việt', id: 'Bahasa Indonesia',
  uk: 'Українська', de: 'Deutsch', fr: 'Français', es: 'Español',
  it: 'Italiano', pt: 'Português', nl: 'Nederlands', ru: 'Русский'
};
const read = key => { try { return localStorage.getItem(key); } catch { return null; } };
const save = (key, value) => { try { localStorage.setItem(key, value); } catch {} };
const language = document.getElementById('language');
const theme = document.getElementById('theme');
function matchLocale(tag) {
  const normalized = (tag || '').toLowerCase();
  if (normalized.startsWith('zh')) return /tw|hk|mo|hant/.test(normalized) ? 'zh-TW' : 'zh-CN';
  const base = normalized.split('-')[0];
  return names[base] ? base : null;
}
function render(locale) {
  document.documentElement.lang = locale;
  language.value = locale;
  for (const key of keys) document.getElementById(key).textContent = translations[locale][key];
  document.title = 'Wear Gallery Custom · ' + translations[locale].title;
  document.querySelectorAll('figure').forEach(figure => {
    figure.querySelector('img').alt = figure.querySelector('figcaption').textContent;
  });
}
for (const [value, label] of Object.entries(names)) language.add(new Option(label, value));
const storedLocale = read('locale');
render(names[storedLocale] ? storedLocale : (navigator.languages || [navigator.language]).map(matchLocale).find(Boolean) || 'en');
language.addEventListener('change', () => { render(language.value); save('locale', language.value); });
const media = matchMedia('(prefers-color-scheme: dark)');
function applyTheme() {
  document.documentElement.dataset.theme = theme.value === 'system' ? (media.matches ? 'dark' : 'light') : theme.value;
}
theme.value = ['system', 'light', 'dark'].includes(read('theme')) ? read('theme') : 'system';
applyTheme();
theme.addEventListener('change', () => { save('theme', theme.value); applyTheme(); });
media.addEventListener('change', applyTheme);
