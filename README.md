# BarberManager

Aplicativo desktop para gestão de barbearia, feito em **Java 21 com JavaFX**. Projeto da disciplina de Linguagem de Programação 2 (LP2).

## O que o projeto faz

- Cadastro e listagem de clientes (nome e telefone)
- Tela principal com navegação e um painel (dashboard)
- Persistência em banco **MySQL** via JDBC

## Tecnologias

Java 21 · JavaFX (controls e FXML) · Maven · MySQL (`mysql-connector-j` 8.4)

## Arquitetura

O código é separado em camadas:

| Camada | Pasta | Responsabilidade |
| --- | --- | --- |
| Telas | `src/main/resources/view/*.fxml` | Layout das telas em FXML |
| Controller | `com/barbermanager/controller` | Recebe as ações da interface |
| Service | `com/barbermanager/service` | Regras de negócio |
| DAO | `com/barbermanager/dao` | Acesso ao banco (`ClienteDAO`) |
| Database | `com/barbermanager/database` | Conexão (`ConnectionFactory`) e testes manuais de conexão e listagem |
| Model | `model` | Entidade `Cliente` |

## Como rodar

Requisitos: **JDK 21**, **Maven** e um servidor **MySQL** local.

1. Crie o banco e a tabela (esquema mínimo usado pelo `ClienteDAO`):

   ```sql
   CREATE DATABASE barbermanager;
   USE barbermanager;
   CREATE TABLE cliente (
     id INT AUTO_INCREMENT PRIMARY KEY,
     nome VARCHAR(100) NOT NULL,
     telefone VARCHAR(20)
   );
   ```

2. Informe a senha do MySQL por variável de ambiente. A conexão usa `localhost:3306`, o banco `barbermanager` e o usuário `root`, e a senha não fica no código:

   ```bash
   export DB_PASSWORD="sua_senha"          # Linux/macOS
   $env:DB_PASSWORD = "sua_senha"          # Windows (PowerShell)
   ```

3. Execute:

   ```bash
   mvn javafx:run
   ```

## Autor

Zaion Araújo · [github.com/ZaionLuz](https://github.com/ZaionLuz)
