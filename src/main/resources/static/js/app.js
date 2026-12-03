/* =========================================================================
   QuizVerse – shared client helpers
   - CSRF-aware fetch wrapper for the REST API
   - Toast notifications
   - One shared STOMP/WebSocket connection per page (used for live
     notifications and by the multiplayer room)
   ========================================================================= */
(function () {
    'use strict';

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    /** fetch() wrapper: JSON in/out, CSRF header, readable errors. */
    async function api(url, options = {}) {
        const headers = Object.assign({'Accept': 'application/json'}, options.headers || {});
        if (options.body !== undefined && typeof options.body !== 'string') {
            headers['Content-Type'] = 'application/json';
            options.body = JSON.stringify(options.body);
        }
        if (csrfToken && csrfHeader) headers[csrfHeader] = csrfToken;
        const response = await fetch(url, Object.assign({credentials: 'same-origin'}, options, {headers}));
        let data = null;
        const text = await response.text();
        if (text) {
            try { data = JSON.parse(text); } catch (e) { data = {error: text}; }
        }
        if (response.status === 401) {
            window.location.href = '/login';
            throw new Error('Session expired');
        }
        if (!response.ok) throw new Error((data && data.error) || ('Request failed (' + response.status + ')'));
        return data;
    }

    function escapeHtml(value) {
        return String(value ?? '').replace(/[&<>"']/g, c => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        }[c]));
    }

    function toast(message, type = 'info', icon) {
        const container = document.getElementById('qvToasts');
        if (!container) return;
        const icons = {success: 'bi-check-circle-fill', error: 'bi-exclamation-octagon-fill', info: 'bi-info-circle-fill'};
        const el = document.createElement('div');
        el.className = 'qv-toast ' + type;
        el.innerHTML = '<i class="bi ' + (icon || icons[type] || icons.info) + '"></i><div>' + message + '</div>';
        container.appendChild(el);
        setTimeout(() => { el.classList.add('hide'); setTimeout(() => el.remove(), 350); }, 4200);
    }

    // ------------------------------------------------------------ WebSocket (STOMP)
    const connectCallbacks = [];
    let stompClient = null;

    function ws() {
        if (stompClient || typeof StompJs === 'undefined') return stompClient;
        const protocol = location.protocol === 'https:' ? 'wss://' : 'ws://';
        stompClient = new StompJs.Client({
            brokerURL: protocol + location.host + '/ws',
            reconnectDelay: 2500,
            heartbeatIncoming: 10000,
            heartbeatOutgoing: 10000
        });
        stompClient.onConnect = () => connectCallbacks.forEach(cb => { try { cb(stompClient); } catch (e) { console.error(e); } });
        stompClient.onStompError = frame => console.warn('STOMP error', frame.headers['message']);
        return stompClient;
    }

    /** Registers a callback that runs on every (re)connect – subscriptions must be renewed after reconnects. */
    function onConnect(callback) {
        connectCallbacks.push(callback);
        const client = ws();
        if (client && client.connected) callback(client);
    }

    function startWs() {
        const client = ws();
        if (client && !client.active) client.activate();
    }

    // live achievement notifications for logged-in users
    if (document.body.dataset.user) {
        onConnect(client => {
            client.subscribe('/user/queue/notifications', frame => {
                const n = JSON.parse(frame.body);
                toast('<strong>Achievement unlocked!</strong><br>' + escapeHtml(n.name) + ' – ' + escapeHtml(n.description),
                    'success', 'bi ' + n.icon);
                const count = document.getElementById('qvBellCount');
                if (count) count.textContent = String((parseInt(count.textContent, 10) || 0) + 1);
                else {
                    const bell = document.getElementById('qvBell');
                    if (bell) bell.insertAdjacentHTML('beforeend', '<span class="qv-dot" id="qvBellCount">1</span>');
                }
                document.getElementById('qvNotifEmpty')?.remove();
                document.getElementById('qvNotifList')?.insertAdjacentHTML('afterbegin',
                    '<div class="dropdown-item d-flex gap-2 align-items-center"><span class="qv-stat-icon" style="width:34px;height:34px;font-size:15px"><i class="bi ' +
                    escapeHtml(n.icon) + '"></i></span><span><span class="fw-semibold d-block">' + escapeHtml(n.name) +
                    '</span><span class="small qv-muted">just now</span></span></div>');
            });
        });
        startWs();
    }

    // ------------------------------------------------------------ mobile sidebar
    const sidebar = document.getElementById('qvSidebar');
    const backdrop = document.querySelector('[data-qv-backdrop]');
    document.querySelectorAll('[data-qv-menu]').forEach(btn => btn.addEventListener('click', () => {
        sidebar?.classList.add('open');
        backdrop?.classList.add('open');
    }));
    backdrop?.addEventListener('click', () => {
        sidebar?.classList.remove('open');
        backdrop.classList.remove('open');
    });

    // ------------------------------------------------------------ confirm dialogs for destructive forms
    document.querySelectorAll('form[data-confirm]').forEach(form => form.addEventListener('submit', e => {
        if (!confirm(form.dataset.confirm)) e.preventDefault();
    }));

    // ------------------------------------------------------------ live room lists (dashboard / lobby)
    const liveList = document.querySelector('[data-live-rooms]');
    if (liveList) {
        const render = rooms => {
            if (!rooms.length) {
                liveList.innerHTML = '<div class="qv-empty"><i class="bi bi-broadcast"></i>No live rooms right now.<br>Create one and invite friends!</div>';
                return;
            }
            liveList.innerHTML = rooms.map(r => {
                const waiting = r.phase === 'WAITING';
                const full = r.playerCount >= r.maxPlayers;
                return '<div class="qv-list-item">' +
                    '<div class="qv-stat-icon" style="width:40px;height:40px;font-size:17px"><i class="bi bi-door-open"></i></div>' +
                    '<div class="flex-grow-1 min-w-0"><div class="fw-semibold text-truncate">' + escapeHtml(r.topic) + '</div>' +
                    '<div class="small qv-muted">Host ' + escapeHtml(r.hostDisplayName) + ' · ' + escapeHtml(r.difficulty) +
                    ' · <span class="font-monospace">' + escapeHtml(r.code) + '</span></div></div>' +
                    '<span class="qv-badge ' + (waiting ? 'live' : 'neutral') + '">' + (waiting ? r.playerCount + '/' + r.maxPlayers : 'Playing') + '</span>' +
                    (waiting && !full ? '<a class="btn btn-outline-qv btn-sm" href="/multiplayer/room/' + encodeURIComponent(r.code) + '">Join</a>' : '') +
                    '</div>';
            }).join('');
        };
        const refresh = () => api('/api/rooms').then(render).catch(() => {});
        setInterval(refresh, 5000);
    }

    window.QV = {api, toast, escapeHtml, onConnect, startWs};
})();
