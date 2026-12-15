import { test } from 'node:test';
import assert from 'node:assert/strict';
import { handle, type Deps } from '../src/app.js';
import { CoachService } from '../src/ai/coach.js';
import { cleanActions, parseContext, readChatAnswer } from '../src/ai/model.js';
import { chatSystem, voiceSystem } from '../src/ai/prompts.js';
import { gemini, openAiCompatible, ProviderError, type Provider } from '../src/ai/providers.js';
import type { Usage, UsageKind, UsageStore } from '../src/ai/usage.js';
import { buildProviders, buildProviderSets, type Env } from '../src/index.js';

class MemoryUsage implements UsageStore {
  rows = new Map<string, Usage>();
  async get(uid: string, day: string) { return this.rows.get(`${uid}|${day}`) ?? { chat: 0, voice: 0 }; }
  async reserve(uid: string, day: string, kind: UsageKind, limit: number) {
    const u = { ...(await this.get(uid, day)) };
    if (u[kind] >= limit) return null;
    u[kind]++;
    this.rows.set(`${uid}|${day}`, u);
    return u;
  }
  async refund(uid: string, day: string, kind: UsageKind) {
    const u = await this.get(uid, day);
    this.rows.set(`${uid}|${day}`, { ...u, [kind]: Math.max(u[kind] - 1, 0) });
  }
  async prune() {}
}

const CTX = {
  today: '2026-11-11', weekday: 'Wednesday', time: '14:05',
  quit: [{ name: 'Smoking', streakHours: 52, bestHours: 300, relapses: 2 }],
  build: [{ name: 'Water', today: 3, target: 5, streak: 4 }, { name: 'Gym', today: 0, target: 1, streak: 2, weekDone: 1, weekGoal: 3 }],
  events: [{ title: 'Exam', date: '2026-11-14', time: '09:00' }],
};
const AUDIO = 'A'.repeat(400);

const good = (name: string, answer: string, extra: Partial<Provider> = {}): Provider & { calls: number } => {
  const p = { name, calls: 0, async chat() { p.calls++; return answer; }, ...extra };
  return p;
};
const broken = (name: string, status = 429): Provider & { calls: number } => {
  const p = { name, calls: 0, async chat(): Promise<string> { p.calls++; throw new ProviderError(name, status); } };
  return p;
};

function service(providers: Provider[], limits = { chatPerDay: 3, voicePerDay: 1 }) {
  const usage = new MemoryUsage();
  const notes: string[] = [];
  return { usage, notes, coach: new CoachService(providers, usage, limits, () => Date.parse('2026-11-11T12:00:00Z'), (p, s, ms) => notes.push(`${p}:${s}:${ms}`)) };
}

const chatBody = (text = 'How am I doing with smoking?') => ({ messages: [{ role: 'user', text }], context: CTX });

test('chat falls through the chain to the first service that answers', async () => {
  const a = broken('gemini');
  const b = good('groq', '{"show":[]}');
  const c = good('cloudflare', '```json\n{"reply":"52 hours clean. **Keep going.**","show":["q1","zz","b9"],"actions":[]}\n```');
  const d = good('mistral', '{"reply":"unused"}');
  const { coach, notes, usage } = service([a, b, c, d]);
  const r = await coach.chat('u1', chatBody());
  assert.equal(r.provider, 'cloudflare');
  assert.equal(r.reply, '52 hours clean. **Keep going.**');
  assert.deepEqual(r.show, ['q1'], 'unknown refs are dropped');
  assert.deepEqual(notes, ['gemini:429:0', 'groq:422:0', 'cloudflare:200:0'], 'every attempt is noted with its time; the fixed clock makes it 0');
  assert.equal(d.calls, 0);
  assert.deepEqual(r.remaining, { chat: 2, voice: 1, chatLimit: 3, voiceLimit: 1 });
  assert.equal((await usage.get('u1', '2026-11-11')).chat, 1);
});

test('the daily limit is per user, and a failed answer does not use it up', async () => {
  const { coach, usage } = service([good('groq', '{"reply":"ok"}')], { chatPerDay: 2, voicePerDay: 1 });
  await coach.chat('u1', chatBody());
  await coach.chat('u1', chatBody());
  await assert.rejects(coach.chat('u1', chatBody()), (e: any) => e.code === 'daily_limit' && e.status === 429);
  assert.equal((await coach.chat('u2', chatBody())).remaining.chat, 1);

  const down = service([broken('gemini'), broken('groq', 500)]);
  await assert.rejects(down.coach.chat('u1', chatBody()), (e: any) => e.code === 'ai_unavailable' && e.status === 503);
  assert.equal((await down.usage.get('u1', '2026-11-11')).chat, 0, 'refunded');
  assert.equal((await usage.get('u1', '2026-11-11')).chat, 2);

  const none = service([]);
  await assert.rejects(none.coach.chat('u1', chatBody()), (e: any) => e.code === 'ai_unavailable');
  assert.equal((await none.coach.quota('u1')).available, false);
});

test('a voice note is understood directly, or by speech-to-text plus a chat model', async () => {
  const heard = '{"transcript":"I want to stop smoking and drink 5 cups of water a day, meeting next Monday 7pm","actions":[{"type":"quit","name":"Smoking"},{"type":"build","name":"Drink water","perDay":5,"daysPerWeek":null},{"type":"event","title":"Meeting","date":"2026-11-16","time":"19:00"}]}';
  const direct = service([good('gemini', '', { async listen() { return heard; } })]);
  const r = await direct.coach.voice('u1', { audio: AUDIO, mime: 'audio/mp4', context: CTX });
  assert.equal(r.provider, 'gemini');
  assert.equal(r.actions.length, 3);
  assert.deepEqual(r.actions[2], { type: 'event', title: 'Meeting', date: '2026-11-16', time: '19:00' });
  await assert.rejects(direct.coach.voice('u1', { audio: AUDIO, mime: 'audio/mp4', context: CTX }), (e: any) => e.code === 'daily_limit');

  const twoStep = service([
    good('gemini', '', { async listen(): Promise<string> { throw new ProviderError('gemini', 429); } }),
    good('groq', 'nope', { async transcribe() { return ' go to the gym three days a week '; } }),
    good('mistral', '{"actions":[{"type":"build","name":"Gym","perDay":4,"daysPerWeek":3}]}'),
  ]);
  const t = await twoStep.coach.voice('u1', { audio: AUDIO, mime: 'audio/mp4', context: CTX });
  assert.equal(t.provider, 'groq+mistral');
  assert.equal(t.transcript, 'go to the gym three days a week');
  assert.deepEqual(t.actions, [{ type: 'build', name: 'Gym', perDay: 1, daysPerWeek: 3 }]);

  const deaf = service([good('mistral', '{"actions":[]}')]);
  await assert.rejects(deaf.coach.voice('u1', { audio: AUDIO, mime: 'audio/mp4', context: CTX }), (e: any) => e.code === 'ai_unavailable');
  assert.equal((await deaf.usage.get('u1', '2026-11-11')).voice, 0);
});

test('reminder requests in actions are kept when well formed and dropped otherwise', () => {
  assert.deepEqual(cleanActions([
    // "Kidney medicine 5 times a day, remind me every 3 hours during the day"
    { type: 'build', name: 'Kidney medicine', perDay: 5, daysPerWeek: null, remind: { everyHours: 3, from: '09:00', until: '21:00', at: null, timesADay: null } },
    // "at 8am and 8pm", out of order and repeated
    { type: 'build', name: 'Pills', perDay: 2, remind: { at: ['20:00', '08:00', '20:00', '9am'] } },
    { type: 'build', name: 'Stretch', remind: { timesADay: 4 } },
    // Nothing usable, or nothing said: no remind key at all
    { type: 'build', name: 'Read', remind: { everyHours: 30, from: '25:00', until: '10:00 pm', timesADay: 0 } },
    { type: 'build', name: 'Walk', remind: null },
    { type: 'build', name: 'Same', remind: { from: '10:00', until: '10:00' } },
    { type: 'event', title: 'Exam', date: '2026-12-20', time: '09:00', remindBefore: [1440, 60, 60, -5, 'x', 600000, 10, 0] },
    { type: 'event', title: 'Trip', date: '2026-12-21', time: null, remindBefore: [] },
  ]), [
    { type: 'build', name: 'Kidney medicine', perDay: 5, daysPerWeek: null, remind: { everyHours: 3, from: '09:00', until: '21:00' } },
    { type: 'build', name: 'Pills', perDay: 2, daysPerWeek: null, remind: { at: ['08:00', '20:00'] } },
    { type: 'build', name: 'Stretch', perDay: 1, daysPerWeek: null, remind: { timesADay: 4 } },
    { type: 'build', name: 'Read', perDay: 1, daysPerWeek: null },
    { type: 'build', name: 'Walk', perDay: 1, daysPerWeek: null },
    { type: 'build', name: 'Same', perDay: 1, daysPerWeek: null },
    { type: 'event', title: 'Exam', date: '2026-12-20', time: '09:00', remindBefore: [0, 10, 60] },
    { type: 'event', title: 'Trip', date: '2026-12-21', time: null },
  ]);

  const voice = voiceSystem(parseContext(CTX), true);
  assert.match(voice, /"remind"/);
  assert.match(voice, /everyHours/);
  assert.match(voice, /During the day.*09:00 to 21:00/);
  assert.match(voice, /في النهار/);
  assert.match(voice, /remindBefore/);
  // Owner rules 2026-12-12: bare hours are PM, Egyptian meal times, quit habits get no reminders.
  assert.match(voice, /"at 3, 6 and 8" = \["15:00","18:00","20:00"\]/);
  assert.match(voice, /lunch 15:00/);
  assert.match(voice, /Quit habits have no reminders/);
  // Owner rule 2026-12-13: water with no amount is 3 litres in 250 ml cups.
  assert.match(voice, /no amount said .* = perDay 12 \(3 litres a day\)/);
  assert.match(voice, /4 cups a litre/);
});

test('requests and model answers are cleaned before use', () => {
  const ctx = parseContext({ ...CTX, quit: [{ name: 'x'.repeat(200), streakHours: -5 }, { name: '' }], events: [{ title: 'Bad', date: '2026-02-31' }, ...CTX.events], name: 'Ann', email: 'a@b.c' });
  assert.equal(ctx.quit.length, 1);
  assert.equal(ctx.quit[0]!.name.length, 60);
  assert.equal(ctx.quit[0]!.streakHours, 0);
  assert.equal(ctx.events.length, 1);
  assert.ok(!JSON.stringify(ctx).includes('Ann'), 'unknown fields such as a name never pass through');
  assert.throws(() => parseContext({ ...CTX, today: 'yesterday' }));

  assert.deepEqual(cleanActions([
    { type: 'quit', name: '  Vaping\n' }, { type: 'quit' }, { type: 'delete_all' }, 'x',
    { type: 'build', name: 'Read', perDay: 500 }, { type: 'build', name: 'Run', daysPerWeek: 7, perDay: 2 },
    { type: 'event', title: 'Trip', date: '2026-13-01' }, { type: 'event', title: 'Trip', date: '2026-12-01', time: '25:00' },
  ]), [
    { type: 'quit', name: 'Vaping' },
    { type: 'build', name: 'Read', perDay: 99, daysPerWeek: null }, { type: 'build', name: 'Run', perDay: 2, daysPerWeek: null },
    { type: 'event', title: 'Trip', date: '2026-12-01', time: null },
  ]);
  assert.equal(cleanActions(Array.from({ length: 20 }, () => ({ type: 'quit', name: 'A' }))).length, 8);
  assert.equal(readChatAnswer('Just keep going today.', parseContext(CTX))!.reply, 'Just keep going today.');
  assert.equal(readChatAnswer('{"show":["q1"]}', parseContext(CTX)), null);

  const sys = chatSystem(parseContext(CTX), 'q1');
  assert.match(sys, /q1 Smoking: 2d, best 12d, 2 relapses \[user is focused on this one\]/);
  assert.match(sys, /b2 Gym: 1\/3 days this week, not done today, 2 week streak/);
  assert.match(sys, /Exam: 2026-11-14 09:00/);
  assert.match(voiceSystem(parseContext(CTX), true), /Already in the app \(do not add again\): Smoking, Water, Gym\./);
});

test('the richer habit context is cleaned and shown to the AI', () => {
  const ctx = parseContext({
    ...CTX,
    quit: [{
      name: 'Smoking', streakHours: 52, bestHours: 300, relapses: 3,
      stage: 'Carbon monoxide clears', next: 'Taste and smell sharpen', nextInHours: 20,
      slipTime: 'evening', saved: 'E£ 340',
      tips: ['Delay 5 minutes', 'Drink water', 'a third tip is dropped'], safety: 'Talk to a doctor if you use nicotine replacement.',
    }, { name: 'Sugar', streakHours: 5, bestHours: 5, relapses: 0, slipTime: 'teatime', tips: 'not a list', nextInHours: 4 }],
    build: [{ name: 'Water', today: 3, target: 5, streak: 4, best: 9, last7Percent: 140 }, { name: 'Gym', today: 0, target: 1, streak: 1, weekDone: 1, weekGoal: 3, best: 1 }],
  });
  assert.deepEqual(ctx.quit[0]!.tips, ['Delay 5 minutes', 'Drink water']);
  // Unknown or malformed parts are left out, never guessed; nextInHours means nothing without a next milestone.
  assert.deepEqual(ctx.quit[1], { ref: 'q2', name: 'Sugar', streakHours: 5, bestHours: 5, relapses: 0 });
  assert.equal(ctx.build[0]!.last7Percent, 100);

  const sys = chatSystem(ctx, 'q1');
  assert.match(sys, /q1 Smoking: 2d, best 12d, 3 relapses, slips mostly in the evening, saved E£ 340 this streak \[user is focused on this one\]/);
  assert.match(sys, /timeline: reached "Carbon monoxide clears"; next "Taste and smell sharpen" in 20h/);
  assert.match(sys, /tips: Delay 5 minutes \| Drink water\n/);
  assert.match(sys, /safety: Talk to a doctor/);
  // The coach no longer repeats a disclaimer in every reply, but keeps the real safety rules.
  assert.doesNotMatch(sys, /You are not a doctor/);
  assert.match(sys, /No disclaimers/);
  assert.match(sys, /not a licensed doctor/);
  assert.match(sys, /self-harm, put that first/);
  assert.match(sys, /- q2 Sugar: 5h, best 5h, 0 relapses\n/);
  assert.match(sys, /b1 Water: 3\/5 today, 4 day streak \(best 9 days\), 100% of the last 7 days/);
  assert.match(sys, /b2 Gym: 1\/3 days this week, not done today, 1 week streak \(best 1 week\)/);
});

test('providers send the right request and read the answer', async () => {
  const seen: { url: string; headers: any; body: any }[] = [];
  const http = (answer: unknown, status = 200) => (async (url: any, init: any) => {
    seen.push({ url: String(url), headers: init.headers, body: typeof init.body === 'string' ? JSON.parse(init.body) : init.body });
    return new Response(JSON.stringify(answer), { status });
  }) as typeof fetch;
  const req = { system: 'SYS', turns: [{ role: 'user' as const, text: 'hi' }, { role: 'assistant' as const, text: 'yo' }, { role: 'user' as const, text: 'ok' }], maxTokens: 100, temperature: 0.5, timeoutMs: 5000 };

  const g = gemini('KEY', 'gemini-flash-latest', http({ candidates: [{ content: { parts: [{ text: 'thinking', thought: true }, { text: '{"reply":"a"}' }] } }] }));
  assert.equal(await g.chat(req), '{"reply":"a"}');
  assert.match(seen[0]!.url, /models\/gemini-flash-latest:generateContent$/);
  assert.equal(seen[0]!.headers['x-goog-api-key'], 'KEY');
  assert.ok(!seen[0]!.url.includes('KEY'), 'the key is never in the URL');
  assert.deepEqual(seen[0]!.body.contents.map((c: any) => c.role), ['user', 'model', 'user']);
  await g.listen!({ base64: AUDIO, mime: 'audio/mp4' }, 'SYS', 5000);
  assert.deepEqual(seen[1]!.body.contents[0].parts[0], { inlineData: { mimeType: 'audio/mp4', data: AUDIO } });

  const o = openAiCompatible('groq', 'https://api.groq.com/openai/v1', 'K2', 'm', { whisperModel: 'w' }, http({ choices: [{ message: { content: 'x' } }], text: 'spoken' }));
  assert.equal(await o.chat(req), 'x');
  assert.equal(seen[2]!.headers.Authorization, 'Bearer K2');
  assert.equal(seen[2]!.body.messages[0].content, 'SYS');
  assert.deepEqual(seen[2]!.body.response_format, { type: 'json_object' });
  assert.equal(await o.transcribe!({ base64: AUDIO, mime: 'audio/mp4' }, 5000), 'spoken');
  assert.match(seen[3]!.url, /audio\/transcriptions$/);

  await assert.rejects(gemini('K', 'm', http({}, 429)).chat(req), (e: any) => e instanceof ProviderError && e.status === 429);
  await assert.rejects(gemini('K', 'm', http({ candidates: [] })).chat(req), ProviderError);
});

test('the chain follows AI_CHAIN and skips services without a key', () => {
  const env = { AI_CHAIN: 'mistral, groq,cloudflare,groq,unknown,gemini', GROQ_API_KEY: 'k', AI: { run: async () => ({}) }, GROQ_MODEL: 'm', GROQ_WHISPER_MODEL: 'w', CF_MODEL: 'c', CF_WHISPER_MODEL: 'cw' } as unknown as Env;
  assert.deepEqual(buildProviders(env).map((p) => p.name), ['groq', 'cloudflare']);
  assert.deepEqual(buildProviders({ ...env, AI_CHAIN: '' }).map((p) => p.name), []);
});

test('Qwen and OpenAI join the chain, and OpenAI gets reasoning-model parameters', async () => {
  const env = {
    AI_CHAIN: 'qwen,openai', QWEN_API_KEY: 'QK', QWEN_MODEL: 'qwen-plus', QWEN_BASE_URL: 'https://dashscope-intl.aliyuncs.com/compatible-mode/v1',
    OPENAI_API_KEY: 'OK', OPENAI_MODEL: 'gpt-6-luna',
  } as unknown as Env;
  assert.deepEqual(buildProviders(env).map((p) => p.name), ['qwen', 'openai']);
  assert.deepEqual(buildProviders({ ...env, OPENAI_API_KEY: undefined }).map((p) => p.name), ['qwen'], 'no key, no paid fallback');

  const seen: any[] = [];
  const http = (async (url: any, init: any) => {
    seen.push({ url: String(url), body: JSON.parse(init.body) });
    return new Response(JSON.stringify({ choices: [{ message: { content: '{"reply":"ok"}' } }] }));
  }) as typeof fetch;
  const req = { system: 'SYS', turns: [{ role: 'user' as const, text: 'hi' }], maxTokens: 450, temperature: 0.6, timeoutMs: 5000 };
  await openAiCompatible('qwen', 'https://dashscope-intl.aliyuncs.com/compatible-mode/v1', 'QK', 'qwen-plus', {}, http).chat(req);
  await openAiCompatible('openai', 'https://api.openai.com/v1', 'OK', 'gpt-6-luna', { reasoningEffort: 'none' }, http).chat(req);
  assert.equal(seen[0].url, 'https://dashscope-intl.aliyuncs.com/compatible-mode/v1/chat/completions');
  assert.equal(seen[0].body.max_tokens, 450);
  assert.equal(seen[0].body.temperature, 0.6);
  assert.deepEqual(seen[0].body.response_format, { type: 'json_object' });
  assert.equal(seen[1].url, 'https://api.openai.com/v1/chat/completions');
  assert.equal(seen[1].body.max_completion_tokens, 450);
  assert.equal(seen[1].body.reasoning_effort, 'none');
  assert.equal(seen[1].body.max_tokens, undefined);
  assert.equal(seen[1].body.temperature, undefined);
});

test('coach routes need a sign-in, respect the rate limit and answer over HTTP', async () => {
  const { coach } = service([good('groq', '{"reply":"hi","show":["overview"]}')]);
  const deps = (allowed: boolean): Deps => ({ notion: null as any, coach, verify: async (t) => (t === 'good' ? 'u9' : null), limit: async () => allowed });
  const call = async (path: string, body: unknown, token?: string, allowed = true) => {
    const res = await handle(new Request(`https://w.example${path}`, {
      method: body === undefined ? 'GET' : 'POST',
      headers: { ...(token ? { Authorization: `Bearer ${token}` } : {}), 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    }), deps(allowed));
    return { status: res.status, body: await res.json() as any };
  };
  assert.equal((await call('/v1/coach/chat', chatBody())).status, 401);
  assert.equal((await call('/v1/coach/chat', chatBody(), 'good', false)).status, 429);
  assert.equal((await call('/v1/coach/chat', { messages: [] }, 'good')).status, 400);
  assert.equal((await call('/v1/coach/voice', { audio: 'x', mime: 'audio/mp4', context: CTX }, 'good')).status, 400);
  assert.equal((await call('/v1/coach/voice', { audio: AUDIO, mime: 'text/html', context: CTX }, 'good')).status, 400);
  const ok = await call('/v1/coach/chat', chatBody(), 'good');
  assert.equal(ok.status, 200);
  assert.deepEqual(ok.body.show, ['overview']);
  const q = await call('/v1/coach/quota', undefined, 'good');
  assert.deepEqual(q.body, { remaining: { chat: 2, voice: 1, chatLimit: 3, voiceLimit: 1 }, available: true });
});

test('chat and voice notes can each have their own order, falling back to AI_CHAIN', () => {
  const env = {
    AI_CHAIN: 'gemini,groq', AI_CHAT_CHAIN: 'gemma,cloudflare,groq', AI_VOICE_CHAIN: ' ',
    GEMINI_API_KEY: 'K', GEMINI_MODEL: 'gemini-flash-lite-latest', GEMMA_MODEL: 'gemma-4-26b-a4b-it',
    GROQ_API_KEY: 'k', GROQ_MODEL: 'm', GROQ_WHISPER_MODEL: 'w', AI: { run: async () => ({}) }, CF_MODEL: 'c', CF_WHISPER_MODEL: 'cw',
  } as unknown as Env;
  const sets = buildProviderSets(env);
  assert.deepEqual(sets.chat.map((p) => p.name), ['gemma', 'cloudflare', 'groq']);
  assert.deepEqual(sets.voice.map((p) => p.name), ['gemini', 'groq'], 'a blank voice order means AI_CHAIN');
  const gemma = sets.chat[0]!;
  assert.equal(gemma.listen, undefined, 'Gemma does not take audio');
  assert.deepEqual(buildProviders({ ...env, GEMMA_MODEL: undefined }, 'gemma,groq').map((p) => p.name), ['groq'], 'no Gemma model, no Gemma');
});

test('Gemma is asked without JSON mode, on the Gemini key', async () => {
  let sent: any;
  let url = '';
  const http = (async (u: string, o: any) => { url = u; sent = JSON.parse(o.body); return new Response(JSON.stringify({ candidates: [{ content: { parts: [{ text: '{"reply":"hi"}' }] } }] })); }) as unknown as typeof fetch;
  const p = gemini('K', 'gemma-4-26b-a4b-it', http, { name: 'gemma', jsonMode: false, audio: false, thinking: false });
  assert.equal(await p.chat({ system: 's', turns: [{ role: 'user', text: 'x' }], maxTokens: 10, temperature: 0.5, timeoutMs: 1000 }), '{"reply":"hi"}');
  assert.equal(p.name, 'gemma');
  assert.ok(url.endsWith('/models/gemma-4-26b-a4b-it:generateContent'));
  assert.equal(sent.generationConfig.responseMimeType, undefined);
  assert.deepEqual(sent.generationConfig.thinkingConfig, { thinkingLevel: 'MINIMAL' }, 'Gemma 4 thinks unless told not to');
  assert.deepEqual(sent.systemInstruction, { parts: [{ text: 's' }] });
  await gemini('K', 'gemini-flash-lite-latest', http).chat({ system: 's', turns: [{ role: 'user', text: 'x' }], maxTokens: 10, temperature: 0.5, timeoutMs: 1000 });
  assert.equal(sent.generationConfig.thinkingConfig, undefined, 'Gemini gets the request as before');
  assert.equal(sent.generationConfig.responseMimeType, 'application/json');
});

test('voice notes use only the voice services, so they leave chat\'s quota alone', async () => {
  const chatOnly = good('gemma', '{"reply":"unused"}');
  const heard = good('groq', '{"transcript":"drank water","actions":[]}', { transcribe: async () => 'drank water' });
  const usage = new MemoryUsage();
  const coach = new CoachService({ chat: [chatOnly], voice: [heard] }, usage, { chatPerDay: 3, voicePerDay: 1 }, () => Date.parse('2026-11-11T12:00:00Z'));
  const r = await coach.voice('u1', { audio: AUDIO, mime: 'audio/mp4', context: CTX });
  assert.equal(r.provider, 'groq+groq');
  assert.equal(chatOnly.calls, 0);
  await assert.rejects(coach.voice('u1', { audio: AUDIO, mime: 'audio/mp4', context: CTX }), /voice notes/);
});

test('Workers AI can be asked to skip hidden reasoning', async () => {
  const seen: any[] = [];
  const ai = { run: async (_m: string, input: any) => { seen.push(input); return { response: '{"reply":"ok"}' }; } };
  const env = { AI_CHAIN: 'cloudflare', AI: ai, CF_MODEL: '@cf/google/gemma-4-26b-a4b-it', CF_WHISPER_MODEL: 'w', CF_THINKING: 'off' } as unknown as Env;
  const req = { system: 's', turns: [{ role: 'user' as const, text: 'x' }], maxTokens: 10, temperature: 0.5, timeoutMs: 1000 };
  await buildProviders(env)[0]!.chat(req);
  await buildProviders({ ...env, CF_THINKING: undefined })[0]!.chat(req);
  assert.deepEqual(seen[0].chat_template_kwargs, { enable_thinking: false });
  assert.equal(seen[1].chat_template_kwargs, undefined, 'other models get the request as before');
});
