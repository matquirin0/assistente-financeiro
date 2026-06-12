package tools;

import dao.ExpenseDAO;
import models.Category;
import models.Expense;

import java.util.List;

/**
 * Camada de "ferramentas" que o Chatbot usa para executar ações reais.
 *
 * Métodos disponíveis:
 *   - addExpense           → registrar um gasto
 *   - listExpenses         → listar todos os gastos
 *   - listExpensesByPeriod → listar gastos em um período
 *   - getTotalExpenses     → somar todos os gastos
 *   - deleteExpense        → remover um gasto por ID
 *   - getSummaryByCategory → ver totais agrupados por categoria
 */
public class ExpenseTools {

    private final ExpenseDAO dao = new ExpenseDAO();

    /**
     * Registra um novo gasto no banco.
     *
     * A categoria já chega aqui como um Category (enum), então não há
     * risco de a IA inventar uma categoria nova: o texto dela já foi
     * convertido pelo Category.fromText() antes de chegar aqui.
     *
     * IMPORTANTE (correção do bug de persistência):
     * dao.addExpense() agora retorna true/false. Se retornar false,
     * isto significa que o INSERT falhou e o gasto NÃO foi salvo.
     * Neste caso, NUNCA dizemos "Gasto registrado!" — em vez disso,
     * avisamos claramente o usuário que houve um erro, para que ele
     * saiba que precisa tentar de novo.
     */
    public String addExpense(Category category, double value) {
        if (category == null) {
            return "Categoria inválida. Por favor, informe uma categoria.";
        }
        if (value <= 0) {
            return "Valor inválido. O valor precisa ser maior que zero.";
        }

        boolean sucesso = dao.addExpense(category, value);

        if (!sucesso) {
            return String.format(
                    "⚠️ ERRO: não foi possível salvar o gasto (Categoria: %s | Valor: R$ %.2f) no banco de dados. " +
                    "O gasto NÃO foi registrado. Por favor, tente novamente.",
                    category.getLabel(), value);
        }

        return String.format("✅ Gasto registrado! Categoria: %s | Valor: R$ %.2f",
                category.getLabel(), value);
    }

    public String listExpenses() {
        List<Expense> expenses = dao.listExpenses();
        return formatarLista(expenses, "Lista de gastos:");
    }

    /**
     * Lista gastos dentro de um período de datas (inclusive).
     * Datas devem estar no formato "yyyy-MM-dd" (ex: "2025-05-01").
     */
    public String listExpensesByPeriod(String dataInicio, String dataFim) {
        if (dataInicio == null || dataFim == null || dataInicio.isBlank() || dataFim.isBlank()) {
            return "Período inválido. Informe as datas no formato AAAA-MM-DD.";
        }

        List<Expense> expenses = dao.listExpensesByPeriod(dataInicio, dataFim);
        return formatarLista(expenses, "Gastos entre " + dataInicio + " e " + dataFim + ":");
    }

    private String formatarLista(List<Expense> expenses, String titulo) {
        if (expenses.isEmpty()) {
            return "Nenhum gasto encontrado.";
        }

        double totalPeriodo = 0;
        StringBuilder sb = new StringBuilder();
        sb.append(titulo).append("\n");
        sb.append("-".repeat(55)).append("\n");

        for (Expense e : expenses) {
            sb.append(String.format("  [%d] %-15s R$ %8.2f  (%s)%n",
                    e.getId(),
                    e.getCategory().getLabel(),
                    e.getValue(),
                    e.getCreatedAt()));
            totalPeriodo += e.getValue();
        }

        sb.append("-".repeat(55)).append("\n");
        sb.append(String.format("  %d gasto(s) | Total: R$ %.2f%n", expenses.size(), totalPeriodo));

        return sb.toString();
    }

    public String getTotalExpenses() {
        double total = dao.getTotalExpenses();
        return String.format("Total gasto: R$ %.2f", total);
    }

    public String deleteExpense(int id) {
        if (id <= 0) {
            return "ID inválido. Informe um número inteiro positivo.";
        }

        boolean removido = dao.deleteExpense(id);

        if (removido) {
            return "Gasto de ID " + id + " removido com sucesso.";
        } else {
            return "Nenhum gasto encontrado com ID " + id + ".";
        }
    }

    public String getSummaryByCategory() {
        List<String[]> resumo = dao.getSummaryByCategory();

        if (resumo.isEmpty()) {
            return "Nenhum gasto registrado para gerar resumo.";
        }

        double totalGeral = 0;
        StringBuilder sb = new StringBuilder();
        sb.append("Resumo por categoria:\n");
        sb.append("-".repeat(40)).append("\n");

        for (String[] linha : resumo) {
            String categoria = linha[0];
            double total = Double.parseDouble(linha[1]);
            totalGeral += total;
            sb.append(String.format("  %-20s R$ %8.2f%n", categoria + ":", total));
        }

        sb.append("-".repeat(40)).append("\n");
        sb.append(String.format("  %-20s R$ %8.2f%n", "TOTAL GERAL:", totalGeral));

        return sb.toString();
    }
}
