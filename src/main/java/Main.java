import chatbot.Chatbot;
import database.Database;

/**
 * Ponto de entrada do programa.
 *
 * O método main() é sempre o primeiro a ser executado em Java.
 * Aqui fazemos duas coisas antes de iniciar o chatbot:
 *  1. Inicializar o banco de dados (criar o arquivo e a tabela, se ainda não existirem)
 *  2. Criar e iniciar o Chatbot
 */
public class Main {

    public static void main(String[] args) {
        // Passo 1: garante que o banco de dados e a tabela existam
        Database.initializeDatabase();

        // Passo 2: cria o chatbot e entra no loop de conversa
        Chatbot chatbot = new Chatbot();
        chatbot.iniciar();
    }
}