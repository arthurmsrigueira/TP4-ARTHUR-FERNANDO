import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Random;

/** Gerador de carga para o TP das fitas, inspirado no código do prof. Wagner Meira. */
public class GeraCarga {
    interface Observador {
        void gerou(int quantidade);
    }

    private final Path pasta;
    private final int quantidade;
    private final GeradorURLs gerador;
    private final Observador observador;

    public GeraCarga(int quantidade, Observador observador) {
        this(quantidade, 3, 1, 100, 30, observador);
    }

    public GeraCarga(int quantidade, int mediaProfundidade, int desvioProfundidade,
                     int mediaPopularidade, int desvioPopularidade, Observador observador) {
        if (quantidade < 1 || mediaProfundidade < 1 || desvioProfundidade < 1
                || mediaPopularidade < 1 || desvioPopularidade < 1)
            throw new IllegalArgumentException("Todos os números devem ser positivos.");

        Path raiz = Paths.get("").toAbsolutePath();
        if ("Gerar Carga".equalsIgnoreCase(String.valueOf(raiz.getFileName())))
            raiz = raiz.getParent();
        pasta = raiz.resolve("Entradas");
        this.quantidade = quantidade;
        this.observador = observador;
        gerador = new GeradorURLs(mediaProfundidade, desvioProfundidade, mediaPopularidade, desvioPopularidade);
    }

    public Path gerarTodas() throws IOException {
        Files.createDirectories(pasta);
        for (int numero = 1; ; numero++) {
            Path arquivo = pasta.resolve("entrada" + numero + ".txt");
            try (BufferedWriter writer = Files.newBufferedWriter(arquivo, StandardOpenOption.CREATE_NEW)) {
                for (int i = 0; i < quantidade; i++) {
                    writer.write(gerador.geraProximaURL());
                    writer.newLine();
                    if (observador != null) observador.gerou(i + 1);
                }
                return arquivo;
            } catch (FileAlreadyExistsException e) {
                // O número já está ocupado. Tenta o próximo sem sobrescrever a entrada.
            }
        }
    }

    public static void main(String[] args) {
        if (args.length != 1 && args.length != 5) {
            System.err.println("Uso: java GeraCarga quantidade [mediaProfundidade desvioProfundidade mediaPopularidade desvioPopularidade]");
            System.exit(1);
        }
        try {
            int quantidade = Integer.parseInt(args[0]);
            GeraCarga carga = args.length == 1
                    ? new GeraCarga(quantidade, null)
                    : new GeraCarga(quantidade, Integer.parseInt(args[1]), Integer.parseInt(args[2]),
                            Integer.parseInt(args[3]), Integer.parseInt(args[4]), null);
            System.out.println("Arquivo gerado: " + carga.gerarTodas());
        } catch (NumberFormatException e) {
            System.err.println("Informe números inteiros positivos.");
            System.exit(1);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Erro: " + e.getMessage());
            System.exit(1);
        }
    }
}

class GeradorURLs {

	private Random random;
    private int mediaProfundidade;
    private int desvioProfundidade;
    private int mediaPopularidade;
    private int desvioPopularidade;

    public GeradorURLs(int mediaProfundidade, int desvioProfundidade, int mediaPopularidade, int desvioPopularidade) {
        random = new Random();
        this.mediaProfundidade = mediaProfundidade;
        this.desvioProfundidade = desvioProfundidade;
        this.mediaPopularidade = mediaPopularidade;
        this.desvioPopularidade = desvioPopularidade;
    }

    /**
     * Gera uma nova URL aleatória no formato
     * http://<servidor>/<caminho>/<arquivo>.html <popularidade>
     * 
     * @return
     */
    public String geraProximaURL() {
        StringBuilder sb = new StringBuilder();
        geraServidor(sb);
        geraURI(sb);
        geraPopularidade(sb);
        return sb.toString();
    }

	/**
     * gera um numero aleatorio
     * (distribuicao normal, media mu e desvio sigma)
     */
    protected double rand(double mu, double sigma) {
		return random.nextGaussian() * sigma + mu;
    }

    protected String geraPalavra(int tam) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tam; i++)
            sb.append( (char)(((char) random.nextInt(26)) + 'a') );
        return sb.toString();
    }

    protected void geraServidor(StringBuilder sb) {
        sb.append("http://");
        int tamServ = (int) rand(3.0, 1.0);
        tamServ = tamServ < 1 ? 1 : tamServ;

        for (int i = 0; i < tamServ; i++) {
            int tamPal = (int) rand(6.0, 2.0);
            tamPal = tamPal < 3 ? 3 : tamPal;
            sb.append(geraPalavra(Math.max(1, tamPal)))
                .append('.');
        }
        sb.append("com/");
    }

    protected void geraURI(StringBuilder sb) {
        int profund = (int) rand(mediaProfundidade, desvioProfundidade);
        for (int i = 0; i < profund; i++) {
            int tamPal = (int) rand(6.0, 2.0);
            sb.append(geraPalavra(Math.max(1, tamPal)))
                .append('/');
        }
        // termina com um arquivo html
        int tamPal = (int) rand(6.0, 2.0);
        sb.append(geraPalavra(Math.max(1, tamPal)))
            .append(".html");
    }

    protected void geraPopularidade(StringBuilder sb) {
        int pop = -1;
        while (pop<0)
            pop = (int) rand(mediaPopularidade, desvioPopularidade);
        sb.append(' ')
            .append(pop);
    }
}
