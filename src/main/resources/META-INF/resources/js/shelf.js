const STORAGE_KEY = 'secure-brief/letters';
const REQUIRED = ['id', 'masterKey', 'manageToken', 'openAt', 'expiresAt'];

const isEntry = (value) => REQUIRED.every((field) => typeof value?.[field] === 'string');
const byOpening = (a, b) => Date.parse(a.openAt) - Date.parse(b.openAt);

export function createShelf(storage) {
  const all = () => {
    try {
      const stored = JSON.parse(storage.getItem(STORAGE_KEY));
      return Array.isArray(stored) ? stored.filter(isEntry) : [];
    } catch {
      return [];
    }
  };
  const save = (entries) => storage.setItem(STORAGE_KEY, JSON.stringify(entries));

  return {
    all,
    find: (id) => all().find((entry) => entry.id === id),
    remember: (entry) => save([...all().filter(({ id }) => id !== entry.id), entry]),
    update: (id, changes) => save(all().map((entry) => (entry.id === id ? { ...entry, ...changes } : entry))),
    forget: (id) => save(all().filter((entry) => entry.id !== id)),
    clear: () => storage.removeItem(STORAGE_KEY),
  };
}

export function browserShelf() {
  return createShelf({
    getItem: (key) => localStorage.getItem(key),
    setItem: (key, value) => localStorage.setItem(key, value),
    removeItem: (key) => localStorage.removeItem(key),
  });
}

export function groupByState(entries, now) {
  const groups = { sealed: [], open: [], gone: [] };
  for (const entry of [...entries].sort(byOpening)) {
    if (entry.gone || Date.parse(entry.expiresAt) <= now) {
      groups.gone.push({ ...entry, gone: entry.gone ?? 'expired' });
    } else {
      groups[Date.parse(entry.openAt) <= now ? 'open' : 'sealed'].push(entry);
    }
  }
  return groups;
}

export function goneReason({ openAt, expiresAt, burnAfterReading }, now) {
  if (Date.parse(expiresAt) <= now) {
    return 'expired';
  }
  return burnAfterReading && Date.parse(openAt) <= now ? 'read' : 'deleted';
}
