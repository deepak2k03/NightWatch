import { Fragment } from 'react';

/**
 * Lightweight, safe Markdown renderer for approved remediation playbooks.
 * Never injects raw HTML (`dangerouslySetInnerHTML`), preventing XSS from playbook text.
 */
export function MarkdownBlock({ content }: { content: string }) {
  const lines = content.split(/\r?\n/);

  return (
    <div className="space-y-2 text-[13px] leading-relaxed text-slate-700">
      {lines.map((line, index) => {
        const trimmed = line.trim();
        if (!trimmed) {
          return <div key={index} className="h-1" />;
        }
        if (trimmed.startsWith('### ')) {
          return (
            <h4 key={index} className="pt-2 text-xs font-semibold uppercase tracking-wide text-slate-900">
              {trimmed.slice(4)}
            </h4>
          );
        }
        if (trimmed.startsWith('## ')) {
          return (
            <h3 key={index} className="border-b border-slate-200 pt-3 pb-1 text-sm font-semibold text-slate-900">
              {trimmed.slice(3)}
            </h3>
          );
        }
        if (trimmed.startsWith('# ')) {
          return (
            <h2 key={index} className="text-base font-semibold text-slate-950">
              {trimmed.slice(2)}
            </h2>
          );
        }
        if (trimmed.startsWith('- ') || trimmed.startsWith('* ')) {
          return (
            <div key={index} className="flex gap-2 pl-2">
              <span className="text-slate-400">•</span>
              <span>{renderInlineCode(trimmed.slice(2))}</span>
            </div>
          );
        }
        if (/^\d+\.\s/.test(trimmed)) {
          return (
            <div key={index} className="pl-2 font-medium text-slate-800">
              {renderInlineCode(trimmed)}
            </div>
          );
        }
        if (trimmed.startsWith('```')) {
          return null;
        }
        return <p key={index}>{renderInlineCode(line)}</p>;
      })}
    </div>
  );
}

function renderInlineCode(text: string) {
  const parts = text.split(/(`[^`]+`)/g);
  return parts.map((part, idx) =>
    part.startsWith('`') && part.endsWith('`') ? (
      <code
        key={idx}
        className="rounded border border-slate-200 bg-slate-100 px-1 py-0.5 font-mono text-[12px] text-slate-900"
      >
        {part.slice(1, -1)}
      </code>
    ) : (
      <Fragment key={idx}>{part}</Fragment>
    ),
  );
}
