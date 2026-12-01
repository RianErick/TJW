// Formulário de atividade: ao mudar o início, o fim acompanha mantendo a duração,
// e a carga horária é recalculada até o organizador editá-la manualmente.
(function () {
    const inicio = document.getElementById('inicio');
    const fim = document.getElementById('fim');
    const carga = document.getElementById('cargaHoraria');
    if (!inicio || !fim) return;

    const HORA = 60 * 60 * 1000;
    let cargaEditada = false;
    let duracao = duracaoAtual() || 2 * HORA;

    function ler(campo) {
        return campo.value ? new Date(campo.value) : null; // "yyyy-MM-ddTHH:mm" é lido no fuso local
    }

    function escrever(campo, data) {
        const p = (n) => String(n).padStart(2, '0');
        campo.value = data.getFullYear() + '-' + p(data.getMonth() + 1) + '-' + p(data.getDate())
            + 'T' + p(data.getHours()) + ':' + p(data.getMinutes());
    }

    function duracaoAtual() {
        const i = ler(inicio), f = ler(fim);
        return i && f && f > i ? f - i : null;
    }

    function atualizarCarga() {
        const d = duracaoAtual();
        if (carga && !cargaEditada && d) {
            carga.value = Math.ceil(d / HORA);
        }
    }

    inicio.addEventListener('change', function () {
        const i = ler(inicio);
        if (!i) return;
        let novoFim = new Date(i.getTime() + duracao);
        if (fim.max && novoFim > new Date(fim.max)) novoFim = new Date(fim.max);
        escrever(fim, novoFim);
        atualizarCarga();
    });

    fim.addEventListener('change', function () {
        duracao = duracaoAtual() || duracao;
        atualizarCarga();
    });

    if (carga) {
        carga.addEventListener('input', function () { cargaEditada = true; });
    }
})();
