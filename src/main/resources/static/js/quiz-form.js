/* Quiz editor: add / remove question blocks and keep Spring's indexed field names (questions[i].x) in order. */
(function () {
    'use strict';
    const container = document.getElementById('questions');
    const addBtn = document.getElementById('addQuestion');
    if (!container || !addBtn) return;
    const MAX = 50;

    function reindex() {
        const blocks = container.querySelectorAll('[data-question]');
        blocks.forEach((block, index) => {
            block.querySelector('[data-number]').textContent = index + 1;
            block.querySelectorAll('[name], [id], label[for]').forEach(el => {
                ['name', 'id', 'for'].forEach(attr => {
                    const value = el.getAttribute(attr);
                    if (!value) return;
                    el.setAttribute(attr, value
                        .replace(/questions\[\d+]/g, 'questions[' + index + ']')
                        .replace(/questions\d+/g, 'questions' + index));
                });
            });
            block.querySelector('[data-remove]').disabled = blocks.length === 1;
        });
        document.getElementById('questionCounter').textContent = blocks.length;
        addBtn.disabled = blocks.length >= MAX;
    }

    addBtn.addEventListener('click', () => {
        const blocks = container.querySelectorAll('[data-question]');
        const clone = blocks[blocks.length - 1].cloneNode(true);
        clone.querySelectorAll('textarea, input.form-control').forEach(el => { el.value = ''; el.classList.remove('is-invalid'); });
        clone.querySelectorAll('.invalid-feedback, .qv-error').forEach(el => el.remove());
        clone.querySelectorAll('input[type=radio]').forEach((r, i) => r.checked = i === 0);
        container.appendChild(clone);
        reindex();
        clone.scrollIntoView({behavior: 'smooth', block: 'center'});
        clone.querySelector('textarea').focus();
    });

    container.addEventListener('click', e => {
        const btn = e.target.closest('[data-remove]');
        if (!btn) return;
        if (container.querySelectorAll('[data-question]').length <= 1) return;
        btn.closest('[data-question]').remove();
        reindex();
    });

    reindex();
})();
