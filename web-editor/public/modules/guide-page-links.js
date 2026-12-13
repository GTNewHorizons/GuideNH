const LANGUAGE_FOLDER = /^(?:_[a-z]{2,3}|_?[a-z]{2,3}(?:[_-][a-z0-9]{2,8}){1,2})$/i;
const PAGE_EXTENSION = /\.(?:mdx?|html?)$/i;

function sourceLayout(sourcePath) {
  const parts = sourcePath.split("/");
  const directories = parts.slice(0, -1);
  // Folder and ZIP imports can retain a wrapper or start directly at the namespace.
  let namespaceIndex = 0;
  for (let i = 2; i < directories.length; i++) {
    if (LANGUAGE_FOLDER.test(parts[i])) namespaceIndex = i - 2;
    else if (/^(?:assets|guides|DefaultGuide)$/i.test(parts[i - 2]) && !LANGUAGE_FOLDER.test(parts[namespaceIndex + 2])) {
      namespaceIndex = i - 1;
    }
  }
  const guide = parts[namespaceIndex + 1];
  const languageIndex = namespaceIndex + 2;
  const hasGuide = directories.length >= languageIndex && (namespaceIndex > 0
    || guide === "guidenh" || LANGUAGE_FOLDER.test(parts[languageIndex]));
  const root = hasGuide ? languageIndex : 0;
  const language = LANGUAGE_FOLDER.test(parts[root]) ? parts[root] : "";
  return {
    prefix: hasGuide ? parts.slice(0, namespaceIndex) : [],
    namespace: hasGuide ? parts[namespaceIndex] : "",
    guide: hasGuide ? guide : "",
    language,
    directory: directories.slice(root + (language ? 1 : 0)),
  };
}

function pageCandidates(root, page, source, language) {
  const prefix = source.language && !source.language.startsWith("_") ? "" : "_";
  const locales = new Set();
  if (source.language || source.namespace) {
    if (source.language && source.language.replace(/^_/, "").replaceAll("-", "_").toLowerCase() === language) locales.add(source.language);
    locales.add(prefix + language);
    locales.add(prefix + "en_us");
  }
  locales.add("");
  return Array.from(locales, locale => [...root, locale, ...page].filter(Boolean).join("/"));
}

export function localizedPagePath(project, path, language) {
  const source = sourceLayout(path);
  const root = [...source.prefix, source.namespace, source.guide];
  const page = [...source.directory, path.split("/").at(-1)];
  const paths = new Set(project.pages.map(entry => entry.path));
  return pageCandidates(root, page, source, language).find(candidate => paths.has(candidate)) || path;
}

export function projectPageHref(path, fragment = "", language = "") {
  const query = new URLSearchParams({ page: path });
  if (language) query.set("lang", language);
  return "?" + query.toString() + (fragment ? "#" + fragment : "");
}

export function createGuidePageResolver(pages, sourcePath, siteLanguage) {
  const paths = new Set(pages.map(page => page.path));
  const source = sourceLayout(sourcePath);
  return href => {
    const match = /^([^?#]+)(?:\?[^#]*)?(?:#([\s\S]*))?$/.exec(href);
    if (!match || /^(?:https?:|mailto:|tel:|data:|blob:|file:|javascript:|vbscript:|\/\/)/i.test(href)) return undefined;
    const qualified = /^([a-z0-9_.-]+):\/?(?!\/)([^:]+)$/i.exec(match[1]);
    const rawPath = qualified ? qualified[2] : match[1];
    if (!PAGE_EXTENSION.test(rawPath) || /[:\\\u0000-\u001f]/.test(rawPath)) return undefined;

    let path;
    try { path = decodeURIComponent(rawPath); } catch { return null; }
    if (/[\\\u0000-\u001f]/.test(path)) return null;
    if (qualified && !source.namespace) return null;
    const segments = qualified || path.startsWith("/") ? [] : [...source.directory];
    for (const segment of path.split("/")) {
      if (!segment || segment === ".") continue;
      if (segment === "..") {
        if (!segments.length) return null;
        segments.pop();
      } else segments.push(segment);
    }
    const namespace = qualified ? qualified[1].toLowerCase() : source.namespace;
    const root = source.namespace ? [...source.prefix, namespace, source.guide] : [];
    for (const candidate of pageCandidates(root, segments, source, siteLanguage)) {
      if (paths.has(candidate)) return projectPageHref(candidate, match[2], siteLanguage);
    }
    return null;
  };
}
