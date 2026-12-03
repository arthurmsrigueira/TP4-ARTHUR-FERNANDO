public final class HeapMaximo {
    static final class No {
        final Main.Entidade entidade;
        // Permite buscar o proximo registro da fita de onde este veio.
        final int origem;

        No(Main.Entidade entidade, int origem) {
            this.entidade = entidade;
            this.origem = origem;
        }
    }

    private final No[] dados;
    private int tamanho;

    HeapMaximo(int capacidade) {
        dados = new No[capacidade];
    }

    boolean vazio() {
        return tamanho == 0;
    }

    void inserir(No no) {
        // Sobe o novo registro enquanto ele tiver prioridade sobre o pai.
        if (tamanho == dados.length) throw new IllegalStateException("Heap cheio.");
        int i = tamanho++;
        while (i > 0) {
            int pai = (i - 1) / 2;
            if (!Main.Entidade.precede(no.entidade, dados[pai].entidade)) break;
            dados[i] = dados[pai];
            i = pai;
        }
        dados[i] = no;
    }

    No extrair() {
        // Retira a raiz e desce o ultimo registro para restaurar o heap.
        if (vazio()) throw new IllegalStateException("Heap vazio.");
        No resultado = dados[0];
        No ultimo = dados[--tamanho];
        dados[tamanho] = null;
        if (tamanho == 0) return resultado;
        int i = 0;
        while (i < tamanho / 2) {
            int filho = 2 * i + 1;
            if (filho + 1 < tamanho
                    && Main.Entidade.precede(dados[filho + 1].entidade, dados[filho].entidade)) {
                filho++;
            }
            if (!Main.Entidade.precede(dados[filho].entidade, ultimo.entidade)) break;
            dados[i] = dados[filho];
            i = filho;
        }
        dados[i] = ultimo;
        return resultado;
    }
}
