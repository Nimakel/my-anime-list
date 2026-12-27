// Tells about a file that is too big before it is sent.
document.addEventListener('change', event => {
    const input = event.target;
    if (input.dataset.maxMb) {
        const tooBig = input.files[0]?.size > input.dataset.maxMb * 1024 * 1024;
        input.setCustomValidity(tooBig ? `Файл слишком большой, можно до ${input.dataset.maxMb} МБ.` : '');
        input.reportValidity();
    }
});
