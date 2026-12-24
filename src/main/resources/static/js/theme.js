// Tema claro/oscuro: aplica el tema guardado ANTES de pintar (sin parpadeo).
// El sitio es light-first: si el usuario no eligio tema, se usa el claro.
(function () {
    try {
        var guardado = localStorage.getItem('tema');
        var tema = (guardado === 'dark' || guardado === 'light') ? guardado : 'light';
        // Permite forzar el tema por URL (?tema=dark|light), util para probar/demostrar.
        var forzado = new URLSearchParams(window.location.search).get('tema');
        if (forzado === 'dark' || forzado === 'light') tema = forzado;
        document.documentElement.setAttribute('data-theme', tema);
    } catch (e) {
        document.documentElement.setAttribute('data-theme', 'light');
    }
})();
