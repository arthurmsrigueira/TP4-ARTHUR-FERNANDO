# TP – Ordenação em memória externa

Ordena um arquivo de páginas web (`URL visitas`) em ordem decrescente de visitas
(empate: URL em ordem alfabética), usando memória limitada e fitas temporárias em disco.

## Estrutura

```
TP-Prog4/
├── Main.java         leitura e escrita dos .txt, geração das fitas e intercalação
├── QuickSort.java    ordena cada bloco em memória (mediana de três, partição em três vias)
├── HeapMaximo.java   heap máximo com um candidato por fita, usado na intercalação
├── entrada.txt       arquivo de exemplo
└── README.md
```

| Classe       | Responsabilidade                                                                 |
|--------------|----------------------------------------------------------------------------------|
| `Main`       | Lê os argumentos, lê o `entrada.txt`, grava as fitas e o `saida.txt` final. Contém `Entidade` (URL + visitas e o critério `precede`). |
| `QuickSort`  | Ordena em memória o bloco de até `NUM_ENTIDADES` registros.                      |
| `HeapMaximo` | Mantém o próximo registro de cada fita e devolve sempre o de maior prioridade.   |

## Funcionamento

1. **Geração das fitas** (`Main.gerarFitas`): lê até `NUM_ENTIDADES` linhas, ordena o bloco
   com o `QuickSort` e grava em `fita-N.txt` numa pasta temporária. Repete até o fim da entrada.
2. **Intercalação** (`Main.intercalar`): insere no `HeapMaximo` o primeiro registro de cada fita;
   retira a raiz, escreve no resultado e repõe com o próximo registro da mesma fita, até o heap esvaziar.
   - **Desafio (`NUM_FITAS` = f):** se houver mais fitas que f, elas são intercaladas de f em f,
     gerando fitas f vezes maiores, até sobrarem no máximo f; essa última passada gera o resultado.
     São ⌈log_f(n/m)⌉ passadas. O padrão é f = n/m (uma passada só).
   - f é limitado a 200 (`MAX_FITAS`), porque o sistema operacional limita quantos arquivos podem
     ficar abertos ao mesmo tempo; acima disso o programa faz mais passadas em vez de falhar.
3. O resultado é movido para o caminho de saída só no final, e as fitas temporárias são apagadas.

## Compilar

```
javac -d bin *.java
```

## Executar

```
java -cp bin Main entrada.txt saida.txt NUM_ENTIDADES [NUM_FITAS]
```

- `NUM_ENTIDADES`: quantas entidades cabem na memória (m)
- `NUM_FITAS` (opcional, desafio): número de fitas de entrada f, mínimo 2. Padrão: n/m

Exemplos:

```
java -cp bin Main entrada.txt saida.txt 6
java -cp bin Main entrada.txt saida.txt 6 2
```

## Testes

Os arquivos de teste ficam em `testes/` (exemplos do enunciado, com a saída esperada):

```
java -cp bin Main testes\exemplo2_entrada.txt testes\saida2.txt 6 2
fc.exe testes\saida2.txt testes\exemplo2_esperado.txt
```

O gerador do professor fica em `gerador/`:

```
javac -d gerador gerador\GeraCarga.java
java -cp gerador GeraCarga testes\carga_100000.txt 100000
```
