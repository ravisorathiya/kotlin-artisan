/* Prompts for an AI agent: which issues, their text, and the command that prints the same. No Vue here.
   Prompts.kt makes the pieces and joins them for artisan prompt; HealthFixTest runs this file and compares the two. */
(function (root) {
  /** "Good to know" stays out, unless it was asked for (noted) or nothing else is there. */
  const toFix = (issues, noted) => { const hard = issues.filter(i => i.level !== 'NOTE'); return hard.length && !noted ? hard : issues; };

  const text = (parts, issues, time) => {
    const body = issues.map((h, i) => '## ' + (i + 1) + '. ' + h.what + '\n' + h.prompt).join('\n\n');
    const head = parts.head.replace('{issues}', () => issues.length === 1 ? '1 issue' : issues.length + ' issues').replace('{time}', () => time);
    const rules = parts.rules.filter(r => body.includes(r.needs) && (!r.group || issues.length > 1));
    return head + '\n\n' + body + '\n\n## Rules\n' + rules.map(r => '- ' + r.text).join('\n');
  };

  const word = w => /^[\w:.\/-]+$/.test(w) ? w : '"' + w + '"';
  /** What prints exactly [issues] in a terminal. Null: no command does, a filter picked them. */
  const command = (all, issues) => {
    const same = list => list.length === issues.length && list.every((x, i) => x === issues[i]);
    const say = name => 'prompt ' + word(name || 'all');
    if (issues.length === 1) return say(issues[0].id);
    if (same(all.filter(i => i.level !== 'NOTE'))) return say('');
    const area = issues[0].area;
    return same(toFix(all.filter(i => i.area === area))) ? say(area.toLowerCase()) : null;
  };

  /** The text as lines with a look: head, out, in, gap, mark, fence. Values to fill in are split off. */
  const paint = text => {
    let fence = '', diff = false;
    return text.split('\n').map(l => {
      const f = /^(`{3,})(diff)?$/.exec(l);
      let look = '';
      if (f && (!fence || f[1] === fence)) { diff = !fence && !!f[2]; fence = fence ? '' : f[1]; look = 'fence'; }
      else if (fence) look = l === '@@' || l === ' ...' ? 'gap' : diff ? { '-': 'out', '+': 'in', '!': 'mark' }[l[0]] || '' : l[0] === '>' ? 'mark' : '';
      else look = l.startsWith('## ') || /^Option [A-Z]:$/.test(l) ? 'head' : /^(Note|Task):/.test(l) ? 'mark' : /^(Check|Run): /.test(l) ? 'in' : '';
      return { look, bits: l.split(/(<ASK>|<HIDDEN>)/).filter(Boolean).map(t => ({ t, ask: t === '<ASK>' || t === '<HIDDEN>' })) };
    });
  };

  root.PROMPT = { toFix, text, command, paint };
})(typeof window === 'undefined' ? globalThis : window);
