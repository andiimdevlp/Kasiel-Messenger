// Kasiel Messenger — mock API para desenvolvimento.
// Sem dependências: HTTP + WebSocket (RFC 6455) implementados com node:http/node:crypto.
// Não usar em produção. Estado em memória, reinicia a cada restart.

import http from 'node:http';
import crypto from 'node:crypto';

const PORT = Number(process.env.PORT || 8080);
const WS_GUID = '258EAFA5-E914-47DA-95CA-C5AB0DC85B11';
const OTP_CODE = '428310';

const now = () => Date.now();

// ---------------------------------------------------------------- estado

const state = {
  users: new Map(),
  conversations: new Map(),
  messagesByConv: new Map(),
  messages: new Map(),
  clientIds: new Map(),
  reads: new Map(),
  otps: new Map(),
  sockets: new Set(),
  uploads: new Map(),
  pollVotes: new Map(),
  pushTokens: new Map(),
  seq: 100,
};

function addUser(user) {
  state.users.set(user.id, user);
}

addUser({ id: 'u_lucas', name: 'Lucas Silva', phone: '+55 11 98765-4321', bio: 'Designer · São Paulo', color: '#FF9F6B', online: true });
addUser({ id: 'u_ana', name: 'Ana Lima', phone: '+55 11 98765-1234', bio: 'Produto', color: '#FF9F6B', online: true });
addUser({ id: 'u_pedro', name: 'Pedro Costa', phone: '+55 11 99999-0001', bio: '', color: '#5AA9FF', online: false });
addUser({ id: 'u_marina', name: 'Marina', phone: '+55 11 99999-0002', bio: '', color: '#4CC9A6', online: false });
addUser({ id: 'u_joao', name: 'João Souza', phone: '+55 11 99999-0003', bio: '', color: '#E879A4', online: false });

function createConversation({ id, kind, title, participantIds, lastRead = 0 }) {
  const conv = {
    id,
    kind,
    title: title || null,
    participantIds,
    createdAt: now() - 86400000,
    lastSeq: 0,
    lastMessageAt: now() - 3600000,
    lastMessagePreview: '',
  };
  state.conversations.set(id, conv);
  state.messagesByConv.set(id, []);
  state.reads.set(`u_lucas:${id}`, lastRead);
  return conv;
}

createConversation({ id: 'c_ana', kind: 'direct', participantIds: ['u_lucas', 'u_ana'], lastRead: 3 });
createConversation({ id: 'c_familia', kind: 'group', title: 'Grupo Família', participantIds: ['u_lucas', 'u_ana', 'u_pedro', 'u_marina'] });

function seedMessage(convId, senderId, body, minutesAgo) {
  const conv = state.conversations.get(convId);
  const seq = ++conv.lastSeq;
  const msg = {
    id: `m_${convId}_${seq}`,
    conversationId: convId,
    senderId,
    type: 'text',
    body,
    seq,
    status: 'SENT',
    createdAt: now() - minutesAgo * 60000,
    clientMessageId: null,
    replyToId: null,
  };
  state.messages.set(msg.id, msg);
  state.messagesByConv.get(convId).push(msg);
  conv.lastSeq = seq;
  conv.lastMessageAt = msg.createdAt;
  conv.lastMessagePreview = body;
  return msg;
}

seedMessage('c_ana', 'u_ana', 'Oi, tudo bem?', 28);
seedMessage('c_ana', 'u_lucas', 'Tudo ótimo! E você?', 27);
seedMessage('c_ana', 'u_ana', 'Consegue revisar o contrato?', 25);
seedMessage('c_ana', 'u_lucas', 'Consigo sim, mando até as 18h.', 24);
seedMessage('c_ana', 'u_ana', 'Recebido, obrigada!', 20);

seedMessage('c_familia', 'u_ana', 'Bom dia a todos!', 90);
seedMessage('c_familia', 'u_pedro', 'Bom dia! Como foi a semana?', 89);
seedMessage('c_familia', 'u_lucas', 'Bom dia!', 88);
seedMessage('c_familia', 'u_marina', 'Mandei a lista de compras', 85);
seedMessage('c_familia', 'u_ana', 'Show, obrigada!', 84);

// ---------------------------------------------------------------- util

const CORS = {
  'access-control-allow-origin': '*',
  'access-control-allow-methods': 'GET,POST,PATCH,DELETE,OPTIONS',
  'access-control-allow-headers': 'authorization,content-type',
};

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    'content-type': 'application/json; charset=utf-8',
    'content-length': Buffer.byteLength(body),
    ...CORS,
  });
  res.end(body);
}

function problem(res, status, code, title, detail) {
  sendJson(res, status, { type: 'about:blank', title, status, detail, code });
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let raw = '';
    req.on('data', (chunk) => {
      raw += chunk;
      if (raw.length > 1_000_000) {
        req.destroy();
        reject(new Error('payload_too_large'));
      }
    });
    req.on('end', () => {
      if (!raw) return resolve({});
      try {
        resolve(JSON.parse(raw));
      } catch {
        reject(new Error('invalid_json'));
      }
    });
    req.on('error', reject);
  });
}

function userFromRequest(req, url) {
  const header = req.headers.authorization || '';
  const bearer = header.match(/^Bearer mock\.(.+)$/);
  if (bearer) return state.users.get(bearer[1]) || null;
  const query = url.searchParams.get('token') || '';
  const q = query.match(/^mock\.(.+)$/);
  return q ? state.users.get(q[1]) || null : null;
}

function publicUser(user) {
  return {
    id: user.id,
    name: user.name,
    phone: user.phone,
    bio: user.bio,
    color: user.color,
    online: user.online,
    lastSeenAt: user.online ? now() : now() - 7200000,
  };
}

function serializeConversation(conv, viewerId) {
  const readSeq = state.reads.get(`${viewerId}:${conv.id}`) || 0;
  const items = state.messagesByConv.get(conv.id) || [];
  const unread = items.filter((m) => m.seq > readSeq && m.senderId !== viewerId).length;
  return {
    id: conv.id,
    kind: conv.kind,
    title: conv.title,
    participants: conv.participantIds.map((id) => publicUser(state.users.get(id))),
    lastMessagePreview: conv.lastMessagePreview,
    lastMessageAt: conv.lastMessageAt,
    lastSeq: conv.lastSeq,
    unreadCount: unread,
  };
}

function participantsOf(convId) {
  return state.conversations.get(convId)?.participantIds ?? [];
}

// ---------------------------------------------------------------- websocket

function wsAccept(key) {
  return crypto.createHash('sha1').update(key + WS_GUID).digest('base64');
}

function encodeFrame(opcode, payload) {
  const len = payload.length;
  let header;
  if (len < 126) {
    header = Buffer.from([0x80 | opcode, len]);
  } else if (len < 65536) {
    header = Buffer.alloc(4);
    header[0] = 0x80 | opcode;
    header[1] = 126;
    header.writeUInt16BE(len, 2);
  } else {
    header = Buffer.alloc(10);
    header[0] = 0x80 | opcode;
    header[1] = 127;
    header.writeBigUInt64BE(BigInt(len), 2);
  }
  return Buffer.concat([header, payload]);
}

function sendFrame(conn, opcode, payload) {
  if (conn.socket.destroyed) return;
  conn.socket.write(encodeFrame(opcode, payload));
}

function sendEvent(conn, type, data) {
  sendFrame(conn, 0x1, Buffer.from(JSON.stringify({
    v: 1,
    type,
    eventId: crypto.randomUUID(),
    ts: now(),
    data,
  })));
}

function broadcast(type, data, { except = null, only = null } = {}) {
  for (const conn of state.sockets) {
    if (conn === except) continue;
    if (only && !only(conn)) continue;
    sendEvent(conn, type, data);
  }
}

function closeConn(conn, code = 1000) {
  try {
    const payload = Buffer.alloc(2);
    payload.writeUInt16BE(code, 0);
    sendFrame(conn, 0x8, payload);
  } catch {
    /* ignore */
  }
  conn.socket.end();
  state.sockets.delete(conn);
}

function handleFrame(conn, opcode, payload) {
  if (opcode === 0x8) return closeConn(conn);
  if (opcode === 0x9) return sendFrame(conn, 0xA, payload); // ping -> pong
  if (opcode === 0xA) { conn.alive = true; return; }
  if (opcode !== 0x1) return;

  let event;
  try {
    event = JSON.parse(payload.toString('utf8'));
  } catch {
    return;
  }

  if (event.type === 'typing') {
    const { conversationId, until } = event.data || {};
    if (!participantsOf(conversationId).includes(conn.userId)) return;
    const me = state.users.get(conn.userId);
    broadcast('typing', {
      conversationId,
      userId: conn.userId,
      name: me.name,
      until: Number(until) || now() + 5000,
    }, { except: conn, only: (c) => participantsOf(conversationId).includes(c.userId) });
  }
}

function parseFrames(conn) {
  let buf = conn.buffer;
  while (buf.length >= 2) {
    const b0 = buf[0];
    const b1 = buf[1];
    const opcode = b0 & 0x0f;
    const masked = (b1 & 0x80) !== 0;
    let len = b1 & 0x7f;
    let offset = 2;

    if (len === 126) {
      if (buf.length < 4) break;
      len = buf.readUInt16BE(2);
      offset = 4;
    } else if (len === 127) {
      if (buf.length < 10) break;
      len = Number(buf.readBigUInt64BE(2));
      offset = 10;
    }

    let mask = null;
    if (masked) {
      if (buf.length < offset + 4) break;
      mask = buf.subarray(offset, offset + 4);
      offset += 4;
    }
    if (buf.length < offset + len) break;

    const payload = Buffer.from(buf.subarray(offset, offset + len));
    if (mask) {
      for (let i = 0; i < payload.length; i += 1) payload[i] ^= mask[i % 4];
    }
    buf = buf.subarray(offset + len);
    conn.buffer = buf;
    handleFrame(conn, opcode, payload);
  }
  conn.buffer = buf;
}

function attachWebSocket(socket, userId, head) {
  const conn = {
    socket,
    userId,
    buffer: head && head.length ? Buffer.from(head) : Buffer.alloc(0),
    alive: true,
  };
  state.sockets.add(conn);

  socket.on('data', (chunk) => {
    conn.buffer = Buffer.concat([conn.buffer, chunk]);
    parseFrames(conn);
  });
  socket.on('error', () => state.sockets.delete(conn));
  socket.on('close', () => state.sockets.delete(conn));

  const heartbeat = setInterval(() => {
    if (!conn.alive) {
      clearInterval(heartbeat);
      return closeConn(conn);
    }
    conn.alive = false;
    sendFrame(conn, 0x9, Buffer.alloc(0));
  }, 30000);

  socket.on('close', () => clearInterval(heartbeat));

  sendEvent(conn, 'hello', { userId, serverTime: now() });
  if (conn.buffer.length) parseFrames(conn);
}

// ---------------------------------------------------------------- rotas

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`);

  if (req.method === 'OPTIONS') {
    res.writeHead(204, CORS);
    return res.end();
  }

  if (url.pathname === '/health') {
    return sendJson(res, 200, { status: 'ok', service: 'kasiel-mock-api', time: now() });
  }

  try {
    // ---- auth
    if (req.method === 'POST' && url.pathname === '/v1/auth/otp') {
      const { phone } = await readBody(req);
      if (!phone) return problem(res, 422, 'phone_required', 'Telefone obrigatório', 'Envie phone');
      const challengeId = crypto.randomUUID();
      state.otps.set(challengeId, { phone, code: OTP_CODE, expiresAt: now() + 120000 });
      return sendJson(res, 201, {
        challengeId,
        expiresAt: now() + 120000,
        channel: 'sms',
        debugCode: OTP_CODE, // só no mock
      });
    }

    if (req.method === 'POST' && url.pathname === '/v1/auth/verify') {
      const { challengeId, code } = await readBody(req);
      const challenge = state.otps.get(challengeId);
      if (!challenge) return problem(res, 404, 'challenge_not_found', 'Código expirado', 'Solicite outro código');
      if (challenge.expiresAt < now()) return problem(res, 410, 'challenge_expired', 'Código expirado', 'Solicite outro código');
      if (String(code) !== challenge.code) return problem(res, 401, 'invalid_code', 'Código inválido', 'Verifique e tente de novo');
      state.otps.delete(challengeId);
      const user = [...state.users.values()].find((u) => u.phone === challenge.phone) || state.users.get('u_lucas');
      return sendJson(res, 200, {
        accessToken: `mock.${user.id}`,
        refreshToken: `mock.refresh.${user.id}`,
        expiresIn: 900,
        user: publicUser(user),
      });
    }

    // URLs pré-assinadas de upload/download não exigem Bearer.
    const isPresignedUpload = url.pathname.startsWith('/mock-upload/');
    const me = isPresignedUpload ? state.users.get('u_lucas') : userFromRequest(req, url);
    if (!me) return problem(res, 401, 'unauthorized', 'Não autenticado', 'Token ausente ou inválido');

    // ---- push
    if (req.method === 'POST' && url.pathname === '/v1/push/token') {
      const body = await readBody(req);
      if (!body.token) return problem(res, 422, 'token_required', 'Token obrigatório', 'Envie token');
      state.pushTokens.set(`${me.id}:${body.token}`, {
        userId: me.id,
        token: body.token,
        platform: body.platform || 'android',
        registeredAt: now(),
      });
      return sendJson(res, 202, { ok: true });
    }

    // ---- perfil
    if (req.method === 'GET' && url.pathname === '/v1/me') {
      return sendJson(res, 200, publicUser(me));
    }
    if (req.method === 'PATCH' && url.pathname === '/v1/me') {
      const patch = await readBody(req);
      if (typeof patch.name === 'string') me.name = patch.name.slice(0, 60);
      if (typeof patch.bio === 'string') me.bio = patch.bio.slice(0, 139);
      return sendJson(res, 200, publicUser(me));
    }

    // ---- contatos
    if (req.method === 'GET' && url.pathname === '/v1/contacts') {
      const items = [...state.users.values()]
        .filter((user) => user.id !== me.id)
        .map((user) => ({ ...publicUser(user), status: user.online ? 'online' : 'visto recentemente' }));
      return sendJson(res, 200, { items });
    }

    // ---- conversas
    if (req.method === 'GET' && url.pathname === '/v1/conversations') {
      const list = [...state.conversations.values()]
        .filter((c) => c.participantIds.includes(me.id))
        .sort((a, b) => b.lastMessageAt - a.lastMessageAt)
        .map((c) => serializeConversation(c, me.id));
      return sendJson(res, 200, { items: list });
    }

    if (req.method === 'POST' && url.pathname === '/v1/conversations') {
      const body = await readBody(req);
      const participantIds = Array.isArray(body.participantIds) ? body.participantIds : [];
      if (!participantIds.length) return problem(res, 422, 'participants_required', 'Participantes obrigatórios', 'Envie participantIds');
      const id = `c_${crypto.randomUUID().slice(0, 8)}`;
      const conv = createConversation({
        id,
        kind: body.kind === 'group' ? 'group' : 'direct',
        title: body.title,
        participantIds: [...new Set([me.id, ...participantIds])],
      });
      return sendJson(res, 201, serializeConversation(conv, me.id));
    }

    const convMatch = url.pathname.match(/^\/v1\/conversations\/([^/]+)(\/.*)?$/);
    if (convMatch) {
      const conv = state.conversations.get(convMatch[1]);
      if (!conv) return problem(res, 404, 'conversation_not_found', 'Conversa não encontrada', convMatch[1]);
      if (!conv.participantIds.includes(me.id)) return problem(res, 403, 'forbidden', 'Sem acesso', 'Você não participa desta conversa');

      // ---- mensagens
      if (req.method === 'GET' && convMatch[2] === '/messages') {
        const before = Number(url.searchParams.get('before') || 0);
        const after = Number(url.searchParams.get('after') || 0);
        const limit = Math.min(Number(url.searchParams.get('limit') || 50), 100);
        let items = state.messagesByConv.get(conv.id) || [];
        if (after) items = items.filter((m) => m.seq > after);
        if (before) items = items.filter((m) => m.seq < before);
        items = items.slice(-limit);
        return sendJson(res, 200, { items, hasMore: items.length === limit });
      }

      const voteMatch = url.pathname.match(/^\/v1\/conversations\/([^/]+)\/messages\/([^/]+)\/vote$/);
      if (req.method === 'POST' && voteMatch) {
        const body = await readBody(req);
        const message = state.messages.get(voteMatch[2]);
        if (!message || message.conversationId !== conv.id) {
          return problem(res, 404, 'message_not_found', 'Mensagem não encontrada', voteMatch[2]);
        }
        if (!message.poll) {
          return problem(res, 422, 'not_a_poll', 'Não é enquete', 'Mensagem sem poll');
        }
        const option = message.poll.options.find((o) => o.id === body.optionId);
        if (!option) return problem(res, 422, 'option_required', 'Opção inválida', 'Envie optionId');
        const voters = state.pollVotes.get(message.id) || new Set();
        if (!voters.has(me.id)) {
          voters.add(me.id);
          state.pollVotes.set(message.id, voters);
          option.votes = Number(option.votes || 0) + 1;
        }
        broadcast('message.updated', message, {
          only: (c) => conv.participantIds.includes(c.userId),
        });
        return sendJson(res, 200, message);
      }

      if (req.method === 'POST' && convMatch[2] === '/messages') {
        const body = await readBody(req);
        const clientMessageId = body.clientMessageId;
        if (!clientMessageId) return problem(res, 422, 'client_message_id_required', 'clientMessageId obrigatório', 'Use UUID para idempotência');
        if (!body.body && !body.attachment && !body.poll) return problem(res, 422, 'empty_message', 'Mensagem vazia', 'Envie body ou attachment');

        const existingId = state.clientIds.get(clientMessageId);
        if (existingId) return sendJson(res, 200, state.messages.get(existingId)); // idempotente

        const seq = ++conv.lastSeq;
        const msg = {
          id: `m_${conv.id}_${seq}`,
          conversationId: conv.id,
          senderId: me.id,
          type: body.type || 'text',
          body: body.body || null,
          attachment: body.attachment || null,
          poll: body.poll
            ? {
                question: body.poll.question,
                options: (body.poll.options || []).map((o, i) => ({
                  id: o.id || `opt_${i + 1}`,
                  text: o.text,
                  votes: Number(o.votes || 0),
                })),
              }
            : null,
          seq,
          status: 'SENT',
          createdAt: now(),
          clientMessageId,
          replyToId: body.replyToId || null,
        };
        state.messages.set(msg.id, msg);
        state.clientIds.set(clientMessageId, msg.id);
        state.messagesByConv.get(conv.id).push(msg);
        conv.lastMessageAt = msg.createdAt;
        conv.lastMessagePreview = msg.body || `[${msg.type}]`;
        state.reads.set(`${me.id}:${conv.id}`, seq);

        broadcast('message.new', msg, {
          except: state.sockets.values().find((c) => c.userId === me.id) || null,
          only: (c) => conv.participantIds.includes(c.userId),
        });
        return sendJson(res, 201, msg);
      }

      // ---- recibo de leitura
      if (req.method === 'POST' && convMatch[2] === '/read') {
        const body = await readBody(req);
        const seq = Number(body.seq || conv.lastSeq);
        state.reads.set(`${me.id}:${conv.id}`, seq);
        broadcast('receipt.read', { conversationId: conv.id, userId: me.id, seq, readAt: now() }, {
          only: (c) => conv.participantIds.includes(c.userId) && c.userId !== me.id,
        });
        return sendJson(res, 200, { ok: true, seq });
      }

      if (req.method === 'POST' && convMatch[2] === '/typing') {
        const meUser = state.users.get(me.id);
        broadcast('typing', { conversationId: conv.id, userId: me.id, name: meUser.name, until: now() + 5000 }, {
          only: (c) => conv.participantIds.includes(c.userId) && c.userId !== me.id,
        });
        return sendJson(res, 200, { ok: true });
      }
    }

    // ---- sync
    if (req.method === 'GET' && url.pathname === '/v1/sync') {
      const cursor = Number(url.searchParams.get('cursor') || 0);
      const conversations = [...state.conversations.values()]
        .filter((c) => c.participantIds.includes(me.id))
        .map((c) => serializeConversation(c, me.id));
      const messages = [...state.messages.values()]
        .filter((m) => participantsOf(m.conversationId).includes(me.id) && m.createdAt > cursor);
      return sendJson(res, 200, {
        cursor: now(),
        conversations,
        messages,
      });
    }

    // ---- anexos
    if (req.method === 'POST' && url.pathname === '/v1/attachments') {
      const body = await readBody(req);
      const name = (body.name || 'file').replace(/[^\w.\-]/g, '_');
      const key = `uploads/${crypto.randomUUID()}-${name}`;
      const fileUrl = `${url.origin}/mock-upload/${key}`;
      const attachment = {
        key,
        kind: body.kind || 'file',
        name: body.name || name,
        mimeType: body.mimeType || 'application/octet-stream',
        size: Number(body.size || 0),
        url: fileUrl,
      };
      state.uploads.set(key, { ...attachment, bytes: null });
      return sendJson(res, 201, {
        ...attachment,
        uploadUrl: fileUrl,
        downloadUrl: fileUrl,
        method: 'PUT',
        expiresIn: 900,
      });
    }

    if (req.method === 'PUT' && url.pathname.startsWith('/mock-upload/')) {
      const key = decodeURIComponent(url.pathname.slice('/mock-upload/'.length));
      const chunks = [];
      for await (const chunk of req) chunks.push(chunk);
      const bytes = Buffer.concat(chunks);
      const current = state.uploads.get(key) || {
        key,
        kind: 'file',
        name: key.split('/').pop(),
        mimeType: 'application/octet-stream',
        size: bytes.length,
        url: `${url.origin}${url.pathname}`,
      };
      state.uploads.set(key, {
        ...current,
        bytes,
        size: bytes.length,
        mimeType: req.headers['content-type'] || current.mimeType,
      });
      return sendJson(res, 200, { ok: true, bytes: bytes.length, url: current.url });
    }

    if (req.method === 'GET' && url.pathname.startsWith('/mock-upload/')) {
      const key = decodeURIComponent(url.pathname.slice('/mock-upload/'.length));
      const item = state.uploads.get(key);
      if (!item || !item.bytes) {
        return problem(res, 404, 'attachment_not_found', 'Anexo não encontrado', key);
      }
      res.writeHead(200, {
        'content-type': item.mimeType || 'application/octet-stream',
        'content-length': item.bytes.length,
        'cache-control': 'no-store',
      });
      return res.end(item.bytes);
    }

    return problem(res, 404, 'not_found', 'Rota não encontrada', `${req.method} ${url.pathname}`);
  } catch (err) {
    if (err.message === 'invalid_json') return problem(res, 400, 'invalid_json', 'JSON inválido', 'Corpo não é JSON');
    console.error('[mock] erro', err);
    return problem(res, 500, 'internal_error', 'Erro interno', 'Veja o log do container');
  }
});

server.on('upgrade', (req, socket, head) => {
  const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
  if (url.pathname !== '/v1/ws') {
    socket.destroy();
    return;
  }
  const me = userFromRequest(req, url);
  if (!me) {
    socket.write('HTTP/1.1 401 Unauthorized\r\nConnection: close\r\n\r\n');
    socket.destroy();
    return;
  }
  const key = req.headers['sec-websocket-key'];
  if (!key || req.headers.upgrade?.toLowerCase() !== 'websocket') {
    socket.destroy();
    return;
  }
  socket.write(
    'HTTP/1.1 101 Switching Protocols\r\n' +
      'Upgrade: websocket\r\n' +
      'Connection: Upgrade\r\n' +
      `Sec-WebSocket-Accept: ${wsAccept(key)}\r\n\r\n`,
  );
  attachWebSocket(socket, me.id, head);
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`[mock] Kasiel API em http://0.0.0.0:${PORT}`);
  console.log(`[mock] WebSocket em ws://0.0.0.0:${PORT}/v1/ws?token=mock.u_lucas`);
  console.log('[mock] OTP fixo: 428310 (somente desenvolvimento)');
});

for (const signal of ['SIGINT', 'SIGTERM']) {
  process.on(signal, () => {
    for (const conn of state.sockets) closeConn(conn, 1001);
    server.close(() => process.exit(0));
  });
}
