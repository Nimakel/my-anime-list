document.addEventListener('click', async event => {
    const button = event.target.closest('[data-copy]');
    if (!button) {
        return;
    }
    const input = button.closest('li').querySelector('input[readonly]');
    input.select();
    const status = document.getElementById('copied');
    try {
        await navigator.clipboard.writeText(input.value);
        status.textContent = 'Ссылка скопирована.';
    } catch {
        status.textContent = 'Не удалось скопировать. Ссылка выделена, скопируйте её вручную.';
    }
});
