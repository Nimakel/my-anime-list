// Picks existing people, heroes, studios or titles by name. New ones are created on their own page.
document.querySelectorAll('.picker').forEach(picker => {
    const {name, url, single, keep, exclusive} = picker.dataset;
    const input = picker.querySelector('input[type=search]');
    const chips = picker.querySelector('.chips');
    const found = picker.querySelector('.found');
    const status = picker.querySelector('[role=status]');
    let timer;
    let latest = 0;

    const button = (text, onClick) => {
        const result = document.createElement('button');
        result.type = 'button';
        result.textContent = text;
        result.addEventListener('click', onClick);
        return result;
    };

    const row = (list, ...children) => {
        const item = document.createElement('li');
        item.append(...children);
        list.append(item);
    };

    const clear = () => {
        latest++;
        clearTimeout(timer);
        input.value = '';
        input.setCustomValidity('');
        found.replaceChildren();
        status.textContent = '';
    };

    const add = option => {
        const chosen = [...chips.querySelectorAll('input')].some(i => i.value === String(option.id));
        if (!chosen) {
            if (exclusive !== undefined) {
                // The new role replaces the one from another list.
                document.querySelectorAll('.picker[data-exclusive] .chips input').forEach(i =>
                    i.value === String(option.id) && i.closest('li').remove());
            }
            const label = document.createElement('span');
            label.textContent = option.name;
            const id = Object.assign(document.createElement('input'),
                {type: 'hidden', name, value: option.id});
            const remove = button('×', () => {});
            remove.dataset.remove = '';
            remove.setAttribute('aria-label', `Убрать: ${option.name}`);
            row(chips, label, id, remove);
        }
    };

    // An option with items is a whole series.
    const choose = option => {
        if (single !== undefined) {
            chips.replaceChildren();
        }
        (option.items ?? [option]).forEach(add);
        if (keep === undefined) {
            clear();
        } else {
            // Several titles are often chosen from one search.
            input.setCustomValidity('');
        }
        status.textContent = `Выбрано: ${option.name}`;
        input.focus();
    };

    const search = async () => {
        const query = input.value.trim();
        const request = ++latest;
        if (!query) {
            clear();
            return;
        }
        let options;
        try {
            const response = await fetch(`${url}/search?q=${encodeURIComponent(query)}`);
            if (!response.ok || response.redirected) {
                throw new Error(response.status);
            }
            options = await response.json();
        } catch {
            if (request === latest) {
                found.replaceChildren();
                status.textContent = 'Поиск не сработал. Проверьте соединение и попробуйте ещё раз.';
            }
            return;
        }
        if (request !== latest) {
            return;
        }
        found.replaceChildren();
        options.forEach(option => {
            const pick = button(option.name, () => choose(option));
            const aliases = document.createElement('span');
            aliases.className = 'muted';
            aliases.textContent = option.aliases.join(', ');
            pick.append(aliases);
            row(found, pick);
        });
        if (single === undefined) {
            const create = document.createElement('a');
            create.href = `${url}/new?name=${encodeURIComponent(query)}`;
            create.target = '_blank';
            create.textContent = `Создать «${query}» в новой вкладке`;
            row(found, create);
        }
        status.textContent = options.length ? `Найдено: ${options.length}` : 'Совпадений нет.';
    };

    input.addEventListener('input', () => {
        input.setCustomValidity(input.value.trim() ? 'Выберите вариант из списка или очистите поле.' : '');
        clearTimeout(timer);
        timer = setTimeout(search, 200);
    });
    input.addEventListener('keydown', event => {
        if (event.key === 'Enter') {
            event.preventDefault();
        }
    });
    chips.addEventListener('click', event => {
        const remove = event.target.closest('[data-remove]');
        if (remove) {
            remove.closest('li').remove();
            input.focus();
        }
    });
    // Back from the tab where a new record was created.
    window.addEventListener('focus', () => input.value.trim() && search());
});
