# Assistente Financeiro 💰

Um chatbot de terminal, em Java, que conversa com você em português e usa uma
IA local (Ollama + Qwen2.5) para entender o que você quer fazer com seus gastos.
Tudo é salvo em um banco de dados SQLite simples (`financeiro.db`).

## O que ele faz

- **Registrar gastos por conversa**, incluindo VÁRIOS gastos na mesma frase.
  Exemplo:
  > "Gastei 100 reais de gasolina, 20 reais de pão no mercado e 15 reais de leite"

  O assistente entende que isso são **2 gastos diferentes**:
  - Transporte: R$ 100,00 (gasolina)
  - Alimentação: R$ 35,00 (pão + leite, somados na mesma categoria)

- **Categorias fixas e organizadas**, definidas em um `enum` (`Category`), com 8 opções:
  - Contas
  - Alimentação
  - Transporte
  - Saúde
  - Lazer
  - Educação
  - Compras
  - Outros

  A IA não inventa mais categorias aleatórias — ela escolhe sempre uma destas,
  e o programa ainda traduz sinônimos comuns (ex: "gasolina", "uber" e "ônibus"
  caem automaticamente em "Transporte").

- **Consultar gastos por período**, sem precisar lembrar o ID:
  > "Quanto gastei entre 01/05 e 10/05?"
  > "O que eu gastei em maio?"

- **Listar todos os gastos**, ver o **total geral** e ver um **resumo por categoria**.

- **Apagar um gasto** pelo ID, quando você sabe qual quer remover.

- **Confirmação real de salvamento**: se por algum motivo o gasto não puder ser
  salvo no banco de dados, o assistente AVISA CLARAMENTE com uma mensagem de
  erro (⚠️) em vez de dizer "registrado" e o gasto simplesmente desaparecer.

## Como usar

1. Tenha o [Ollama](https://ollama.com) instalado e rodando, com o modelo `qwen2.5`:
   ```
   ollama run qwen2.5
   ```
2. Compile e execute o projeto (Maven ou sua IDE).
3. Converse normalmente no terminal, por exemplo:
   - "Gastei 50 reais no mercado"
   - "Gastei 100 de gasolina e 30 de remédio"
   - "Quanto gastei essa semana?"
   - "Gastos de 2025-05-01 até 2025-05-31"
   - "Qual o total gasto?"
   - "Resumo por categoria"
   - "Deletar o gasto 5"
4. Digite `sair` para encerrar.

## Estrutura do projeto

```
src/main/java/
├── Main.java              → inicia o banco e o chatbot
├── chatbot/Chatbot.java    → conversa com a IA e interpreta os comandos
├── tools/ExpenseTools.java → camada que valida e formata respostas
├── dao/ExpenseDAO.java      → acesso ao banco SQLite
├── models/Expense.java      → representa um gasto
├── models/Category.java     → enum com as categorias válidas
└── database/Database.java   → criação/conexão do banco SQLite
```

## Tecnologias

- Java
- SQLite (via JDBC)
- Ollama + Qwen2.5 (IA local, via biblioteca `ollama4j`)
# assistente-financeiro
