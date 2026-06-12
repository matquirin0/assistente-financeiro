package chatbot;

import io.github.ollama4j.OllamaAPI;
import io.github.ollama4j.models.chat.OllamaChatMessage;
import io.github.ollama4j.models.chat.OllamaChatMessageRole;
import io.github.ollama4j.models.chat.OllamaChatResult;
import models.Category;
import tools.ExpenseTools;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Chatbot — ponto de entrada da conversa com o usuário.
 *
 * FLUXO COMPLETO:
 *  1. Usuário digita uma mensagem no terminal
 *  2. A mensagem é enviada ao modelo Qwen2.5 (rodando localmente via Ollama)
 *  3. O modelo lê o SYSTEM_PROMPT e devolve um ou mais "comandos"
 *  4. Este arquivo interpreta cada comando e chama o método correto em ExpenseTools
 *  5. O resultado é exibido ao usuário
 *
 * MUDANÇAS PRINCIPAIS DESTA VERSÃO:
 *  - A IA NÃO decide mais o nome da categoria livremente. Ela escolhe entre
 *    uma lista FIXA (o enum Category), o que evita categorias inconsistentes.
 *  - A IA agora pode registrar VÁRIOS gastos de uma vez (uma por linha),
 *    permitindo interpretar frases como:
 *    "Gastei 100 de gasolina, 20 de pão e 15 de leite" → 2 gastos
 *    (gasolina = Transporte | pão + leite = Alimentação, somados)
 *  - Toda inserção no banco é VERIFICADA. Se falhar, o usuário é avisado
 *    explicitamente e o gasto NÃO é dado como registrado (corrige o bug
 *    onde gastos pareciam salvos mas não eram).
 *  - Novo comando CONSULTAR_PERIODO|inicio|fim para buscar gastos por data,
 *    sem precisar saber o ID.
 */
public class Chatbot {

    private static final String MODEL      = "qwen2.5";
    private static final String OLLAMA_URL = "http://localhost:11434";

    /**
     * Lista de categorias válidas, gerada a partir do enum Category.
     * É inserida dinamicamente no SYSTEM_PROMPT para que a IA SEMPRE
     * escolha entre essas opções.
     */
    private static String listarCategorias() {
        StringBuilder sb = new StringBuilder();
        for (Category c : Category.values()) {
            sb.append(c.name()).append(", ");
        }
        return sb.substring(0, sb.length() - 2); // remove ", " final
    }

    private static final String SYSTEM_PROMPT =
            "Você é um assistente financeiro pessoal simpático e objetivo. " +
            "Você ajuda o usuário a registrar, listar e analisar os gastos dele.\n\n" +

            "CATEGORIAS VÁLIDAS (use SEMPRE um destes nomes EXATOS, em maiúsculas):\n" +
            listarCategorias() + "\n\n" +

            "Quando o usuário quiser REGISTRAR um ou mais gastos, responda com UMA LINHA " +
            "para CADA gasto diferente, EXATAMENTE no formato abaixo (sem mais nada):\n" +
            "REGISTRAR_GASTO|CATEGORIA|valor\n\n" +
            "REGRAS IMPORTANTES PARA REGISTRAR GASTOS:\n" +
            "- Se a mensagem do usuário tiver VÁRIOS gastos diferentes (ex: 'gastei 100 de " +
            "gasolina e 20 de pão'), gere UMA LINHA REGISTRAR_GASTO para CADA gasto.\n" +
            "- Se VÁRIOS itens da mensagem forem da MESMA categoria (ex: 'pão' e 'leite' são " +
            "ambos ALIMENTACAO), SOME os valores e gere apenas UMA linha para essa categoria.\n" +
            "- Itens de categorias DIFERENTES (ex: gasolina = TRANSPORTE, pão = ALIMENTACAO) " +
            "devem gerar linhas SEPARADAS, mesmo que estejam na mesma frase.\n" +
            "- A CATEGORIA deve ser exatamente uma das CATEGORIAS VÁLIDAS listadas acima.\n" +
            "- Exemplo de entrada: 'Gastei 100 reais de gasolina, 20 reais de pão no mercado e " +
            "15 reais de leite'\n" +
            "  Exemplo de saída (2 linhas, pão+leite somados em ALIMENTACAO):\n" +
            "  REGISTRAR_GASTO|TRANSPORTE|100\n" +
            "  REGISTRAR_GASTO|ALIMENTACAO|35\n\n" +

            "Quando o usuário quiser VER TODOS os gastos, responda EXATAMENTE:\n" +
            "LISTAR_GASTOS\n\n" +

            "Quando o usuário quiser ver gastos de um PERÍODO/INTERVALO de datas " +
            "(ex: 'gastos de maio', 'gastos entre 01/05 e 10/05', 'o que gastei essa semana'), " +
            "responda EXATAMENTE no formato (datas no formato AAAA-MM-DD):\n" +
            "CONSULTAR_PERIODO|data_inicio|data_fim\n\n" +

            "Quando o usuário quiser saber o TOTAL gasto, responda EXATAMENTE:\n" +
            "TOTAL_GASTOS\n\n" +

            "Quando o usuário quiser DELETAR um gasto pelo ID, responda EXATAMENTE:\n" +
            "DELETAR_GASTO|id\n\n" +

            "Quando o usuário quiser ver um RESUMO por categoria, responda EXATAMENTE:\n" +
            "RESUMO_CATEGORIAS\n\n" +

            "Para qualquer outra mensagem, responda normalmente em português. Seja breve e direto.";

    private final OllamaAPI api;
    private final ExpenseTools tools;
    private final List<OllamaChatMessage> historico;

    public Chatbot() {
        this.api = new OllamaAPI(OLLAMA_URL);
        this.api.setRequestTimeoutSeconds(120);
        this.tools = new ExpenseTools();
        this.historico = new ArrayList<>();

        historico.add(new OllamaChatMessage(OllamaChatMessageRole.SYSTEM, SYSTEM_PROMPT));
    }

    public void iniciar() {
        Scanner scanner = new Scanner(System.in);

        System.out.println("==========================================");
        System.out.println("    Assistente Financeiro (Qwen2.5)      ");
        System.out.println("==========================================");
        System.out.println("Comandos: registrar gasto(s), listar gastos,");
        System.out.println("gastos por período, total, resumo por");
        System.out.println("categoria, deletar [id]");
        System.out.println("Digite 'sair' para encerrar.\n");

        while (true) {
            System.out.print("Você: ");
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("sair")) {
                System.out.println("Assistente: Até mais! Cuide bem das suas finanças!");
                break;
            }

            if (input.isEmpty()) continue;

            String resposta = processarMensagem(input);
            System.out.println("Assistente: " + resposta + "\n");
        }

        scanner.close();
    }

    private String processarMensagem(String mensagemUsuario) {
        try {
            historico.add(new OllamaChatMessage(OllamaChatMessageRole.USER, mensagemUsuario));

            OllamaChatResult resultado = api.chat(MODEL, historico);
            String respostaIA = resultado.getResponse().trim();

            historico.add(new OllamaChatMessage(OllamaChatMessageRole.ASSISTANT, respostaIA));

            return interpretarResposta(respostaIA);

        } catch (Exception e) {
            return "Erro ao conectar com o modelo: " + e.getMessage()
                    + "\nVerifique se o Ollama está rodando com: ollama run qwen2.5";
        }
    }

    /**
     * Analisa o texto devolvido pela IA e decide o que fazer.
     *
     * A resposta da IA pode conter VÁRIAS LINHAS, cada uma sendo um comando
     * REGISTRAR_GASTO (para o caso de múltiplos gastos em uma mensagem).
     * Por isso, primeiro verificamos se há linhas REGISTRAR_GASTO e
     * processamos TODAS elas, acumulando o resultado de cada uma.
     */
    private String interpretarResposta(String resposta) {

        String[] linhas = resposta.split("\\r?\\n");

        // Verifica se PELO MENOS UMA linha é um comando REGISTRAR_GASTO.
        // Se sim, processa cada linha separadamente (suporta múltiplos gastos).
        boolean temRegistro = false;
        for (String linha : linhas) {
            if (linha.trim().startsWith("REGISTRAR_GASTO|")) {
                temRegistro = true;
                break;
            }
        }

        if (temRegistro) {
            StringBuilder sb = new StringBuilder();
            int total = 0;
            int sucesso = 0;

            for (String linha : linhas) {
                linha = linha.trim();
                if (!linha.startsWith("REGISTRAR_GASTO|")) continue;

                total++;
                String resultadoLinha = registrarGasto(linha);
                sb.append(resultadoLinha).append("\n");

                if (resultadoLinha.startsWith("✅")) sucesso++;
            }

            if (total > 1) {
                sb.append(String.format("\n%d de %d gasto(s) registrado(s) com sucesso.", sucesso, total));
            }

            return sb.toString().trim();
        }

        // ── A resposta tem apenas uma linha — verifica os demais comandos ──

        // ── LISTAR_GASTOS ─────────────────────────────────────────────────
        if (resposta.equals("LISTAR_GASTOS")) {
            return tools.listExpenses();
        }

        // ── CONSULTAR_PERIODO|data_inicio|data_fim ──────────────────────────
        if (resposta.startsWith("CONSULTAR_PERIODO|")) {
            String[] partes = resposta.split("\\|");
            if (partes.length == 3) {
                String dataInicio = partes[1].trim();
                String dataFim = partes[2].trim();
                return tools.listExpensesByPeriod(dataInicio, dataFim);
            }
            return "Não consegui entender o período. Tente algo como: 'gastos de 2025-05-01 até 2025-05-31'.";
        }

        // ── TOTAL_GASTOS ──────────────────────────────────────────────────
        if (resposta.equals("TOTAL_GASTOS")) {
            return tools.getTotalExpenses();
        }

        // ── DELETAR_GASTO|id ─────────────────────────────────────────────
        if (resposta.startsWith("DELETAR_GASTO|")) {
            String[] partes = resposta.split("\\|");
            if (partes.length == 2) {
                try {
                    int id = Integer.parseInt(partes[1].trim());
                    return tools.deleteExpense(id);
                } catch (NumberFormatException e) {
                    return "ID inválido para remoção.";
                }
            }
        }

        // ── RESUMO_CATEGORIAS ────────────────────────────────────────────
        if (resposta.equals("RESUMO_CATEGORIAS")) {
            return tools.getSummaryByCategory();
        }

        // ── Resposta normal da IA (conversa comum) ──────────────────────
        return resposta;
    }

    /**
     * Processa uma única linha "REGISTRAR_GASTO|CATEGORIA|valor".
     *
     * Converte a categoria (texto) para o enum Category usando
     * Category.fromText(), o que garante que SEMPRE caia em uma categoria
     * válida (mesmo que a IA escreva algo fora do esperado, ela cai em OUTROS
     * em vez de gerar erro).
     *
     * Se o valor não puder ser interpretado, OU se o registro no banco
     * falhar, retorna uma mensagem de erro CLARA — nunca finge sucesso.
     */
    private String registrarGasto(String linha) {
        String[] partes = linha.split("\\|");
        if (partes.length != 3) {
            return "⚠️ Não consegui entender este gasto: \"" + linha + "\".";
        }

        try {
            Category categoria = Category.fromText(partes[1].trim());
            double valor = Double.parseDouble(partes[2].trim().replace(",", "."));
            return tools.addExpense(categoria, valor);
        } catch (NumberFormatException e) {
            return "⚠️ Não consegui entender o valor do gasto: \"" + linha + "\".";
        }
    }
}
