// Teste de fumaça do WebSocket do mock (Node 22+, WebSocket global).
// Uso: node test-ws.mjs            (porta 18080 local)
//      BASE=http://host:porta node test-ws.mjs
const BASE = process.env.BASE || 'http://127.0.0.1:18080';
const WS = BASE.replace(/^http/, 'ws') + '/v1/ws';

const events = [];
const waiters = [];
const bySocket = new Map();

function open(name, token) {
  return new Promise((resolve, reject) => {
    const received = [];
    const ws = new WebSocket(`${WS}?token=mock.${token}`);
    bySocket.set(name, received);
    ws.addEventListener('open', () => resolve(ws));
    ws.addEventListener('error', (e) => reject(new Error('ws error ' + (e.message || ''))));
    ws.addEventListener('message', (e) => {
      const evt = JSON.parse(e.data);
      received.push(evt);
      events.push(evt);
      for (const w of [...waiters]) {
        if (w.match(evt)) {
          waiters.splice(waiters.indexOf(w), 1);
          w.resolve(evt);
        }
      }
    });
  });
}

function waitFor(match, ms = 4000) {
  const found = events.find(match);
  if (found) return Promise.resolve(found);
  return new Promise((resolve, reject) => {
    const w = { match, resolve };
    waiters.push(w);
    setTimeout(() => {
      const i = waiters.indexOf(w);
      if (i >= 0) {
        waiters.splice(i, 1);
        reject(new Error('timeout esperando evento'));
      }
    }, ms);
  });
}

const ana = await open('ana', 'u_ana');
const lucas = await open('lucas', 'u_lucas');

const helloAna = await waitFor((e) => e.type === 'hello' && e.data.userId === 'u_ana');
console.log('hello:', helloAna.data.userId);

// Ana digita -> Lucas deve receber typing
ana.send(JSON.stringify({ type: 'typing', data: { conversationId: 'c_ana', until: Date.now() + 5000 } }));
const typing = await waitFor((e) => e.type === 'typing' && e.data.userId === 'u_ana');
console.log('typing recebido por Lucas:', typing.data.name);

// Lucas envia via REST -> Ana deve receber message.new
const payload = {
  clientMessageId: crypto.randomUUID(),
  type: 'text',
  body: 'Mensagem via WebSocket',
};
const res = await fetch(`${BASE}/v1/conversations/c_ana/messages`, {
  method: 'POST',
  headers: { 'content-type': 'application/json', authorization: 'Bearer mock.u_lucas' },
  body: JSON.stringify(payload),
});
const sent = await res.json();
console.log('REST status:', res.status, 'seq:', sent.seq);

const pushed = await waitFor((e) => e.type === 'message.new' && e.data.id === sent.id);
console.log('message.new recebido por Ana:', pushed.data.body, '| seq', pushed.data.seq);

// O próprio remetente não deve receber o eco (checagem por socket, não global)
await new Promise((r) => setTimeout(r, 300));
const echoed = bySocket.get('lucas').some((e) => e.type === 'message.new' && e.data.id === sent.id);
console.log('sem eco para o remetente:', !echoed);

// Ping/pong do servidor
await new Promise((r) => setTimeout(r, 200));
ana.close();
lucas.close();

const ok = pushed.data.body === payload.body && !echoed;
console.log(ok ? 'WS OK' : 'WS FALHOU');
process.exit(ok ? 0 : 1);
