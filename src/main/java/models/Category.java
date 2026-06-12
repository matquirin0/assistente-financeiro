package models;

/**
 * Enum com as categorias gerais de gastos.
 *
 * Usar um ENUM garante que toda categoria salva no banco seja sempre
 * uma das opções pré-definidas, evitando erros de digitação ou
 * categorias inventadas pela IA (ex: "gas", "gasolina", "combustivel"
 * todas significando a mesma coisa).
 *
 * Cada categoria tem uma "chave" (usada no banco de dados) e um
 * "rótulo" (texto bonito mostrado ao usuário).
 */
public enum Category {
    CONTAS("Contas"),
    ALIMENTACAO("Alimentação"),
    TRANSPORTE("Transporte"),
    SAUDE("Saúde"),
    LAZER("Lazer"),
    EDUCACAO("Educação"),
    COMPRAS("Compras"),
    OUTROS("Outros");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Converte um texto (vindo da IA ou do usuário) para a Category correspondente.
     * Aceita variações de escrita e mapeia sinônimos comuns.
     * Se nada bater, retorna OUTROS — assim NUNCA falha por categoria desconhecida.
     */
    public static Category fromText(String text) {
        if (text == null || text.isBlank()) return OUTROS;

        String t = text.trim().toLowerCase();

        // remove acentos para facilitar a comparação
        t = t.replace("á", "a").replace("ã", "a").replace("â", "a")
             .replace("é", "e").replace("ê", "e")
             .replace("í", "i")
             .replace("ó", "o").replace("õ", "o").replace("ô", "o")
             .replace("ú", "u")
             .replace("ç", "c");

        switch (t) {
            case "contas":
            case "conta":
            case "boleto":
            case "boletos":
            case "agua":
            case "luz":
            case "energia":
            case "internet":
            case "aluguel":
                return CONTAS;

            case "alimentacao":
            case "alimentação":
            case "comida":
            case "mercado":
            case "supermercado":
            case "restaurante":
            case "lanche":
            case "padaria":
                return ALIMENTACAO;

            case "transporte":
            case "gasolina":
            case "combustivel":
            case "uber":
            case "onibus":
            case "passagem":
            case "carro":
                return TRANSPORTE;

            case "saude":
            case "saúde":
            case "remedio":
            case "farmacia":
            case "medico":
            case "consulta":
            case "plano de saude":
                return SAUDE;

            case "lazer":
            case "diversao":
            case "cinema":
            case "viagem":
            case "show":
            case "jogo":
            case "jogos":
                return LAZER;

            case "educacao":
            case "educação":
            case "curso":
            case "faculdade":
            case "livro":
            case "livros":
            case "escola":
                return EDUCACAO;

            case "compras":
            case "roupa":
            case "roupas":
            case "eletronico":
            case "eletronicos":
                return COMPRAS;

            default:
                return OUTROS;
        }
    }
}
