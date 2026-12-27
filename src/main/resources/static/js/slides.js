// Turns the slides of titles that are coming out now. Without this script they scroll by hand.
document.querySelectorAll('.airing').forEach(shelf => {
    const slides = shelf.querySelector('.slides');
    const controls = shelf.querySelector('[data-controls]');
    const pause = controls.querySelector('[data-pause]');
    const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
    let playing = !calm;
    let busy = false;

    const step = direction => {
        const end = slides.scrollWidth - slides.clientWidth;
        const width = slides.children[1] ? slides.children[1].offsetLeft - slides.children[0].offsetLeft : 0;
        const next = direction > 0 && slides.scrollLeft >= end - 2 ? 0
            : direction < 0 && slides.scrollLeft <= 2 ? end : slides.scrollLeft + direction * width;
        slides.scrollTo({left: next, behavior: calm ? 'auto' : 'smooth'});
    };

    const show = () => {
        pause.textContent = playing ? '❚❚' : '▶';
        pause.setAttribute('aria-label', playing ? 'Остановить прокрутку' : 'Включить прокрутку');
    };

    if (slides.scrollWidth <= slides.clientWidth) {
        return;
    }
    controls.hidden = false;
    show();
    controls.querySelectorAll('[data-step]').forEach(button =>
        button.addEventListener('click', () => step(Number(button.dataset.step))));
    pause.addEventListener('click', () => {
        playing = !playing;
        show();
    });
    // Nothing moves away from the pointer, the finger or the keyboard focus.
    ['pointerenter', 'focusin', 'touchstart'].forEach(name =>
        slides.addEventListener(name, () => { busy = true; }, {passive: true}));
    ['pointerleave', 'focusout', 'touchend'].forEach(name =>
        slides.addEventListener(name, () => { busy = false; }, {passive: true}));
    setInterval(() => playing && !busy && !document.hidden && step(1), 5000);
});
