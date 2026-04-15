/**
 * 轻量 Markdown → 结构化块，用于助手气泡富文本（图片、标题、加粗、链接、列表、分隔线）。
 * 不引入第三方库，便于各端 uni-app 一致渲染。
 */

export type InlineSeg =
  | { kind: 'text'; text: string }
  | { kind: 'bold'; text: string }
  | { kind: 'code'; text: string }
  | { kind: 'link'; text: string; href: string };

export type MdBlock =
  | { type: 'h2'; text: string }
  | { type: 'h3'; text: string }
  | { type: 'hr' }
  | { type: 'img'; alt: string; src: string }
  | { type: 'p'; segs: InlineSeg[] }
  | { type: 'ul'; items: InlineSeg[][] }
  | { type: 'ol'; items: InlineSeg[][] }
  /** 围栏代码 ```lang，与文档站 / 小龙虾 展示一致 */
  | { type: 'code'; lang: string; body: string }
  | { type: 'table'; headers: string[]; rows: string[][] };

function mergeTextSegs(segs: InlineSeg[]): InlineSeg[] {
  const out: InlineSeg[] = [];
  for (const s of segs) {
    if (s.kind === 'text' && out.length && out[out.length - 1].kind === 'text') {
      (out[out.length - 1] as { kind: 'text'; text: string }).text += s.text;
    } else if (s.kind === 'text' && s.text === '') {
      /* skip */
    } else {
      out.push(s);
    }
  }
  return out;
}

/** 将正文里裸露的 http(s) 转为可点击链接（与「链接：URL」类展示一致） */
function splitBareUrls(text: string): InlineSeg[] {
  const re = /https?:\/\/[^\s<>"'()[\]]+/gi;
  const out: InlineSeg[] = [];
  let last = 0;
  let m: RegExpExecArray | null;
  while ((m = re.exec(text)) !== null) {
    if (m.index > last) out.push({ kind: 'text', text: text.slice(last, m.index) });
    let url = m[0].replace(/[),.;:!?、，。）]+$/, '');
    out.push({ kind: 'link', text: url, href: url });
    last = m.index + m[0].length;
  }
  if (last < text.length) out.push({ kind: 'text', text: text.slice(last) });
  return mergeTextSegs(out);
}

export function parseInline(input: string): InlineSeg[] {
  const out: InlineSeg[] = [];
  let i = 0;
  const n = input.length;
  while (i < n) {
    const ch = input[i];
    if (ch === '`') {
      const end = input.indexOf('`', i + 1);
      if (end === -1) {
        out.push({ kind: 'text', text: input.slice(i) });
        break;
      }
      const inner = input.slice(i + 1, end);
      if (inner) out.push({ kind: 'code', text: inner });
      i = end + 1;
      continue;
    }
    if (input.slice(i, i + 2) === '**') {
      const end = input.indexOf('**', i + 2);
      if (end === -1) {
        out.push({ kind: 'text', text: input.slice(i) });
        break;
      }
      const inner = input.slice(i + 2, end);
      if (inner) out.push({ kind: 'bold', text: inner });
      i = end + 2;
      continue;
    }
    const lb = input.indexOf('[', i);
    if (lb === -1) {
      out.push({ kind: 'text', text: input.slice(i) });
      break;
    }
    if (lb > i) {
      out.push({ kind: 'text', text: input.slice(i, lb) });
      i = lb;
      continue;
    }
    const rest = input.slice(i);
    const m = rest.match(/^\[([^\]]*)\]\(([^)]*)\)/);
    if (m) {
      const href = m[2];
      const label = m[1] || href;
      out.push({ kind: 'link', text: label, href });
      i += m[0].length;
      continue;
    }
    out.push({ kind: 'text', text: ch });
    i += 1;
  }
  const merged = mergeTextSegs(out);
  const expanded: InlineSeg[] = [];
  for (const s of merged) {
    if (s.kind === 'text') expanded.push(...splitBareUrls(s.text));
    else expanded.push(s);
  }
  return mergeTextSegs(expanded);
}

/** 未写 ``` 围栏时，将明显为命令/脚本的段落收成代码块（贴近小龙虾 / 文档站） */
function shouldTreatPlainBlockAsCode(body: string): boolean {
  const tAll = body.trim();
  if (!tAll) return false;
  if (/```/.test(body)) return false;
  if (/\]\([^)]+\)/.test(body)) return false;
  if (/^\s*[-*]\s/m.test(body)) return false;
  if (/^\s*\d+\.\s/m.test(body)) return false;
  if (/^#{1,6}\s/m.test(body)) return false;

  const lines = body.split('\n');
  const nonEmpty = lines.map((l) => l.trimEnd()).filter((l) => l.trim().length > 0);
  if (nonEmpty.length === 0) return false;

  const hasBoldLabel = /\*\*[^*\n]+?\*\*/.test(body);
  const scoreLine = (line: string): number => {
    const t = line.trim();
    if (!t) return 0;
    if (/^https?:\/\/\S+$/i.test(t) || /^mailto:\S+$/i.test(t)) return 0;
    if (
      /^(export|source |\.\/|echo |#!\/|#\s*!|curl |wget |git |npm |pnpm|yarn |pip3? |python3? |docker |kubectl |chmod |chown |mkdir |cd |rsync |scp |ssh |apt |yum |brew |make |cmake |gcc |g\+\+ |javac |java |go run|rustc |cargo )/i.test(
        t
      )
    ) {
      return 3;
    }
    if (/^(import |from |def |class |async |await |return |const |let |var |function |fn |public |private |SELECT |INSERT |UPDATE |DELETE |CREATE )/i.test(t)) {
      return 2;
    }
    if (/^[a-zA-Z_][\w]*=/.test(t) && !/\s{3,}/.test(t)) return 2;
    if (/^#(?!!)/.test(t)) return 1;
    if (/^[{}]\s*$/.test(t)) return 1;
    if (/;\s*$/.test(t) && /[=();<>]/.test(t)) return 1;
    if (/^(\$\s|&&|\|\|)/.test(t)) return 2;
    return 0;
  };

  let score = 0;
  for (const line of nonEmpty) {
    score += scoreLine(line);
  }

  if (nonEmpty.length === 1) {
    const t = nonEmpty[0].trim();
    if (hasBoldLabel && !/^[`$/>]/.test(t)) return false;
    if (t.length < 10) return false;
    if (score >= 2) return true;
    if (/^[a-zA-Z_][\w]*=/.test(t) && t.includes('=') && t.length < 200) return true;
    if (/^https?:\/\//i.test(t)) return false;
    if ((/^[{\[]/.test(t) && /[}\]]$/.test(t) && t.length > 24) || t.length > 400) {
      const letters = (t.match(/[a-zA-Z\u4e00-\u9fff]/g) || []).length;
      const symbols = t.length - letters;
      return symbols / t.length > 0.22;
    }
    return false;
  }

  let threshold = Math.max(2, Math.ceil(nonEmpty.length * 0.42));
  if (hasBoldLabel) {
    threshold = Math.max(4, Math.ceil(nonEmpty.length * 0.55));
  }
  return score >= threshold;
}

function inferLangFromPlainCode(body: string): string {
  const head = body.slice(0, 800);
  if (/^#!.*python|^\s*def \w+\(|^\s*import \w+|^\s*from \w+ import/m.test(head)) return 'python';
  if (/^#!.*node|^\s*(const|let|var|function|interface|type)\s/m.test(head)) return 'javascript';
  if (
    /^#!.*sh|^export [\w_]+=|^echo |\$\s|&&\s*$|\|\|\s*$/m.test(head) ||
    (/^[\w_]+=/.test(head.trim()) && /export |PATH=/.test(head))
  ) {
    return 'bash';
  }
  if (/^\s*(SELECT|INSERT|UPDATE|CREATE TABLE)\s/i.test(head)) return 'sql';
  if (/^\s*<\?php|^\s*namespace\s+/m.test(head)) return 'php';
  return 'text';
}

function dedentIndentedCodeLines(lines: string[]): string {
  if (!lines.length) return '';
  let min = Infinity;
  for (const l of lines) {
    if (!l.trim()) continue;
    const m = l.match(/^[\t ]+/);
    const n = m ? m[0].replace(/\t/g, '    ').length : 0;
    min = Math.min(min, n);
  }
  if (!Number.isFinite(min) || min === 0) {
    return lines.map((l) => l.replace(/^(?: {4}|\t)/, '')).join('\n').trimEnd();
  }
  return lines
    .map((l) => {
      if (!l.trim()) return '';
      let rest = l;
      let left = min;
      while (left > 0 && rest.length > 0) {
        if (rest[0] === '\t') {
          rest = rest.slice(1);
          left -= 4;
        } else if (rest[0] === ' ') {
          rest = rest.slice(1);
          left -= 1;
        } else {
          break;
        }
      }
      return rest;
    })
    .join('\n')
    .replace(/\n+$/, '');
}

function flushParagraph(buf: string[]): MdBlock | null {
  if (!buf.length) return null;
  const body = buf.join('\n').trimEnd();
  if (!body) return null;
  if (shouldTreatPlainBlockAsCode(body)) {
    return { type: 'code', lang: inferLangFromPlainCode(body), body: body.trim() };
  }
  return { type: 'p', segs: parseInline(body) };
}

/** 是否为 GFM 表格行（以 | 开头，至少两列） */
function isTableRowLine(line: string): boolean {
  const t = line.trim();
  if (!t.startsWith('|')) return false;
  return splitTableRow(t).length >= 2;
}

function splitTableRow(line: string): string[] {
  let s = line.trim();
  if (s.startsWith('|')) s = s.slice(1);
  if (s.endsWith('|')) s = s.slice(0, -1);
  return s.split('|').map((c) => c.trim());
}

/** `| --- | :---: |` 分隔行 */
function isTableSeparatorRow(line: string): boolean {
  const cells = splitTableRow(line.trim());
  if (cells.length < 2) return false;
  return cells.every((c) => /^:?-{2,}:?$/.test(c.replace(/\s/g, '')));
}

/**
 * 解析 GFM 表格块：表头 + 分隔行 + 数据行；若无分隔行且第二行与表头列数相同，则第二行起视为数据。
 */
export function parseTableBlock(lines: string[]): { type: 'table'; headers: string[]; rows: string[][] } | null {
  if (lines.length < 2) return null;
  const headCells = splitTableRow(lines[0]);
  if (headCells.length < 2) return null;

  let headers: string[];
  let bodyLines: string[];

  if (isTableSeparatorRow(lines[1])) {
    headers = headCells;
    bodyLines = lines.slice(2);
  } else {
    const row1 = splitTableRow(lines[1]);
    if (row1.length !== headCells.length) return null;
    headers = headCells;
    bodyLines = lines.slice(1);
  }

  const colCount = headers.length;
  const norm = (r: string[]) => {
    const x = [...r];
    while (x.length < colCount) x.push('');
    return x.length > colCount ? x.slice(0, colCount) : x;
  };

  const rows: string[][] = [];
  for (const bl of bodyLines) {
    if (!isTableRowLine(bl)) break;
    const cells = splitTableRow(bl);
    if (cells.length < 2) continue;
    rows.push(norm(cells));
  }

  return { type: 'table', headers, rows };
}

/** 仅允许 http(s)，避免 javascript: 等 */
export function isSafeMarkdownHref(href: string): boolean {
  const s = href.trim();
  return /^https?:\/\//i.test(s);
}

/**
 * 将助手回复解析为块列表；无结构时退化为单段正文。
 */
export function parseMarkdownBlocks(md: string): MdBlock[] {
  const raw = md.replace(/\r\n/g, '\n');
  if (!raw.trim()) return [];

  const lines = raw.split('\n');
  const blocks: MdBlock[] = [];
  let buf: string[] = [];
  let i = 0;

  const flush = () => {
    const p = flushParagraph(buf);
    if (p) blocks.push(p);
    buf = [];
  };

  while (i < lines.length) {
    const rawLine = lines[i];
    const trimmed = rawLine.trim();

    if (trimmed === '') {
      flush();
      i += 1;
      continue;
    }

    if (/^(-{3,}|\*{3,})$/.test(trimmed)) {
      flush();
      blocks.push({ type: 'hr' });
      i += 1;
      continue;
    }

    const h4 = trimmed.match(/^#{4}\s+(.+)$/);
    if (h4) {
      flush();
      blocks.push({ type: 'h3', text: h4[1].trim() });
      i += 1;
      continue;
    }

    const h2 = trimmed.match(/^#{2}\s+(.+)$/);
    if (h2) {
      flush();
      blocks.push({ type: 'h2', text: h2[1].trim() });
      i += 1;
      continue;
    }

    const h3 = trimmed.match(/^#{3}\s+(.+)$/);
    if (h3) {
      flush();
      blocks.push({ type: 'h3', text: h3[1].trim() });
      i += 1;
      continue;
    }

    const h1 = trimmed.match(/^#\s+(.+)$/);
    if (h1) {
      flush();
      blocks.push({ type: 'h2', text: h1[1].trim() });
      i += 1;
      continue;
    }

    const imgM = trimmed.match(/^!\[([^\]]*)\]\(([^)]+)\)(.*)$/);
    if (imgM) {
      flush();
      blocks.push({ type: 'img', alt: imgM[1].trim(), src: imgM[2].trim() });
      const tail = imgM[3].trim();
      if (tail) buf.push(tail);
      i += 1;
      continue;
    }

    const li = trimmed.match(/^[-*]\s+(.+)$/);
    if (li) {
      flush();
      const items: InlineSeg[][] = [parseInline(li[1])];
      i += 1;
      while (i < lines.length) {
        const t = lines[i].trim();
        if (t === '') break;
        const m2 = t.match(/^[-*]\s+(.+)$/);
        if (!m2) break;
        items.push(parseInline(m2[1]));
        i += 1;
      }
      blocks.push({ type: 'ul', items });
      continue;
    }

    const oli = trimmed.match(/^\d+\.\s+(.+)$/);
    if (oli) {
      flush();
      const items: InlineSeg[][] = [parseInline(oli[1])];
      i += 1;
      while (i < lines.length) {
        const t = lines[i].trim();
        if (t === '') break;
        const m2 = t.match(/^\d+\.\s+(.+)$/);
        if (!m2) break;
        items.push(parseInline(m2[1]));
        i += 1;
      }
      blocks.push({ type: 'ol', items });
      continue;
    }

    const fenceOpen = trimmed.match(/^```([\w.#+-]*)\s*$/);
    if (fenceOpen) {
      flush();
      const lang = (fenceOpen[1] || '').trim() || 'text';
      const codeLines: string[] = [];
      i += 1;
      while (i < lines.length) {
        const line = lines[i];
        if (/^```\s*$/.test(line.trim())) {
          i += 1;
          break;
        }
        codeLines.push(line);
        i += 1;
      }
      blocks.push({ type: 'code', lang, body: codeLines.join('\n') });
      continue;
    }

    /** GFM 缩进代码块：行首 4 空格或 Tab */
    if (/^(?: {4}|\t)\S/.test(rawLine)) {
      flush();
      const indentLines: string[] = [];
      while (i < lines.length) {
        const ln = lines[i];
        if (ln.trim() === '') {
          i += 1;
          break;
        }
        if (/^(?: {4}|\t)/.test(ln)) {
          indentLines.push(ln);
          i += 1;
        } else {
          break;
        }
      }
      const body = dedentIndentedCodeLines(indentLines);
      if (body.trim()) {
        blocks.push({
          type: 'code',
          lang: inferLangFromPlainCode(body),
          body: body.trim(),
        });
      }
      continue;
    }

    if (isTableRowLine(rawLine)) {
      flush();
      let j = i;
      const tableLines: string[] = [];
      while (j < lines.length) {
        const t = lines[j].trim();
        if (t === '') break;
        if (!isTableRowLine(lines[j])) break;
        tableLines.push(lines[j]);
        j += 1;
      }
      const parsed = parseTableBlock(tableLines);
      if (parsed) {
        blocks.push(parsed);
        i = j;
        continue;
      }
      for (const tl of tableLines) buf.push(tl);
      i = j;
      continue;
    }

    buf.push(rawLine);
    i += 1;
  }
  flush();

  if (!blocks.length && raw.trim()) {
    const single = raw.trim();
    if (shouldTreatPlainBlockAsCode(single)) {
      return [{ type: 'code', lang: inferLangFromPlainCode(single), body: single }];
    }
    return [{ type: 'p', segs: parseInline(single) }];
  }
  return blocks;
}
