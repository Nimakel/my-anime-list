// Shows /appearance as a panel over the current page and applies new colours without a reload.
// Without this script the same page and its buttons work as usual.
(() => {
    const REOPEN = 'reopen-appearance';
    let panel;

    const content = () => document.getElementById('appearance');

    function show(page) {
        const fresh = page.getElementById('appearance');
        const scroll = content().querySelector('.swatches')?.scrollTop;
        const sizeBefore = content().querySelector('[name=size]')?.value;
        const focused = document.activeElement;
        const name = content().contains(focused) && focused.name;
        const value = focused?.value;
        content().replaceWith(document.adoptNode(fresh));
        if (sizeBefore === content().querySelector('[name=size]')?.value) {
            content().querySelector('.swatches').scrollTop = scroll;
        } else {
            showChosen();
        }
        if (name) {
            [...content().querySelectorAll(`[name="${name}"]`)]
                .find(button => button.value === value)?.focus({preventScroll: true});
        }
        applyColours(page);
        prepare();
    }

    function applyColours(page) {
        document.getElementById('colours').href = page.getElementById('colours').href;
        const old = document.querySelector('.theme');
        const focused = old.contains(document.activeElement);
        const fresh = document.adoptNode(page.querySelector('.theme'));
        old.replaceWith(fresh);
        if (focused) {
            fresh.querySelector('button').focus();
        }
    }

    function prepare() {
        content().querySelector('[data-random]')?.removeAttribute('hidden');
    }

    function showChosen() {
        const list = content().querySelector('.swatches');
        const chosen = list?.querySelector('[aria-pressed=true]');
        if (chosen) {
            list.scrollTop = chosen.offsetTop - list.offsetTop - list.clientHeight / 2;
        }
    }

    async function load(url, options) {
        const response = await fetch(url, options);
        const page = new DOMParser().parseFromString(await response.text(), 'text/html');
        if (!response.ok || !page.getElementById('appearance')) {
            throw new Error('No appearance page');
        }
        return page;
    }

    async function open(url) {
        const page = await load(url);
        if (!panel) {
            panel = document.createElement('dialog');
            panel.className = 'panel';
            panel.setAttribute('aria-label', 'Внешний вид');
            panel.innerHTML = '<form method="dialog"><button class="close" aria-label="Закрыть">×</button></form>'
                + '<div id="appearance"></div>';
            panel.addEventListener('click', event => event.target === panel && panel.close());
            document.body.append(panel);
        }
        panel.showModal();
        show(page);
        showChosen();
    }

    document.addEventListener('click', event => {
        if (event.ctrlKey || event.metaKey || event.shiftKey) {
            return;
        }
        const opener = event.target.closest('[data-appearance]');
        const link = event.target.closest('#appearance nav a');
        if (event.target.closest('[data-random]')) {
            const others = content().querySelectorAll('.swatches [aria-pressed=false]');
            others[Math.floor(Math.random() * others.length)].click();
            showChosen();
        } else if (opener && !content()?.closest('main')) {
            event.preventDefault();
            open(opener.href).catch(() => location.assign(opener.href));
        } else if (link) {
            event.preventDefault();
            load(link.href).then(show).catch(() => location.assign(link.href));
        }
    });

    document.addEventListener('submit', event => {
        const form = event.target;
        const button = event.submitter;
        const quick = form.matches('.theme');
        if (!quick && !form.closest('#appearance') || !button) {
            return;
        }
        event.preventDefault();
        const data = new URLSearchParams(new FormData(form, button));
        data.delete('back');
        load(form.action, {method: 'POST', body: data})
            .then(page => {
                if (quick && !content()) {
                    applyColours(page);
                    return;
                }
                // Another look has other page markup, so the page is needed again.
                if (button.name === 'look') {
                    sessionStorage.setItem(REOPEN, panel?.open ? 'yes' : '');
                    location.reload();
                } else {
                    show(page);
                }
            })
            .catch(() => {
                if (!content()) {
                    form.submit();
                    return;
                }
                const problem = document.createElement('p');
                problem.className = 'bad';
                problem.setAttribute('role', 'alert');
                problem.textContent = 'Не получилось сохранить. Обновите страницу и попробуйте ещё раз.';
                content().querySelector('[role=alert]')?.remove();
                content().prepend(problem);
            });
    });

    if (content()) {
        prepare();
        showChosen();
    }
    if (sessionStorage.getItem(REOPEN)) {
        sessionStorage.removeItem(REOPEN);
        const opener = document.querySelector('[data-appearance]');
        if (opener) {
            open(opener.href).catch(() => {});
        }
    }
})();
