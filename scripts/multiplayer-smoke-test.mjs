// Headless multiplayer smoke test for QuizVerse.
// Logs in several demo users, creates a room over REST, joins it, plays a full
// game over STOMP/WebSocket and prints the event stream.
//   node scripts/multiplayer-smoke-test.mjs [baseUrl]
// Requires Node 22+ (global fetch + WebSocket) and the demo seed data.

const BASE = process.argv[2] || 'http://localhost:8080';
const WS_URL = BASE.replace(/^http/, 'ws') + '/ws';
const PLAYERS = ['alice', 'bob', 'charlie'];
const DROPOUT = 'charlie';            // disconnects after the 2nd question
const sleep = ms => new Promise(r => setTimeout(r, ms));
const log = (...a) => console.log(new Date().toISOString().slice(11, 23), ...a);

async function login(username) {
    const page = await fetch(BASE + '/login');
    let cookie = page.headers.get('set-cookie').split(';')[0];
    const csrf = (await page.text()).match(/name="_csrf" value="([^"]+)"/)[1];
    const res = await fetch(BASE + '/login', {
        method: 'POST', redirect: 'manual',
        headers: {'Content-Type': 'application/x-www-form-urlencoded', Cookie: cookie},
        body: new URLSearchParams({username, password: 'password123', _csrf: csrf})
    });
    if (!String(res.headers.get('location')).endsWith('/dashboard')) throw new Error('login failed for ' + username);
    cookie = res.headers.get('set-cookie').split(';')[0];
    const dash = await (await fetch(BASE + '/dashboard', {headers: {Cookie: cookie}})).text();
    const token = dash.match(/name="_csrf" content="([^"]+)"/)[1];
    return {username, cookie, token};
}

async function api(user, path, body) {
    const res = await fetch(BASE + path, {
        method: body ? 'POST' : 'GET',
        headers: {Cookie: user.cookie, 'X-CSRF-TOKEN': user.token, 'Content-Type': 'application/json'},
        body: body ? JSON.stringify(body) : undefined
    });
    const json = await res.json();
    if (!res.ok) throw new Error(path + ' -> ' + res.status + ' ' + JSON.stringify(json));
    return json;
}

function frame(command, headers, body = '') {
    return command + '\n' + Object.entries(headers).map(([k, v]) => k + ':' + v).join('\n') + '\n\n' + body + '\0';
}

function connectStomp(user, code, onEvent) {
    return new Promise((resolve, reject) => {
        const ws = new WebSocket(WS_URL, {headers: {Cookie: user.cookie}});
        const client = {
            ws,
            send: (action, body) => ws.send(frame('SEND', {destination: `/app/room/${code}/${action}`, 'content-type': 'application/json'}, JSON.stringify(body || {})))
        };
        ws.onopen = () => ws.send(frame('CONNECT', {'accept-version': '1.2', host: 'localhost', 'heart-beat': '0,0'}));
        ws.onerror = e => reject(e);
        ws.onmessage = msg => {
            for (const raw of String(msg.data).split('\0')) {
                if (!raw.trim()) continue;
                const [head, ...rest] = raw.split('\n\n');
                const command = head.split('\n')[0];
                if (command === 'CONNECTED') {
                    ws.send(frame('SUBSCRIBE', {id: 'room', destination: '/topic/room/' + code}));
                    ws.send(frame('SUBSCRIBE', {id: 'state', destination: '/user/queue/room-state'}));
                    ws.send(frame('SUBSCRIBE', {id: 'err', destination: '/user/queue/errors'}));
                    ws.send(frame('SUBSCRIBE', {id: 'notif', destination: '/user/queue/notifications'}));
                    setTimeout(() => { client.send('connect'); resolve(client); }, 100);
                } else if (command === 'MESSAGE') {
                    const dest = head.match(/destination:(.*)/)[1];
                    onEvent(dest, JSON.parse(rest.join('\n\n')));
                } else if (command === 'ERROR') {
                    log(user.username, 'STOMP ERROR', raw);
                }
            }
        };
    });
}

const users = await Promise.all(PLAYERS.map(login));
const [host, ...guests] = users;
log('logged in:', users.map(u => u.username).join(', '));

const room = await api(host, '/api/rooms', {category: 'TECHNOLOGY', difficulty: 'MEDIUM', questionCount: 5, maxPlayers: 4});
log('room created', room.code, room.topic);
for (const g of guests) log('join', g.username, (await api(g, `/api/rooms/${room.code}/join`, {})).playerCount, 'players');

let gameOver = null;
const clients = {};
const questionsSeen = new Set();
for (const user of users) {
    clients[user.username] = await connectStomp(user, room.code, (dest, msg) => {
        if (dest.includes('errors')) return log(user.username, 'ERROR', msg.error);
        if (dest.includes('notifications')) return log(user.username, 'ACHIEVEMENT', msg.name);
        if (dest.includes('room-state')) return log(user.username, 'state', msg.phase, msg.players.map(p => p.username + (p.connected ? '' : '(off)')).join(','));
        const p = msg.payload;
        if (user === host) { // print room broadcasts once
            switch (msg.type) {
                case 'QUESTION_STARTED': log('Q' + (p.index + 1), p.text, '| correct flag present?', JSON.stringify(p).includes('correct')); break;
                case 'QUESTION_ENDED': log('  ended -> correct', p.correctText, '|', p.results.map(r => `${r.username}:${r.correct ? '+' + r.points : 'x'}`).join(' ')); break;
                case 'GAME_OVER': log('GAME OVER', p.reason || '', p.standings.map(s => `#${s.placement} ${s.username} ${s.score}${s.winner ? ' WIN' : ''}`).join(' | ')); break;
                default: log('event', msg.type, p.message || '');
            }
        }
        if (msg.type === 'QUESTION_STARTED' && !(user.username === DROPOUT && p.index >= 2)) {
            questionsSeen.add(p.index);
            const option = p.options[Math.floor(Math.random() * p.options.length)];
            setTimeout(() => clients[user.username].send('answer', {optionId: option.id}), 300 + Math.random() * 1500);
        }
        if (msg.type === 'QUESTION_ENDED' && user.username === DROPOUT && p.index === 1) {
            log(DROPOUT, 'closes the browser tab');
            clients[DROPOUT].ws.close();
        }
        if (msg.type === 'GAME_OVER' && user === host) gameOver = p;
    });
}

await sleep(500);
log('guest tries to start ->');
clients.bob.send('start');
await sleep(300);
log('host starts');
clients.alice.send('start');

for (let i = 0; i < 120 && !gameOver; i++) await sleep(500);
await sleep(1500); // let async persistence + achievements finish
log(gameOver ? 'OK: game finished, ' + questionsSeen.size + ' questions played' : 'FAIL: no GAME_OVER');
log('leaderboard top:', (await api(host, '/api/leaderboard?limit=3', undefined)).map(e => e.username + ' ' + e.totalScore).join(', '));
for (const c of Object.values(clients)) try { c.ws.close(); } catch { }
process.exit(gameOver ? 0 : 1);
