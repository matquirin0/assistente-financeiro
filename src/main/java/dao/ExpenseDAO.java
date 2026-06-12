package dao;

import database.Database;
import models.Category;
import models.Expense;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO = Data Access Object (Objeto de Acesso a Dados).
 *
 * Esta classe concentra TODAS as operações de banco de dados relacionadas
 * a gastos.
 *
 * Operações disponíveis:
 *  - addExpense           → INSERT (inserir um gasto)
 *  - listExpenses         → SELECT (buscar todos os gastos)
 *  - listExpensesByPeriod → SELECT entre duas datas
 *  - deleteExpense        → DELETE (remover um gasto por ID)
 *  - getTotalExpenses     → SELECT com SUM
 *  - getSummaryByCategory → SELECT agrupado por categoria
 */
public class ExpenseDAO {

    private String getCurrentTimestamp() {
        return LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * Insere um novo gasto no banco de dados.
     *
     * IMPORTANTE: retorna true/false indicando se a inserção realmente
     * aconteceu. Isso permite ao restante do sistema SABER se o gasto
     * foi persistido ou não, em vez de assumir silenciosamente que deu certo
     * (era esse o "erro grave" descrito: gastos que pareciam registrados mas
     * não eram salvos no banco).
     */
    public boolean addExpense(Category category, double value) {
        String sql = "INSERT INTO expenses (category, value, created_at) VALUES (?, ?, ?)";

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, category.name()); // salva o NOME do enum, ex: "ALIMENTACAO"
            stmt.setDouble(2, value);
            stmt.setString(3, getCurrentTimestamp());

            int linhasAfetadas = stmt.executeUpdate();
            return linhasAfetadas > 0;

        } catch (SQLException e) {
            System.out.println("Erro ao adicionar gasto: " + e.getMessage());
            return false;
        }
    }

    public List<Expense> listExpenses() {
        String sql = "SELECT * FROM expenses ORDER BY id";
        return executarConsulta(sql, null, null);
    }

    /**
     * Busca gastos cuja data de criação esteja entre dataInicio e dataFim
     * (ambas no formato "yyyy-MM-dd"). Útil para quando o usuário não
     * lembra o ID, mas lembra o PERÍODO em que o gasto ocorreu.
     *
     * Exemplo: dataInicio = "2025-05-01", dataFim = "2025-05-31"
     * → retorna todos os gastos de maio de 2025.
     */
    public List<Expense> listExpensesByPeriod(String dataInicio, String dataFim) {
        // created_at é salvo como "yyyy-MM-dd HH:mm:ss", então comparamos
        // apenas a parte da data usando substr/BETWEEN funciona porque o
        // formato ISO (yyyy-MM-dd) é ordenável como texto.
        String sql = "SELECT * FROM expenses WHERE date(created_at) BETWEEN date(?) AND date(?) ORDER BY created_at";
        return executarConsulta(sql, dataInicio, dataFim);
    }

    private List<Expense> executarConsulta(String sql, String param1, String param2) {
        List<Expense> expenses = new ArrayList<>();

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (param1 != null) stmt.setString(1, param1);
            if (param2 != null) stmt.setString(2, param2);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Category categoria = parseCategory(rs.getString("category"));
                    expenses.add(new Expense(
                            rs.getInt("id"),
                            categoria,
                            rs.getDouble("value"),
                            rs.getString("created_at")
                    ));
                }
            }

        } catch (SQLException e) {
            System.out.println("Erro ao consultar gastos: " + e.getMessage());
        }

        return expenses;
    }

    /**
     * Converte o texto salvo no banco para o enum Category.
     * Se o valor salvo não corresponder a nenhum enum (ex: dados antigos
     * de antes da migração), cai em OUTROS em vez de lançar erro.
     */
    private Category parseCategory(String raw) {
        try {
            return Category.valueOf(raw);
        } catch (Exception e) {
            return Category.fromText(raw); // tenta interpretar texto livre antigo
        }
    }

    public boolean deleteExpense(int id) {
        String sql = "DELETE FROM expenses WHERE id = ?";

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            int linhasAfetadas = stmt.executeUpdate();
            return linhasAfetadas > 0;

        } catch (SQLException e) {
            System.out.println("Erro ao deletar gasto: " + e.getMessage());
            return false;
        }
    }

    public double getTotalExpenses() {
        String sql = "SELECT COALESCE(SUM(value), 0) AS total FROM expenses";

        try (Connection conn = Database.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                return rs.getDouble("total");
            }

        } catch (SQLException e) {
            System.out.println("Erro ao calcular total: " + e.getMessage());
        }

        return 0;
    }

    public List<String[]> getSummaryByCategory() {
        String sql = "SELECT category, SUM(value) AS total "
                + "FROM expenses "
                + "GROUP BY category "
                + "ORDER BY category";

        List<String[]> resumo = new ArrayList<>();

        try (Connection conn = Database.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Category categoria = parseCategory(rs.getString("category"));
                resumo.add(new String[]{
                        categoria.getLabel(),
                        String.valueOf(rs.getDouble("total"))
                });
            }

        } catch (SQLException e) {
            System.out.println("Erro ao gerar resumo: " + e.getMessage());
        }

        return resumo;
    }
}
