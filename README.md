<p align="center">
  <img src="docs/banner.svg" alt="BarberManager: controle de clientes, barbeiros, serviços e agendamentos em um só lugar." width="100%" />
</p>

Aplicativo desktop para gestão de barbearia, feito em **Java 21 com JavaFX** e **MySQL**. Projeto da disciplina de Linguagem de Programação 2 (LP2).

## O que o sistema faz

| Módulo | O que permite |
| --- | --- |
| **Clientes** | Cadastrar, editar e excluir clientes, com telefone (DDD incluso) único e e-mail opcional, e consultar o **histórico de atendimentos** de cada um (quantos, quanto gastou, último atendimento) |
| **Barbeiros** | Cadastrar profissionais e especialidades, e **ativar ou inativar** quem atende |
| **Serviços** | Montar o catálogo com preço e duração de cada serviço |
| **Agendamentos** | Agendar atendimentos, cancelar, concluir e acompanhar os agendados ativos |
| **Relatórios** | Faturamento, ticket médio e atendimentos de qualquer período, com detalhamento **por barbeiro** e **por serviço** |

O sistema abre numa tela inicial e segue para um painel administrativo com a navegação entre os módulos. O rodapé do painel mostra o estado real da conexão com o banco. O faturamento dos relatórios considera apenas atendimentos **concluídos**.

## Regras de negócio

As regras ficam na camada de serviço e valem para qualquer tela que use o sistema:

- **Agendamento:** a barbearia funciona de segunda a sábado, das 08:00 às 20:00, e o serviço inteiro precisa caber nesse horário. Não dá para agendar no passado, nem com barbeiro inativo, nem em horário que se choque com outro atendimento do mesmo barbeiro (a duração de cada serviço entra na conta).
- **Status:** só agendamentos `AGENDADO` podem ser editados, cancelados ou concluídos, e um atendimento que ainda não começou não pode ser concluído.
- **Clientes:** nome de 3 a 100 caracteres, telefone com 10 ou 11 dígitos sem repetição e e-mail opcional com formato válido.
- **Serviços:** nome único, preço maior que zero (aceita `35`, `35,50` ou `35.50`) e duração entre 5 e 240 minutos.
- **Integridade:** cliente ou serviço que já tem agendamentos não é excluído, e barbeiro com histórico é **inativado** em vez de apagado, para preservar o histórico.
- **Histórico financeiro:** o preço do serviço fica registrado no agendamento, então reajustar um serviço não altera o faturamento passado, e atendimento concluído não pode ser excluído.

## Arquitetura

O projeto é organizado em camadas, cada uma com uma responsabilidade:

<p align="center">
  <img src="docs/arquitetura.svg" alt="Fluxo em camadas: telas FXML, controllers, services, DAOs com JDBC e banco MySQL." width="100%" />
</p>

```text
BarberManager
├── database/barbermanager.sql     # estrutura das tabelas (seguro: nunca apaga dados)
├── database/dados-exemplo.sql     # dados de exemplo (só entram se as tabelas estiverem vazias)
├── docs/                          # imagens deste README
├── pom.xml
└── src/main
    ├── java/com/barbermanager
    │   ├── MainApp.java               # inicialização da aplicação (único ponto de entrada)
    │   ├── controller/                # ações das telas
    │   ├── service/                   # regras de negócio e validações
    │   ├── dao/ (+ jdbc/)             # interfaces e implementação JDBC
    │   ├── database/                  # ConnectionFactory
    │   ├── model/                     # entidades
    │   └── exception/                 # exceções de domínio
    └── resources/view/                # telas em FXML
```

## Modelo de dados

```mermaid
erDiagram
    CLIENTE ||--o{ AGENDAMENTO : faz
    BARBEIRO ||--o{ AGENDAMENTO : atende
    SERVICO ||--o{ AGENDAMENTO : "é realizado em"

    CLIENTE {
        int id PK
        varchar nome
        varchar telefone UK
        varchar email
    }
    BARBEIRO {
        int id PK
        varchar nome
        varchar telefone
        varchar especialidade
        boolean ativo
    }
    SERVICO {
        int id PK
        varchar nome UK
        decimal preco
        int duracao_minutos
    }
    AGENDAMENTO {
        int id PK
        int cliente_id FK
        int barbeiro_id FK
        int servico_id FK
        datetime data_hora
        enum status
        varchar observacao
    }
```

O script [`database/barbermanager.sql`](database/barbermanager.sql) cria as tabelas, com chaves estrangeiras, restrições e índices. Ele só cria o que ainda não existe, então pode ser executado quantas vezes quiser sem perder dados. O script [`database/dados-exemplo.sql`](database/dados-exemplo.sql) é opcional e carrega clientes, barbeiros, serviços e agendamentos de exemplo, apenas nas tabelas que estiverem vazias.

## Como rodar

Requisitos: **JDK 21**, **Maven** e **MySQL 8+**.

1. Crie o banco e, se quiser, carregue os dados de exemplo (nenhum dos scripts apaga dados existentes):

   ```bash
   mysql -u root -p < database/barbermanager.sql
   mysql -u root -p < database/dados-exemplo.sql   # opcional
   ```

2. Configure a conexão. Sem nenhuma configuração, o sistema usa `localhost:3306`, o banco `barbermanager` e o usuário `root` sem senha, o que serve **apenas para desenvolvimento** (o log avisa quando isso acontece). Para uso real, copie `barbermanager.properties.example` para `barbermanager.properties` (arquivo ignorado pelo Git, a senha nunca vai para o repositório) e preencha `db.url`, `db.user` e `db.password`. Se preferir, use variáveis de ambiente, que têm prioridade sobre o arquivo:

   ```bash
   export DB_PASSWORD="sua_senha"          # Linux/macOS
   $env:DB_PASSWORD = "sua_senha"          # Windows (PowerShell)
   ```

3. Execute:

   ```bash
   mvn javafx:run
   ```

## Testes

As regras de negócio (validações, conflito de horário, horário de funcionamento, status dos agendamentos, exclusões protegidas) têm testes automatizados com JUnit 5. Eles usam DAOs em memória, então não precisam de MySQL:

```bash
mvn test
```

## Tratamento de erros

- Erros esperados (dado inválido, horário ocupado, registro em uso) viram mensagens claras para o usuário, sem detalhes técnicos de SQL.
- Falhas inesperadas e detalhes técnicos de banco vão para o log; a tela mostra uma mensagem genérica.
- O log também é gravado em arquivo (`logs/barbermanager-0.log`, com rotação de 1 MB e até 5 arquivos). A senha do banco nunca é registrada.
- Se a tela inicial não carregar, o usuário recebe um aviso claro em vez de uma janela que simplesmente não abre.
- **Sem horário duplicado:** a checagem de conflito e a gravação do agendamento acontecem na mesma transação, com o barbeiro travado no banco. Mesmo com duas máquinas agendando ao mesmo tempo, só uma consegue o horário; a outra recebe a mensagem de conflito.
- Todo acesso ao banco roda em segundo plano, com o botão bloqueado durante a operação, então a janela não congela se o MySQL estiver lento ou desligado (a conexão desiste em 5 segundos).

## Tecnologias

| | |
| --- | --- |
| Linguagem | Java 21 |
| Interface | JavaFX 21 (controles e FXML) |
| Banco de dados | MySQL 8, com `mysql-connector-j` 8.4 e JDBC |
| Build e testes | Maven e JUnit 5 |
| Padrões | MVC em camadas, DAO e Factory (`DAOFactory`) |

## Equipe

- **Zaion Araújo** ([@ZaionLuz](https://github.com/ZaionLuz)): telas em JavaFX, integração entre as camadas e organização do projeto.
- **Guilherme** ([@zeguii](https://github.com/zeguii)): camada de persistência e regras de negócio.
