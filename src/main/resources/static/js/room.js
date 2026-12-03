/* =========================================================================
   Multiplayer room client (STOMP over WebSocket)

   Subscriptions
     /topic/room/{code}        – events broadcast to everybody in the room
     /user/queue/room-state    – full state for this player (on (re)connect)
     /user/queue/errors        – errors caused by this player's actions
   Sends
     /app/room/{code}/connect | start | answer | leave
   ========================================================================= */
(function () {
    'use strict';
    const root = document.getElementById('room');
    if (!root) return;

    const code = root.dataset.code;
    const me = root.dataset.me;
    const esc = QV.escapeHtml;
    const KEYS = ['A', 'B', 'C', 'D'];
    const CIRC = 2 * Math.PI * 32;

    const views = ['lobbyView', 'countdownView', 'gameView', 'overView', 'closedView'];
    const $ = id => document.getElementById(id);

    let client = null;
    let state = null;            // last RoomState
    let question = null;         // current QuestionView
    let myAnswer = null;
    let timer = null;
    let countdownTimer = null;
    let leaving = false;

    $('timer').querySelector('.bar').setAttribute('stroke-dasharray', CIRC.toFixed(1));

    function show(view) {
        views.forEach(v => $(v).style.display = v === view ? '' : 'none');
    }

    function feed(message, icon = 'bi-dot') {
        if (!message) return;
        const el = document.createElement('div');
        el.innerHTML = '<i class="bi ' + icon + ' me-1"></i>' + esc(message);
        $('feed').prepend(el);
    }

    function avatar(p, cls = 'sm') {
        return '<span class="qv-avatar ' + cls + (p.connected === false ? ' offline' : '') + '" style="--c:' + esc(p.avatarColor) + '">' +
            esc(p.initials || (p.displayName || p.username).slice(0, 2).toUpperCase()) + '</span>';
    }

    function send(action, body) {
        if (!client || !client.connected) {
            QV.toast('Not connected to the game server yet', 'error');
            return;
        }
        client.publish({destination: '/app/room/' + code + '/' + action, body: JSON.stringify(body || {})});
    }

    // ------------------------------------------------------------------ rendering
    function renderLobby(s) {
        const connected = s.players.filter(p => p.connected).length;
        $('playerCount').textContent = s.players.length + '/' + s.maxPlayers;
        let html = s.players.map(p =>
            '<div class="qv-player-tile">' + avatar(p) +
            '<div class="min-w-0"><div class="name text-truncate">' + esc(p.displayName) +
            (p.host ? ' <i class="bi bi-star-fill qv-crown" title="Host"></i>' : '') + '</div>' +
            '<div class="sub">' + (p.connected ? (p.username === me ? 'You' : 'Ready') : 'Connecting...') + '</div></div></div>').join('');
        for (let i = s.players.length; i < s.maxPlayers; i++) {
            html += '<div class="qv-player-tile empty"><i class="bi bi-person-plus me-2"></i>Open slot</div>';
        }
        $('lobbyPlayers').innerHTML = html;

        const isHost = s.hostUsername === me;
        $('startBtn').style.display = isHost ? '' : 'none';
        $('waitHost').style.display = isHost ? 'none' : '';
        $('startBtn').disabled = connected < 2;
        $('lobbyHint').textContent = connected < 2 ? 'Need at least 2 players to start' : connected + ' players ready';
    }

    function renderBoard(players) {
        const sorted = [...players].sort((a, b) => b.score - a.score || b.correct - a.correct);
        $('liveBoard').innerHTML = sorted.map((p, i) =>
            '<li class="qv-list-item' + (p.username === me ? ' fw-semibold' : '') + '">' +
            '<span class="qv-rank r' + (i + 1) + '">' + (i + 1) + '</span>' + avatar(p) +
            '<span class="flex-grow-1 text-truncate">' + esc(p.displayName) + (p.host ? ' <i class="bi bi-star-fill qv-crown small"></i>' : '') + '</span>' +
            (p.answered ? '<i class="bi bi-check-circle-fill qv-answered-mark" title="Answered"></i>' : '') +
            (p.streak > 1 ? '<span class="qv-badge medium"><i class="bi bi-fire"></i>' + p.streak + '</span>' : '') +
            '<strong>' + p.score.toLocaleString() + '</strong></li>').join('') ||
            '<div class="qv-empty py-2">No players</div>';
        const mine = players.find(p => p.username === me);
        if (mine) $('myScore').textContent = mine.score.toLocaleString();
    }

    function applyState(s, announce) {
        state = s;
        renderBoard(s.players);
        if (announce && s.message) feed(s.message, 'bi-person');
        switch (s.phase) {
            case 'WAITING':
                renderLobby(s);
                show('lobbyView');
                break;
            case 'COUNTDOWN':
                show('countdownView');
                break;
            case 'QUESTION':
                if (s.currentQuestion) renderQuestion(s.currentQuestion);
                break;
            case 'REVIEW':
                show('gameView');
                $('feedback').className = 'qv-feedback';
                $('feedback').textContent = 'Waiting for the next question...';
                break;
            case 'FINISHED':
                if ($('overView').style.display === 'none') {
                    show('overView');
                    $('winnerTitle').textContent = 'Game finished';
                }
                break;
            case 'CLOSED':
                show('closedView');
                break;
        }
    }

    function startCountdown(seconds, info) {
        show('countdownView');
        $('countdownInfo').textContent = info || '';
        let n = seconds;
        const draw = () => {
            const el = $('countdownNumber');
            el.textContent = n > 0 ? n : 'GO!';
            el.style.animation = 'none';
            void el.offsetWidth;
            el.style.animation = '';
        };
        clearInterval(countdownTimer);
        draw();
        countdownTimer = setInterval(() => { n--; draw(); if (n <= 0) clearInterval(countdownTimer); }, 1000);
    }

    function renderQuestion(q) {
        clearInterval(countdownTimer);
        question = q;
        myAnswer = null;
        show('gameView');
        $('qIndex').textContent = q.index + 1;
        $('qTotal').textContent = q.total;
        $('progressBar').style.width = (q.index / q.total * 100) + '%';
        $('questionText').textContent = q.text;
        $('questionText').classList.remove('qv-fade'); void $('questionText').offsetWidth; $('questionText').classList.add('qv-fade');
        $('feedback').className = 'qv-feedback';
        $('feedback').textContent = '';
        $('answeredInfo').textContent = '';
        $('options').innerHTML = q.options.map((o, i) =>
            '<button class="qv-option qv-fade" data-option="' + o.id + '" style="animation-delay:' + (i * 60) + 'ms">' +
            '<span class="qv-key">' + KEYS[i] + '</span><span>' + esc(o.text) + '</span><span class="qv-option-tag"></span></button>').join('');
        $('options').querySelectorAll('[data-option]').forEach(btn => btn.addEventListener('click', () => answer(btn)));
        startTimer(q.remainingMs, q.timeLimitSeconds * 1000);
    }

    function startTimer(remainingMs, limitMs) {
        clearInterval(timer);
        const timerEl = $('timer');
        const bar = timerEl.querySelector('.bar');
        const deadline = performance.now() + remainingMs;  // relative time: immune to clock differences between computers
        const update = () => {
            const left = Math.max(0, deadline - performance.now());
            const ratio = left / limitMs;
            $('timerText').textContent = Math.ceil(left / 1000);
            bar.setAttribute('stroke-dashoffset', (CIRC * (1 - ratio)).toFixed(1));
            timerEl.classList.toggle('warn', ratio <= .5 && ratio > .25);
            timerEl.classList.toggle('danger', ratio <= .25);
            if (left <= 0) {
                clearInterval(timer);
                lockOptions();
                if (!myAnswer) $('feedback').innerHTML = '<span class="qv-muted"><i class="bi bi-alarm me-1"></i>Time\'s up! Waiting for results...</span>';
            }
        };
        update();
        timer = setInterval(update, 100);
    }

    function lockOptions() {
        $('options').querySelectorAll('[data-option]').forEach(b => b.disabled = true);
    }

    function answer(btn) {
        if (myAnswer || !question) return;
        myAnswer = parseInt(btn.dataset.option, 10);
        btn.classList.add('selected');
        lockOptions();
        $('feedback').innerHTML = '<span class="qv-muted"><i class="bi bi-send-check me-1"></i>Answer locked in! Waiting for other players...</span>';
        send('answer', {optionId: myAnswer});
    }

    function showResult(r) {
        clearInterval(timer);
        lockOptions();
        $('timerText').textContent = '0';
        $('progressBar').style.width = ((r.index + 1) / r.total * 100) + '%';
        const pickers = {};
        r.results.forEach(x => { if (x.selectedOptionId) (pickers[x.selectedOptionId] = pickers[x.selectedOptionId] || []).push(x.displayName); });
        $('options').querySelectorAll('[data-option]').forEach(b => {
            const id = parseInt(b.dataset.option, 10);
            b.classList.remove('selected');
            if (id === r.correctOptionId) b.classList.add('correct');
            else if (id === myAnswer) b.classList.add('wrong');
            else b.classList.add('dim');
            const names = pickers[id] || [];
            b.querySelector('.qv-option-tag').textContent = names.length ? names.length + ' ✓' : '';
            b.querySelector('.qv-option-tag').title = names.join(', ');
        });
        const mine = r.results.find(x => x.username === me);
        if (mine && mine.correct) {
            $('feedback').className = 'qv-feedback good qv-pop';
            $('feedback').innerHTML = '<i class="bi bi-check-circle-fill"></i> Correct! +' + mine.points;
        } else {
            $('feedback').className = 'qv-feedback bad qv-pop';
            $('feedback').innerHTML = mine && mine.selectedOptionId
                ? '<i class="bi bi-x-circle-fill"></i> Wrong – the answer was ' + esc(r.correctText)
                : '<i class="bi bi-alarm"></i> No answer – it was ' + esc(r.correctText);
        }
        const correctNames = r.results.filter(x => x.correct).map(x => x.displayName);
        feed('Q' + (r.index + 1) + ': ' + (correctNames.length ? correctNames.join(', ') + ' got it right' : 'nobody got it right'), 'bi-check2-square');
        renderBoard(r.leaderboard);
        if (r.index + 1 < r.total) {
            setTimeout(() => {
                if (state && state.phase !== 'FINISHED') $('feedback').innerHTML += ' <span class="qv-muted small ms-2">Next question soon...</span>';
            }, 600);
        }
    }

    function showGameOver(g) {
        clearInterval(timer);
        show('overView');
        const winners = g.standings.filter(s => s.winner);
        $('winnerTitle').innerHTML = winners.length
            ? '<i class="bi bi-trophy-fill" style="color:#fcd34d"></i> ' + esc(winners.map(w => w.displayName).join(' & ')) + (winners.length > 1 ? ' win!' : ' wins!')
            : 'No winner this time';
        $('overReason').textContent = g.reason || '';
        const top = g.standings.slice(0, 3);
        const order = [1, 0, 2].filter(i => top[i]);
        $('podium').innerHTML = order.map(i => {
            const s = top[i];
            return '<div class="qv-podium-col p' + s.placement + '">' + avatar(s, 'lg') +
                '<div class="fw-semibold mt-2 text-truncate">' + esc(s.displayName) + '</div>' +
                '<div class="small qv-muted">' + s.score.toLocaleString() + ' pts</div>' +
                '<div class="qv-podium-block">' + s.placement + '</div></div>';
        }).join('');
        $('finalList').innerHTML = g.standings.map(s =>
            '<li class="qv-list-item"><span class="qv-rank r' + s.placement + '">' + s.placement + '</span>' + avatar(s) +
            '<span class="flex-grow-1">' + esc(s.displayName) + (s.username === me ? ' <span class="qv-badge">You</span>' : '') + '</span>' +
            '<span class="small qv-muted">' + s.correct + '/' + s.total + ' correct</span><strong>' + s.score.toLocaleString() + '</strong></li>').join('');
        const mine = g.standings.find(s => s.username === me);
        if (mine && mine.winner) QV.toast('<strong>Victory!</strong> You won the match.', 'success', 'bi-trophy-fill');
        feed('Game over' + (winners.length ? ' – winner: ' + winners.map(w => w.displayName).join(', ') : ''), 'bi-flag-fill');
        if (state) state.phase = 'FINISHED';
    }

    // ------------------------------------------------------------------ events
    function onRoomEvent(frame) {
        const event = JSON.parse(frame.body);
        const p = event.payload;
        switch (event.type) {
            case 'PLAYER_JOINED':
            case 'PLAYER_LEFT':
                applyState(p, true);
                break;
            case 'HOST_CHANGED':
                feed(p.host + ' is now the host', 'bi-star');
                if (p.host === me) QV.toast('You are now the host', 'info', 'bi-star-fill');
                break;
            case 'GAME_STARTING':
                state = p.state;
                renderBoard(p.state.players);
                startCountdown(p.countdown, p.totalQuestions + ' questions · ' + p.state.difficulty);
                feed('Game starting!', 'bi-rocket-takeoff');
                break;
            case 'QUESTION_STARTED':
                if (state) { state.phase = 'QUESTION'; state.players.forEach(x => x.answered = false); renderBoard(state.players); }
                renderQuestion(p);
                break;
            case 'PLAYER_ANSWERED':
                $('answeredInfo').textContent = p.answered + '/' + p.players + ' answered';
                if (state) {
                    const pl = state.players.find(x => x.username === p.username);
                    if (pl) { pl.answered = true; renderBoard(state.players); }
                }
                break;
            case 'QUESTION_ENDED':
                if (state) { state.phase = 'REVIEW'; state.players = p.leaderboard; }
                showResult(p);
                break;
            case 'GAME_OVER':
                showGameOver(p);
                break;
            case 'ROOM_CLOSED':
                $('closedReason').textContent = p.reason || '';
                show('closedView');
                break;
        }
    }

    QV.onConnect(c => {
        client = c;
        $('connectionBanner').style.display = 'none';
        c.subscribe('/topic/room/' + code, onRoomEvent);
        c.subscribe('/user/queue/room-state', frame => applyState(JSON.parse(frame.body), false));
        c.subscribe('/user/queue/errors', frame => QV.toast(esc(JSON.parse(frame.body).error), 'error'));
        send('connect');
    });
    QV.startWs();

    setInterval(() => {
        const banner = $('connectionBanner');
        if (client && !client.connected && !leaving) {
            banner.style.display = '';
            banner.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Connection lost – reconnecting...';
        }
    }, 2000);

    // ------------------------------------------------------------------ buttons
    $('startBtn').addEventListener('click', () => send('start'));
    document.querySelectorAll('[data-leave]').forEach(b => b.addEventListener('click', () => {
        leaving = true;
        send('leave');
        setTimeout(() => window.location.href = '/multiplayer', 150);
    }));
    $('copyCode').addEventListener('click', () => navigator.clipboard?.writeText(code).then(() => QV.toast('Room code copied', 'success')));
    $('copyLink').addEventListener('click', () => navigator.clipboard?.writeText(location.origin + '/multiplayer/room/' + code)
        .then(() => QV.toast('Invite link copied', 'success')));
    document.addEventListener('keydown', e => {
        const n = parseInt(e.key, 10);
        if (n >= 1 && n <= 4 && $('gameView').style.display !== 'none') {
            const btn = $('options').querySelectorAll('[data-option]')[n - 1];
            if (btn && !btn.disabled) answer(btn);
        }
    });
})();
