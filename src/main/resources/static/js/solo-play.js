/* =========================================================================
   Solo game client. The server owns the game: it times each question,
   validates answers and only reveals the correct option after answering.
   ========================================================================= */
(function () {
    'use strict';
    const root = document.getElementById('soloGame');
    if (!root) return;

    const gameId = root.dataset.gameId;
    const total = parseInt(root.dataset.total, 10);
    const card = document.getElementById('questionCard');
    const feedback = document.getElementById('feedback');
    const timerEl = document.getElementById('timer');
    const timerText = document.getElementById('timerText');
    const timerBar = timerEl.querySelector('.bar');
    const CIRC = 2 * Math.PI * 32;
    const KEYS = ['A', 'B', 'C', 'D'];

    let current = null;
    let deadline = 0;
    let tick = null;
    let locked = false;

    timerBar.setAttribute('stroke-dasharray', CIRC.toFixed(1));

    async function loadQuestion() {
        try {
            current = await QV.api('/api/solo/' + encodeURIComponent(gameId) + '/question');
        } catch (e) {
            card.innerHTML = '<div class="qv-empty"><i class="bi bi-exclamation-circle"></i>' + QV.escapeHtml(e.message) +
                '<div class="mt-3"><a class="btn btn-qv" href="/solo">Back to solo setup</a></div></div>';
            return;
        }
        locked = false;
        feedback.textContent = '';
        feedback.className = 'qv-feedback';
        document.getElementById('qIndex').textContent = current.index + 1;
        document.getElementById('progressBar').style.width = (current.index / total * 100) + '%';

        card.innerHTML =
            '<span class="qv-badge neutral">Question ' + (current.index + 1) + '</span>' +
            '<h2 class="qv-question-text qv-fade">' + QV.escapeHtml(current.text) + '</h2>' +
            '<div class="qv-options">' + current.options.map((o, i) =>
                '<button class="qv-option qv-fade" data-option="' + o.id + '" style="animation-delay:' + (i * 60) + 'ms">' +
                '<span class="qv-key">' + KEYS[i] + '</span><span>' + QV.escapeHtml(o.text) + '</span></button>').join('') +
            '</div>';
        card.querySelectorAll('[data-option]').forEach(btn =>
            btn.addEventListener('click', () => submit(parseInt(btn.dataset.option, 10), btn)));
        startTimer(current.remainingMs, current.timeLimitSeconds * 1000);
    }

    function startTimer(remainingMs, limitMs) {
        clearInterval(tick);
        deadline = performance.now() + remainingMs;
        const update = () => {
            const left = Math.max(0, deadline - performance.now());
            const ratio = left / limitMs;
            timerText.textContent = Math.ceil(left / 1000);
            timerBar.setAttribute('stroke-dashoffset', (CIRC * (1 - ratio)).toFixed(1));
            timerEl.classList.toggle('warn', ratio <= 0.5 && ratio > 0.25);
            timerEl.classList.toggle('danger', ratio <= 0.25);
            if (left <= 0) {
                clearInterval(tick);
                submit(null, null); // time is up
            }
        };
        update();
        tick = setInterval(update, 100);
    }

    async function submit(optionId, button) {
        if (locked) return;
        locked = true;
        clearInterval(tick);
        const buttons = card.querySelectorAll('[data-option]');
        buttons.forEach(b => b.disabled = true);
        if (button) button.classList.add('selected');

        let result;
        try {
            result = await QV.api('/api/solo/' + encodeURIComponent(gameId) + '/answer', {method: 'POST', body: {optionId}});
        } catch (e) {
            QV.toast(QV.escapeHtml(e.message), 'error');
            locked = false;
            buttons.forEach(b => b.disabled = false);
            return;
        }

        buttons.forEach(b => {
            const id = parseInt(b.dataset.option, 10);
            if (id === result.correctOptionId) b.classList.add('correct');
            else if (id === result.selectedOptionId) b.classList.add('wrong');
            else b.classList.add('dim');
        });

        document.getElementById('score').textContent = result.totalScore.toLocaleString();
        document.getElementById('streak').textContent = result.streak;
        document.getElementById('progressBar').style.width = (result.answered / total * 100) + '%';

        if (result.correct) {
            feedback.className = 'qv-feedback good qv-pop';
            feedback.innerHTML = '<i class="bi bi-check-circle-fill"></i> Correct! +' + result.points +
                (result.streak > 1 ? ' <span class="qv-badge medium ms-2"><i class="bi bi-fire"></i> ' + result.streak + ' streak</span>' : '');
        } else {
            feedback.className = 'qv-feedback bad qv-pop';
            feedback.innerHTML = result.timedOut
                ? '<i class="bi bi-alarm"></i> Time\'s up!'
                : '<i class="bi bi-x-circle-fill"></i> Not quite.';
            card.classList.add('qv-shake');
            setTimeout(() => card.classList.remove('qv-shake'), 400);
        }

        setTimeout(() => {
            if (result.finished) {
                window.location.href = '/solo/result/' + result.sessionId;
            } else {
                loadQuestion();
            }
        }, 1700);
    }

    document.addEventListener('keydown', e => {
        if (locked || !current) return;
        const n = parseInt(e.key, 10);
        if (n >= 1 && n <= 4) {
            const btn = card.querySelectorAll('[data-option]')[n - 1];
            if (btn) submit(parseInt(btn.dataset.option, 10), btn);
        }
    });

    loadQuestion();
})();
