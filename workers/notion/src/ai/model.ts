import { AppError } from '../errors.js';

/** What the app tells the coach about the user. No name, email or account id is ever part of it. */
export interface CoachContext {
  /** The user's local date, weekday and time, so "next Monday" can be worked out. */
  today: string;
  weekday: string;
  time: string;
  quit: QuitItem[];
  build: { ref: string; name: string; today: number; target: number; streak: number; weekDone?: number; weekGoal?: number; best?: number; last7Percent?: number }[];
  events: { title: string; date: string; time?: string }[];
}

/** A habit being quit. The optional parts come from the app's own catalog and data (newer apps only). */
export interface QuitItem {
  ref: string;
  name: string;
  streakHours: number;
  bestHours: number;
  relapses: number;
  /** Last milestone of the habit's usual timeline reached, the next one and the hours until it. */
  stage?: string;
  next?: string;
  nextInHours?: number;
  slipTime?: 'morning' | 'afternoon' | 'evening' | 'night';
  /** Money not spent during this streak, already formatted by the app. */
  saved?: string;
  tips?: string[];
  safety?: string;
}

const SLIP_TIMES = ['morning', 'afternoon', 'evening', 'night'] as const;
const MAX_TIPS = 2;

/**
 * What the user asked about a good habit's reminders, as said. The app maps it to its own settings (an interval of
 * 1-12 h inside a time window); each part is left out when it was not said.
 */
export interface RemindRequest {
  everyHours?: number;
  from?: string;
  until?: string;
  /** Times of day, "HH:MM", sorted. */
  at?: string[];
  timesADay?: number;
}

export type CoachAction =
  | { type: 'quit'; name: string }
  | { type: 'build'; name: string; perDay: number; daysPerWeek: number | null; remind?: RemindRequest }
  /** remindBefore: minutes before the event, smallest first; left out when no reminder was asked for. */
  | { type: 'event'; title: string; date: string; time: string | null; remindBefore?: number[] };

export interface ChatBody {
  messages: { role: 'user' | 'assistant'; text: string }[];
  context: CoachContext;
  focus?: string;
}

export interface VoiceBody {
  audio: string;
  mime: string;
  context: CoachContext;
}

const MAX_MESSAGE = 500;
const MAX_TURNS = 12;
const MAX_ITEMS = 30;
const MAX_ACTIONS = 8;
const MAX_REMIND_TIMES = 12;
const MAX_EVENT_REMINDERS = 3;
/** A year, the longest an event reminder may come before it (the app's own limit). */
const MAX_LEAD_MINUTES = 365 * 24 * 60;
/** About 90 seconds of 32 kbit/s audio, base64 encoded. */
export const MAX_AUDIO_BASE64 = 600_000;
const AUDIO_MIMES = ['audio/mp4', 'audio/m4a', 'audio/aac', 'audio/mpeg', 'audio/wav', 'audio/webm', 'audio/ogg'];

const invalid = () => new AppError('invalid_request', 400, 'The request is not valid.');

const isObj = (v: unknown): v is Record<string, unknown> => typeof v === 'object' && v !== null && !Array.isArray(v);
const str = (v: unknown, max: number): string => (typeof v === 'string' ? v.replace(/[\u0000-\u001f\u007f]+/g, ' ').trim().slice(0, max) : '');
const int = (v: unknown, min: number, max: number, fallback: number): number =>
  typeof v === 'number' && Number.isFinite(v) ? Math.min(max, Math.max(min, Math.round(v))) : fallback;
const list = (v: unknown): unknown[] => (Array.isArray(v) ? v.slice(0, MAX_ITEMS) : []);

const DATE = /^\d{4}-\d{2}-\d{2}$/;
const TIME = /^([01]\d|2[0-3]):[0-5]\d$/;

function realDate(s: string): boolean {
  if (!DATE.test(s)) return false;
  const d = new Date(`${s}T00:00:00Z`);
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === s;
}

/** The optional quit-habit parts, each cleaned and capped; anything missing or malformed is just left out. */
function quitExtras(q: Record<string, unknown>): Partial<QuitItem> {
  const out: Partial<QuitItem> = {};
  const stage = str(q.stage, 80);
  const next = str(q.next, 80);
  if (stage) out.stage = stage;
  if (next) {
    out.next = next;
    if (typeof q.nextInHours === 'number') out.nextInHours = int(q.nextInHours, 0, 1_000_000, 0);
  }
  const slip = SLIP_TIMES.find((t) => t === q.slipTime);
  if (slip) out.slipTime = slip;
  const saved = str(q.saved, 24);
  if (saved) out.saved = saved;
  const tips = (Array.isArray(q.tips) ? q.tips : []).slice(0, MAX_TIPS).map((t) => str(t, 160)).filter(Boolean);
  if (tips.length) out.tips = tips;
  const safety = str(q.safety, 240);
  if (safety) out.safety = safety;
  return out;
}

export function parseContext(v: unknown): CoachContext {
  if (!isObj(v)) throw invalid();
  const today = str(v.today, 10);
  if (!realDate(today)) throw invalid();
  const time = str(v.time, 5);
  return {
    today,
    weekday: str(v.weekday, 12),
    time: TIME.test(time) ? time : '12:00',
    quit: list(v.quit).filter(isObj).map((q, i) => ({
      ref: `q${i + 1}`,
      name: str(q.name, 60),
      streakHours: int(q.streakHours, 0, 1_000_000, 0),
      bestHours: int(q.bestHours, 0, 1_000_000, 0),
      relapses: int(q.relapses, 0, 100_000, 0),
      ...quitExtras(q),
    })).filter((q) => q.name),
    build: list(v.build).filter(isObj).map((b, i) => ({
      ref: `b${i + 1}`,
      name: str(b.name, 80),
      today: int(b.today, 0, 999, 0),
      target: int(b.target, 1, 99, 1),
      streak: int(b.streak, 0, 100_000, 0),
      ...(typeof b.weekGoal === 'number' ? { weekDone: int(b.weekDone, 0, 7, 0), weekGoal: int(b.weekGoal, 1, 7, 1) } : {}),
      ...(typeof b.best === 'number' ? { best: int(b.best, 0, 100_000, 0) } : {}),
      ...(typeof b.last7Percent === 'number' ? { last7Percent: int(b.last7Percent, 0, 100, 0) } : {}),
    })).filter((b) => b.name),
    events: list(v.events).filter(isObj).map((e) => {
      const t = str(e.time, 5);
      return { title: str(e.title, 80), date: str(e.date, 10), ...(TIME.test(t) ? { time: t } : {}) };
    }).filter((e) => e.title && realDate(e.date)),
  };
}

export function parseChatBody(v: unknown): ChatBody {
  if (!isObj(v) || !Array.isArray(v.messages)) throw invalid();
  const messages = v.messages.slice(-MAX_TURNS).filter(isObj).map((m) => ({
    role: m.role === 'assistant' ? ('assistant' as const) : ('user' as const),
    text: str(m.text, m.role === 'assistant' ? 1200 : MAX_MESSAGE),
  })).filter((m) => m.text);
  if (messages.length === 0 || messages[messages.length - 1]!.role !== 'user') throw invalid();
  const focus = str(v.focus, 4);
  return { messages, context: parseContext(v.context), ...(/^q\d{1,2}$/.test(focus) ? { focus } : {}) };
}

export function parseVoiceBody(v: unknown): VoiceBody {
  if (!isObj(v) || typeof v.audio !== 'string') throw invalid();
  const audio = v.audio;
  if (audio.length < 200 || audio.length > MAX_AUDIO_BASE64 || !/^[A-Za-z0-9+/]+={0,2}$/.test(audio)) throw invalid();
  const mime = str(v.mime, 30).toLowerCase();
  if (!AUDIO_MIMES.includes(mime)) throw invalid();
  return { audio, mime, context: parseContext(v.context) };
}

/** Pulls the first JSON object out of a model's answer (some models wrap it in text or a code fence). */
export function extractJson(text: string): Record<string, unknown> | null {
  const start = text.indexOf('{');
  const end = text.lastIndexOf('}');
  if (start < 0 || end <= start) return null;
  try {
    const v = JSON.parse(text.slice(start, end + 1));
    return isObj(v) ? v : null;
  } catch {
    return null;
  }
}

/** A "HH:MM" time; read whole, so "10:00 pm" is dropped rather than cut to 10:00 in the morning. */
const time = (v: unknown): string | undefined => {
  const t = str(v, 16);
  return TIME.test(t) ? t : undefined;
};
const wholeIn = (v: unknown, min: number, max: number): number | undefined =>
  typeof v === 'number' && Number.isFinite(v) && v >= min && v <= max ? Math.round(v) : undefined;

/** A good habit's reminder request, or undefined when nothing usable was said. */
function cleanRemind(v: unknown): RemindRequest | undefined {
  if (!isObj(v)) return undefined;
  const out: RemindRequest = {};
  const every = wholeIn(v.everyHours, 1, 12);
  if (every !== undefined) out.everyHours = every;
  const from = time(v.from);
  const until = time(v.until);
  if (from !== until) {
    if (from) out.from = from;
    if (until) out.until = until;
  }
  const at = [...new Set((Array.isArray(v.at) ? v.at : []).map(time).filter((t): t is string => !!t))].sort().slice(0, MAX_REMIND_TIMES);
  if (at.length) out.at = at;
  const times = wholeIn(v.timesADay, 1, MAX_REMIND_TIMES);
  if (times !== undefined) out.timesADay = times;
  return Object.keys(out).length ? out : undefined;
}

/** Minutes before an event, each between 0 and a year, smallest first. */
function cleanLeads(v: unknown): number[] {
  const leads = (Array.isArray(v) ? v : []).map((m) => wholeIn(m, 0, MAX_LEAD_MINUTES)).filter((m): m is number => m !== undefined);
  return [...new Set(leads)].sort((a, b) => a - b).slice(0, MAX_EVENT_REMINDERS);
}

/** Keeps only well-formed things to add; a model's answer is never trusted as is. */
export function cleanActions(v: unknown): CoachAction[] {
  const out: CoachAction[] = [];
  for (const a of Array.isArray(v) ? v : []) {
    if (!isObj(a) || out.length >= MAX_ACTIONS) continue;
    if (a.type === 'quit') {
      const name = str(a.name, 60);
      if (name) out.push({ type: 'quit', name });
    } else if (a.type === 'build') {
      const name = str(a.name, 80);
      const week = typeof a.daysPerWeek === 'number' ? int(a.daysPerWeek, 1, 7, 7) : null;
      const remind = cleanRemind(a.remind);
      if (name) out.push({ type: 'build', name, perDay: week !== null && week < 7 ? 1 : int(a.perDay, 1, 99, 1), daysPerWeek: week !== null && week < 7 ? week : null, ...(remind ? { remind } : {}) });
    } else if (a.type === 'event') {
      const title = str(a.title, 80);
      const date = str(a.date, 10);
      const at = str(a.time, 5);
      const leads = cleanLeads(a.remindBefore);
      if (title && realDate(date)) out.push({ type: 'event', title, date, time: TIME.test(at) ? at : null, ...(leads.length ? { remindBefore: leads } : {}) });
    }
  }
  return out;
}

export interface CoachAnswer {
  reply: string;
  show: string[];
  actions: CoachAction[];
}

/** Reads a chat answer; plain text (no JSON) is accepted as the reply itself. */
export function readChatAnswer(text: string, ctx: CoachContext): CoachAnswer | null {
  const json = extractJson(text);
  if (!json) {
    const reply = str(text, 1200);
    return reply && !reply.startsWith('{') ? { reply, show: [], actions: [] } : null;
  }
  const reply = typeof json.reply === 'string' ? json.reply.trim().slice(0, 1200) : '';
  if (!reply) return null;
  const known = new Set(['overview', ...ctx.quit.map((q) => q.ref), ...ctx.build.map((b) => b.ref)]);
  const show = [...new Set((Array.isArray(json.show) ? json.show : []).filter((r): r is string => typeof r === 'string' && known.has(r)))].slice(0, 2);
  return { reply, show, actions: cleanActions(json.actions) };
}

export interface VoiceAnswer {
  transcript: string;
  actions: CoachAction[];
}

export function readVoiceAnswer(text: string, transcript?: string): VoiceAnswer | null {
  const json = extractJson(text);
  if (!json) return null;
  const heard = transcript ?? (typeof json.transcript === 'string' ? json.transcript.trim().slice(0, 1000) : '');
  return { transcript: heard, actions: cleanActions(json.actions) };
}
