// UI global: iconos Lucide + boton de tema claro/oscuro.
// Optimizado: no re-escanea el DOM si no hay iconos pendientes y el boton
// de tema tiene ambos iconos pre-renderizados (el cambio es instantaneo).
(function () {
    var CLAVE = 'tema';
    var observando = true;

    function temaActual() {
        return document.documentElement.getAttribute('data-theme') || 'light';
    }

    // Re-renderiza iconos solo si hay placeholders pendientes.
    function refrescarIconos() {
        if (!window.lucide || typeof window.lucide.createIcons !== 'function') return;
        if (!document.querySelector('i[data-lucide]')) return;
        observando = false;
        window.lucide.createIcons();
        observando = true;
    }
    window.refrescarIconos = refrescarIconos;

    // Cambia el tema suprimiendo transiciones un instante (evita el "smear").
    function cambiarTema() {
        var estilo = document.createElement('style');
        estilo.appendChild(document.createTextNode(
            '*,*::before,*::after{transition:none !important;animation:none !important}'
        ));
        document.head.appendChild(estilo);
        void document.body.offsetHeight; // flush de estilos

        var nuevo = temaActual() === 'dark' ? 'light' : 'dark';
        document.documentElement.setAttribute('data-theme', nuevo);
        try { localStorage.setItem(CLAVE, nuevo); } catch (e) { }

        setTimeout(function () { estilo.remove(); }, 0);
        actualizarBotonTema(nuevo);
    }

    function actualizarBotonTema(tema) {
        var btn = document.getElementById('btnTema');
        if (!btn) return;
        btn.setAttribute('aria-label', tema === 'dark' ? 'Activar tema claro' : 'Activar tema oscuro');
        btn.setAttribute('title', tema === 'dark' ? 'Tema claro' : 'Tema oscuro');
    }

    function crearBotonTema() {
        if (document.getElementById('btnTema')) return;
        var btn = document.createElement('button');
        btn.id = 'btnTema';
        btn.type = 'button';
        btn.className = 'btn-tema';
        // Ambos iconos pre-renderizados: el CSS muestra sol o luna segun el tema.
        btn.innerHTML = '<i data-lucide="moon" class="ico-luna"></i><i data-lucide="sun" class="ico-sol"></i>';
        var acciones = document.querySelector('.navbar-actions');
        if (acciones) {
            acciones.insertBefore(btn, acciones.firstChild);
        } else {
            btn.classList.add('flotante');
            document.body.appendChild(btn);
        }
        btn.addEventListener('click', cambiarTema);
        actualizarBotonTema(temaActual());
    }

    // Re-render de iconos cuando las paginas insertan contenido dinamico.
    function observar() {
        if (!window.MutationObserver) return;
        var pendiente = false;
        var obs = new MutationObserver(function () {
            if (!observando || pendiente) return;
            pendiente = true;
            setTimeout(function () {
                pendiente = false;
                refrescarIconos();
            }, 60);
        });
        obs.observe(document.body, { childList: true, subtree: true });
    }

    function iniciar() {
        crearBotonTema();
        refrescarIconos();
        observar();
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', iniciar);
    } else {
        iniciar();
    }
})();
