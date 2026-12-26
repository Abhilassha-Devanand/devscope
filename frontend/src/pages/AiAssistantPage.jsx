import { useCallback, useEffect, useRef, useState } from 'react';
import { Bot, Loader2, MessageSquarePlus, Send, Trash2, User } from 'lucide-react';
import StatusBadge from '../components/common/StatusBadge';
import { aiService } from '../services/aiService';
import { useToast } from '../context/ToastContext';
import { extractApiError, formatRelativeTime } from '../utils/constants';

const STARTERS = [
  'Skills needed for Data Analyst',
  'Review my GitHub profile',
  'What are my weakest technical skills?',
  'Which projects should I build next?',
  'Explain Spring Boot',
  'What should I learn this week?',
  'How can I prepare for a backend interview?',
];

function renderInline(text) {
  const parts = [];
  const regex = /(\*\*[^*]+\*\*|`[^`]+`|\*[^*]+\*)/g;
  let lastIndex = 0;
  let match;
  let idx = 0;
  while ((match = regex.exec(text)) !== null) {
    if (match.index > lastIndex) {
      parts.push(<span key={`t-${idx++}`}>{text.slice(lastIndex, match.index)}</span>);
    }
    const token = match[0];
    if (token.startsWith('**')) {
      parts.push(<strong key={`b-${idx++}`} className="font-semibold text-ink">{token.slice(2, -2)}</strong>);
    } else if (token.startsWith('`')) {
      parts.push(
        <code key={`c-${idx++}`} className="rounded bg-elevated px-1.5 py-0.5 font-mono text-[12px] text-accent">
          {token.slice(1, -1)}
        </code>
      );
    } else if (token.startsWith('*')) {
      parts.push(<em key={`i-${idx++}`} className="italic text-ink-secondary">{token.slice(1, -1)}</em>);
    }
    lastIndex = match.index + token.length;
  }
  if (lastIndex < text.length) {
    parts.push(<span key={`e-${idx++}`}>{text.slice(lastIndex)}</span>);
  }
  return parts;
}

function FormattedMessage({ content }) {
  const lines = String(content || '').split('\n');
  const blocks = [];
  let listItems = [];
  let listType = null;

  const flushList = (key) => {
    if (listItems.length === 0) return;
    if (listType === 'ol') {
      blocks.push(
        <ol key={key} className="my-2 ml-5 list-decimal space-y-1 text-sm text-ink-secondary">
          {listItems.map((it, i) => <li key={i}>{renderInline(it)}</li>)}
        </ol>
      );
    } else {
      blocks.push(
        <ul key={key} className="my-2 ml-5 list-disc space-y-1 text-sm text-ink-secondary">
          {listItems.map((it, i) => <li key={i}>{renderInline(it)}</li>)}
        </ul>
      );
    }
    listItems = [];
    listType = null;
  };

  lines.forEach((rawLine, i) => {
    const line = rawLine.trim();
    if (!line) {
      flushList(`fl-${i}`);
      return;
    }
    if (line.startsWith('### ')) {
      flushList(`fl-${i}`);
      blocks.push(
        <h3 key={`h-${i}`} className="mt-2 mb-1.5 text-sm font-semibold text-ink">
          {renderInline(line.slice(4))}
        </h3>
      );
      return;
    }
    if (line.startsWith('- ') || line.startsWith('* ')) {
      if (listType !== 'ul') {
        flushList(`fl-${i}`);
        listType = 'ul';
      }
      listItems.push(line.slice(2));
      return;
    }
    const olMatch = line.match(/^\d+\.\s+(.*)$/);
    if (olMatch) {
      if (listType !== 'ol') {
        flushList(`fl-${i}`);
        listType = 'ol';
      }
      listItems.push(olMatch[1]);
      return;
    }
    flushList(`fl-${i}`);
    blocks.push(
      <p key={`p-${i}`} className="my-1.5 text-sm leading-relaxed text-ink">
        {renderInline(line)}
      </p>
    );
  });
  flushList('fl-end');
  return <div className="space-y-0.5">{blocks}</div>;
}

export default function AiAssistantPage() {
  const [sessions, setSessions] = useState([]);
  const [activeSession, setActiveSession] = useState(null);
  const [messages, setMessages] = useState([]);
  const [followups, setFollowups] = useState([]);
  const [providerLabel, setProviderLabel] = useState('');
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const bottomRef = useRef(null);
  const toast = useToast();

  const loadSessions = useCallback(async () => {
    try {
      const s = await aiService.getSessions();
      setSessions(s || []);
    } catch {
      // Non-blocking
    }
  }, []);

  useEffect(() => {
    loadSessions();
  }, [loadSessions]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, sending]);

  const openSession = async (sessionId) => {
    setActiveSession(sessionId);
    setFollowups([]);
    try {
      const msgs = await aiService.getMessages(sessionId);
      setMessages(msgs || []);
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const startNewChat = () => {
    setActiveSession(null);
    setMessages([]);
    setFollowups([]);
  };

  const handleSend = async (textToSend) => {
    const msg = (textToSend ?? input).trim();
    if (!msg || sending) return;
    setInput('');
    setFollowups([]);
    setSending(true);
    setMessages((prev) => [...prev, { id: `tmp-${Date.now()}`, role: 'user', content: msg }]);
    try {
      const resp = await aiService.sendMessage(msg, activeSession);
      setActiveSession(resp.sessionId);
      setProviderLabel(resp.providerUsed || '');
      setFollowups(resp.suggestedFollowups || []);
      setMessages((prev) => [
        ...prev,
        { id: `ai-${Date.now()}`, role: 'assistant', content: resp.reply, createdAt: resp.createdAt },
      ]);
      await loadSessions();
    } catch (err) {
      toast.error(extractApiError(err, 'AI assistant could not respond.'));
    } finally {
      setSending(false);
    }
  };

  const handleDeleteSession = async (sessionId, e) => {
    e.stopPropagation();
    try {
      await aiService.deleteSession(sessionId);
      setSessions((prev) => prev.filter((s) => s.sessionId !== sessionId));
      if (activeSession === sessionId) startNewChat();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  return (
    <div className="grid h-[calc(100vh-8rem)] grid-cols-1 gap-5 lg:grid-cols-4">
      {/* Sessions sidebar */}
      <div className="ds-card flex flex-col overflow-hidden">
        <div className="flex items-center justify-between border-b border-line p-4">
          <h2 className="text-sm font-semibold text-ink">Conversations</h2>
          <button
            onClick={startNewChat}
            className="inline-flex items-center gap-1 rounded-md bg-accent-soft px-2.5 py-1 text-[11px] font-medium text-accent hover:bg-accent/20"
          >
            <MessageSquarePlus className="h-3.5 w-3.5" /> New
          </button>
        </div>
        <div className="flex-1 space-y-1 overflow-y-auto p-2">
          {sessions.length === 0 ? (
            <p className="p-4 text-center text-xs text-ink-muted">No saved chats yet.</p>
          ) : (
            sessions.map((s) => (
              <div
                key={s.sessionId}
                onClick={() => openSession(s.sessionId)}
                className={`group flex cursor-pointer items-center justify-between gap-2 rounded-lg px-3 py-2 text-xs transition ${
                  activeSession === s.sessionId ? 'bg-accent-soft text-accent' : 'text-ink-secondary hover:bg-elevated'
                }`}
              >
                <div className="min-w-0">
                  <div className="truncate font-medium">{s.preview}</div>
                  <div className="font-mono text-[10px] text-ink-muted">{formatRelativeTime(s.lastMessageAt)}</div>
                </div>
                <button
                  onClick={(e) => handleDeleteSession(s.sessionId, e)}
                  className="shrink-0 rounded p-1 text-ink-muted opacity-0 transition hover:text-rose-500 group-hover:opacity-100"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            ))
          )}
        </div>
      </div>

      {/* Chat panel */}
      <div className="ds-card flex flex-col overflow-hidden lg:col-span-3">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-line px-5 py-3.5">
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-accent-soft text-accent">
              <Bot className="h-4 w-4" />
            </div>
            <div>
              <h1 className="text-sm font-semibold text-ink">DevScope AI Career Assistant</h1>
              <p className="text-[11px] text-ink-muted">
                Context-aware chat grounded in your GitHub, coding stats, skills & saved jobs.
              </p>
            </div>
          </div>
          {providerLabel && (
            <StatusBadge variant={providerLabel.includes('local') ? 'neutral' : 'success'}>
              {providerLabel.includes('local') ? 'Local Career Engine' : `Live LLM · ${providerLabel}`}
            </StatusBadge>
          )}
        </div>

        <div className="flex-1 space-y-4 overflow-y-auto p-5">
          {messages.length === 0 ? (
            <div className="flex h-full flex-col items-center justify-center text-center">
              <Bot className="h-9 w-9 text-accent" />
              <h2 className="mt-3 text-base font-semibold text-ink">Ask anything about your developer career</h2>
              <p className="mt-1 max-w-md text-xs text-ink-secondary">
                Ask about any role, technology, project idea, DSA strategy, or your own synced DevScope profile.
              </p>
              <div className="mt-5 flex max-w-xl flex-wrap justify-center gap-2">
                {STARTERS.map((st) => (
                  <button
                    key={st}
                    onClick={() => handleSend(st)}
                    className="rounded-full border border-line bg-canvas px-3 py-1.5 text-xs text-ink-secondary transition hover:border-accent hover:text-accent"
                  >
                    {st}
                  </button>
                ))}
              </div>
            </div>
          ) : (
            <>
              {messages.map((m) => (
                <div key={m.id} className={`flex items-start gap-3 ${m.role === 'user' ? 'justify-end' : ''}`}>
                  {m.role !== 'user' && (
                    <div className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-accent-soft text-accent">
                      <Bot className="h-3.5 w-3.5" />
                    </div>
                  )}
                  <div
                    className={`max-w-[82%] rounded-xl px-4 py-3 ${
                      m.role === 'user'
                        ? 'bg-accent text-sm text-white'
                        : 'border border-line bg-canvas text-ink'
                    }`}
                  >
                    {m.role === 'user' ? m.content : <FormattedMessage content={m.content} />}
                  </div>
                  {m.role === 'user' && (
                    <div className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-elevated text-ink-secondary">
                      <User className="h-3.5 w-3.5" />
                    </div>
                  )}
                </div>
              ))}

              {!sending && followups.length > 0 && (
                <div className="flex flex-wrap gap-2 pl-10">
                  {followups.map((f) => (
                    <button
                      key={f}
                      onClick={() => handleSend(f)}
                      className="rounded-full border border-line bg-surface px-3 py-1 text-[11px] text-ink-secondary transition hover:border-accent hover:text-accent"
                    >
                      {f}
                    </button>
                  ))}
                </div>
              )}
            </>
          )}
          {sending && (
            <div className="flex items-center gap-2 pl-10 text-xs text-ink-muted">
              <Loader2 className="h-3.5 w-3.5 animate-spin text-accent" /> Thinking…
            </div>
          )}
          <div ref={bottomRef} />
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            handleSend();
          }}
          className="flex gap-2.5 border-t border-line p-4"
        >
          <input
            className="ds-input"
            placeholder="Ask about any role, skill, tech stack, GitHub repo, or interview prep…"
            value={input}
            onChange={(e) => setInput(e.target.value)}
          />
          <button type="submit" disabled={sending || !input.trim()} className="ds-btn-primary shrink-0">
            <Send className="h-4 w-4" /> Send
          </button>
        </form>
      </div>
    </div>
  );
}
