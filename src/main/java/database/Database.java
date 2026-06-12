package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {
    private static final String URL = "jdbc:sqlite:financeiro.db";

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void initializeDatabase() {
        // A coluna "category" guarda o NOME do enum Category (ex: "ALIMENTACAO"),
        // não o texto livre que o usuário digitou. Isso garante que toda
        // categoria salva seja sempre uma das opções válidas do enum.
        String sql = "CREATE TABLE IF NOT EXISTS expenses (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "category TEXT NOT NULL, " +
                "value REAL NOT NULL, " +
                "created_at TEXT NOT NULL" +
                ");";

        try (Connection conn = connect();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            System.out.println("Banco de dados SQLite inicializado com sucesso.");
        } catch (SQLException e) {
            System.out.println("Erro ao criar banco: " + e.getMessage());
        }
    }
}