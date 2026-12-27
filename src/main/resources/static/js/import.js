// The import takes a moment, so the page says that it is running.
document.getElementById('import').addEventListener('submit', event => {
    event.target.querySelector('button').disabled = true;
    document.getElementById('progress').textContent = 'Импортирую список, это займёт несколько секунд…';
});
// Back from another page the form must work again.
window.addEventListener('pageshow', () => {
    document.querySelector('#import button').disabled = false;
    document.getElementById('progress').textContent = '';
});
