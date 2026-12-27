// Saves a changed status, score or episode count without a separate button.
document.addEventListener('change', event => {
    const form = event.target.closest('form[data-auto]');
    if (form && form.reportValidity()) {
        form.requestSubmit();
    }
});
