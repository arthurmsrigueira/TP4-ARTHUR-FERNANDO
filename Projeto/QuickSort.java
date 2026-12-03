public final class QuickSort {
    private QuickSort() {}

    private static void trocar(Main.Entidade[] dados, int a, int b) {
        Main.Entidade auxiliar = dados[a];
        dados[a] = dados[b];
        dados[b] = auxiliar;
    }

    // Mediana de tres e particao em tres vias para tratar valores repetidos.
    // Ordena de inicio (incluido) ate fim (excluido), dentro do bloco em memoria.
    public static void ordenar(Main.Entidade[] dados, int inicio, int fim) {
        while (fim - inicio > 1) {
            int meio = inicio + (fim - inicio) / 2;
            int ultimo = fim - 1;
            if (Main.Entidade.precede(dados[meio], dados[inicio])) trocar(dados, meio, inicio);
            if (Main.Entidade.precede(dados[ultimo], dados[inicio])) trocar(dados, ultimo, inicio);
            if (Main.Entidade.precede(dados[ultimo], dados[meio])) trocar(dados, ultimo, meio);
            Main.Entidade pivo = dados[meio];
            int menores = inicio;
            int atual = inicio;
            int maiores = fim;
            while (atual < maiores) {
                if (Main.Entidade.precede(dados[atual], pivo)) {
                    trocar(dados, menores, atual);
                    menores++;
                    atual++;
                } else if (Main.Entidade.precede(pivo, dados[atual])) {
                    maiores--;
                    trocar(dados, atual, maiores);
                } else {
                    atual++;
                }
            }
            // Recorrer somente na menor particao limita a pilha a O(log n).
            if (menores - inicio < fim - maiores) {
                ordenar(dados, inicio, menores);
                inicio = maiores;
            } else {
                ordenar(dados, maiores, fim);
                fim = menores;
            }
        }
    }
}
