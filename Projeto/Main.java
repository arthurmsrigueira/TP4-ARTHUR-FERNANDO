import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import java.nio.file.Paths;
import java.util.Locale;
import java.util.Scanner;

public final class Main {
    static final class Entidade {
        final String url;
        final long visitas;

        Entidade(String url, long visitas) {
            this.url = url;
            this.visitas = visitas;
        }

        // Mesmo criterio no Quicksort e no heap: visitas decrescentes, URL crescente.
        static boolean precede(Entidade a, Entidade b) {
            return a.visitas > b.visitas
                    || (a.visitas == b.visitas && a.url.compareTo(b.url) < 0);
        }
    }

    private static Entidade ler(BufferedReader arquivo) throws IOException {
        String linha = arquivo.readLine();
        if (linha == null) return null;
        String[] campos = linha.split("\\p{javaWhitespace}+", 2);
        if (campos.length != 2 || campos[0].isEmpty()) {
            throw new IOException("Linha invalida: esperado URL e numero de visitas.");
        }
        String numero = campos[1].trim();
        if (!numero.matches("[0-9]+")) {
            throw new IOException("Numero de visitas invalido: " + numero);
        }
        try {
            return new Entidade(campos[0], Long.parseLong(numero));
        } catch (NumberFormatException erro) {
            throw new IOException("Numero de visitas excede o limite de long.", erro);
        }
    }

    private static void escrever(BufferedWriter arquivo, Entidade entidade) throws IOException {
        arquivo.write(entidade.url);
        arquivo.write(' ');
        arquivo.write(Long.toString(entidade.visitas));
        arquivo.write('\n');
    }

    private static Path fita(Path diretorio, int numero) {
        return diretorio.resolve("fita-" + numero + ".txt");
    }

    private static int gerarFitas(Path entrada, Path diretorio, int limite) throws IOException {
        // Cada bloco e ordenado em memoria e gravado em uma fita temporaria.
        Entidade[] bloco = new Entidade[limite];
        int quantidade = 0;
        try (BufferedReader arquivo = Files.newBufferedReader(entrada, StandardCharsets.UTF_8)) {
            while (true) {
                int usados = 0;
                // Le os registros do arquivo de entrada
                while (usados < limite) {
                    Entidade entidade = ler(arquivo);
                    if (entidade == null) break;
                    bloco[usados++] = entidade;
                }
                if (usados == 0) break;
                // Envia o bloco ao Quicksort, que ordena o proprio vetor
                QuickSort.ordenar(bloco, 0, usados);
                // Grava o bloco ordenado em uma fita temporaria
                try (BufferedWriter saida = Files.newBufferedWriter(
                        fita(diretorio, quantidade), StandardCharsets.UTF_8)) {
                    for (int i = 0; i < usados; i++) {
                        escrever(saida, bloco[i]);
                        bloco[i] = null;
                    }
                }
                quantidade = Math.incrementExact(quantidade);
            }
        }
        return quantidade;
    }

    private static final class LeitorFitas implements AutoCloseable {
        private final BufferedReader[] arquivos;

        LeitorFitas(int quantidade) {
            arquivos = new BufferedReader[quantidade];
        }

        // Abre as fitas de numero inicio ate inicio + quantidade - 1.
        void abrir(Path diretorio, int inicio) throws IOException {
            for (int i = 0; i < arquivos.length; i++) {
                arquivos[i] = Files.newBufferedReader(fita(diretorio, inicio + i), StandardCharsets.UTF_8);
            }
        }

        Entidade proxima(int origem) throws IOException {
            return ler(arquivos[origem]);
        }

        @Override
        public void close() throws IOException {
            IOException falha = null;
            for (BufferedReader arquivo : arquivos) {
                if (arquivo == null) continue;
                try {
                    arquivo.close();
                } catch (IOException erro) {
                    if (falha == null) falha = erro;
                    else falha.addSuppressed(erro);
                }
            }
            if (falha != null) throw falha;
        }
    }

    // Intercala as fitas de numero inicio ate inicio + quantidade - 1 em um unico arquivo.
    private static void intercalar(Path diretorio, int inicio, int quantidade, Path resultado) throws IOException {
        // Mantem no heap apenas um candidato por fita.
        HeapMaximo heap = new HeapMaximo(quantidade);
        try (LeitorFitas fitas = new LeitorFitas(quantidade);
                BufferedWriter saida = Files.newBufferedWriter(resultado, StandardCharsets.UTF_8)) {
            fitas.abrir(diretorio, inicio);
            // Insere no heap o proximo registro de cada fita
            for (int i = 0; i < quantidade; i++) {
                Entidade entidade = fitas.proxima(i);
                if (entidade != null) heap.inserir(new HeapMaximo.No(entidade, i));
            }
            while (!heap.vazio()) {
                // Retira do heap o registro com maior prioridade
                HeapMaximo.No no = heap.extrair();
                // Escreve o registro ordenado no arquivo de resultado
                escrever(saida, no.entidade);
                // Repoe somente o candidato da fita que forneceu o registro.
                Entidade seguinte = fitas.proxima(no.origem);
                if (seguinte != null) heap.inserir(new HeapMaximo.No(seguinte, no.origem));
            }
        }
    }

    private static final class Temporarios implements AutoCloseable {
        final Path diretorio;

        Temporarios(Path pasta) throws IOException {
            diretorio = Files.createTempDirectory(pasta, ".ordenacao-");
        }

        @Override
        public void close() throws IOException {
            try (DirectoryStream<Path> arquivos = Files.newDirectoryStream(diretorio)) {
                for (Path arquivo : arquivos) Files.deleteIfExists(arquivo);
            }
            Files.deleteIfExists(diretorio);
        }
    }

    // Limite de fitas abertas ao mesmo tempo. O sistema operacional limita quantos arquivos
    // um programa pode abrir; acima disso a intercalacao e feita em mais de uma passada.
    static final int MAX_FITAS = 200;

    // numFitas = f (desafio). 0 significa o padrao do enunciado: f = n/m.
    public static void ordenar(Path entrada, Path saida, int limite, int numFitas) throws IOException {
        if (limite <= 0) throw new IllegalArgumentException("NUM_ENTIDADES deve ser positivo.");
        if (numFitas != 0 && numFitas < 2) throw new IllegalArgumentException("NUM_FITAS deve ser pelo menos 2.");
        Path destino = saida.toAbsolutePath().normalize();
        try (Temporarios temporarios = new Temporarios(destino.getParent())) {
            Path diretorio = temporarios.diretorio;
            int quantidade = gerarFitas(entrada, diretorio, limite);

            // f = n/m (uma passada) quando nao informado, nunca acima de MAX_FITAS.
            int f = numFitas == 0 ? Math.max(quantidade, 2) : numFitas;
            f = Math.min(f, MAX_FITAS);

            // As fitas da passada atual vao de fita-inicio ate fita-(fim-1).
            // Enquanto houver mais de f fitas, intercala de f em f, gerando fitas f vezes maiores.
            int inicio = 0;
            int fim = quantidade;
            while (fim - inicio > f) {
                int novaFita = fim;
                for (int i = inicio; i < fim; i += f) {
                    int grupo = Math.min(f, fim - i);
                    intercalar(diretorio, i, grupo, fita(diretorio, novaFita));
                    novaFita = Math.incrementExact(novaFita);
                    // Fitas ja intercaladas nao sao mais necessarias.
                    for (int k = i; k < i + grupo; k++) Files.deleteIfExists(fita(diretorio, k));
                }
                inicio = fim;
                fim = novaFita;
            }

            // Ultima passada: no maximo f fitas, gravando o resultado final.
            Path resultado = diretorio.resolve("resultado.txt");
            intercalar(diretorio, inicio, fim - inicio, resultado);
            // Publicar somente depois de concluir; permite entrada igual a saida.
            // Salva o resultado no caminho de saida informado
            Files.move(resultado, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String perguntar(Scanner teclado, String mensagem) {
        System.out.print(mensagem);
        if (!teclado.hasNextLine()) throw new IllegalArgumentException("Entrada interrompida.");
        return teclado.nextLine().trim();
    }

    private static void ordenarArquivo(Path entrada, int limite, int numFitas) throws IOException {
        String nome = entrada.getFileName().toString();
        if (!nome.toLowerCase(Locale.ROOT).endsWith(".txt")) {
            throw new IOException("Escolha um arquivo .txt.");
        }
        Path saida = entrada.resolveSibling(nome.substring(0, nome.length() - 4) + "-saida.txt");
        ordenar(entrada, saida, limite, numFitas);
        System.out.println("Gerado: " + saida);
    }

    public static void main(String[] args) {
        try (Scanner teclado = new Scanner(System.in)) {
            if (args.length > 4) {
                throw new IllegalArgumentException("Uso: java Main entrada.txt saida.txt NUM_ENTIDADES [NUM_FITAS]"
                        + " ou java Main [NUM_ENTIDADES [NUM_FITAS]]");
            }
            if (args.length >= 3) {
                Path entrada = Paths.get(args[0]);
                Path saida = Paths.get(args[1]);
                int limite = Integer.parseInt(args[2]);
                int numFitas = args.length == 4 ? Integer.parseInt(args[3]) : 0;
                ordenar(entrada, saida, limite, numFitas);
                System.out.println("Gerado: " + saida);
                return;
            }

            int limite;
            int numFitas;
            if (args.length == 0) {
                limite = Integer.parseInt(perguntar(teclado, "Quantidade maxima de entidades em memoria: "));
                String fitas = perguntar(teclado, "Quantidade de fitas: ");
                numFitas = fitas.isEmpty() ? 0 : Integer.parseInt(fitas);
            } else {
                limite = Integer.parseInt(args[0]);
                numFitas = args.length == 2 ? Integer.parseInt(args[1]) : 0;
            }

            Path caminho = Paths.get(perguntar(teclado, "Cole o caminho: ").replace("\"", ""));
            if (Files.isRegularFile(caminho)) {
                ordenarArquivo(caminho, limite, numFitas);
                return;
            }
            if (!Files.isDirectory(caminho)) throw new IOException("Caminho invalido: " + caminho);

            int total = 0;
            try (DirectoryStream<Path> arquivos = Files.newDirectoryStream(caminho)) {
                for (Path entrada : arquivos) {
                    String nome = entrada.getFileName().toString();
                    String minusculo = nome.toLowerCase(Locale.ROOT);
                    if (!minusculo.endsWith(".txt") || minusculo.endsWith("-saida.txt")
                            || !Files.isRegularFile(entrada)) continue;

                    ordenarArquivo(entrada, limite, numFitas);
                    total++;
                }
            }
            if (total == 0) System.out.println("Nenhum arquivo .txt de entrada encontrado.");
        } catch (IOException | IllegalArgumentException | ArithmeticException erro) {
            System.err.println("Erro: " + erro.getMessage());
            System.exit(1);
        }
    }
}
