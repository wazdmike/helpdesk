(function () {
    'use strict';

    var reduzMovimento = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    // Contagem animada nos cards do painel.
    function animarContadores() {
        document.querySelectorAll('[data-countup]').forEach(function (el) {
            var alvo = parseInt(el.getAttribute('data-countup'), 10);
            if (isNaN(alvo) || reduzMovimento || alvo === 0) {
                return;
            }
            var duracao = 900;
            var inicio = null;
            el.textContent = '0';

            function passo(agora) {
                if (inicio === null) inicio = agora;
                var progresso = Math.min((agora - inicio) / duracao, 1);
                var suave = 1 - Math.pow(1 - progresso, 3);
                el.textContent = Math.round(alvo * suave);
                if (progresso < 1) requestAnimationFrame(passo);
            }
            requestAnimationFrame(passo);
        });
    }

    // Botão de envio mostra "carregando" para evitar clique duplo.
    function configurarEnvio() {
        document.querySelectorAll('form').forEach(function (form) {
            form.addEventListener('submit', function () {
                var botao = form.querySelector('button[type="submit"]:not([data-no-loading])');
                if (!botao || botao.classList.contains('is-loading')) return;

                botao.classList.add('is-loading');
                botao.dataset.original = botao.innerHTML;
                botao.insertAdjacentHTML('afterbegin',
                    '<span class="spinner-border spinner-border-sm me-2" aria-hidden="true"></span>');
            });
        });
        // Voltar pelo histórico não pode deixar o botão travado.
        window.addEventListener('pageshow', function (e) {
            if (!e.persisted) return;
            document.querySelectorAll('button.is-loading').forEach(function (b) {
                b.classList.remove('is-loading');
                if (b.dataset.original) b.innerHTML = b.dataset.original;
            });
        });
    }

    // Alertas de sucesso somem sozinhos.
    function fecharAlertasAutomaticamente() {
        document.querySelectorAll('.alert[data-autodismiss]').forEach(function (alerta) {
            setTimeout(function () {
                alerta.classList.add('is-hiding');
                setTimeout(function () { alerta.remove(); }, 450);
            }, 5000);
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        animarContadores();
        configurarEnvio();
        fecharAlertasAutomaticamente();
    });
})();
