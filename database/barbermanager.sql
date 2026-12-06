-- =====================================================================
--  BarberManager - Estrutura do banco de dados (MySQL 8+)
--
--  Seguro para rodar quantas vezes quiser: só cria o que ainda não existe
--  e NUNCA apaga dados. Para carregar dados de exemplo, rode depois
--  database/dados-exemplo.sql.
--
--  Como rodar: abra no MySQL Workbench e execute tudo (raio),
--  ou no terminal:  mysql -u root -p < database/barbermanager.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS barbermanager
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE barbermanager;

CREATE TABLE IF NOT EXISTS cliente (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    nome          VARCHAR(100) NOT NULL,
    telefone      VARCHAR(11)  NOT NULL,
    email         VARCHAR(120) NULL,
    criado_em     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_cliente_telefone UNIQUE (telefone)
);

CREATE TABLE IF NOT EXISTS barbeiro (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    nome          VARCHAR(100) NOT NULL,
    telefone      VARCHAR(11)  NOT NULL,
    especialidade VARCHAR(80)  NULL,
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS servico (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    nome            VARCHAR(80)   NOT NULL,
    preco           DECIMAL(10,2) NOT NULL,
    duracao_minutos INT           NOT NULL,
    CONSTRAINT uk_servico_nome   UNIQUE (nome),
    CONSTRAINT ck_servico_preco  CHECK (preco > 0),
    CONSTRAINT ck_servico_duracao CHECK (duracao_minutos BETWEEN 5 AND 240)
);

CREATE TABLE IF NOT EXISTS agendamento (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    cliente_id   INT          NOT NULL,
    barbeiro_id  INT          NOT NULL,
    servico_id   INT          NOT NULL,
    data_hora    DATETIME     NOT NULL,
    status       ENUM('AGENDADO', 'CONCLUIDO', 'CANCELADO') NOT NULL DEFAULT 'AGENDADO',
    observacao   VARCHAR(255) NULL,
    criado_em    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- RESTRICT: impede apagar cliente/barbeiro/serviço que tenha agendamentos
    CONSTRAINT fk_agendamento_cliente  FOREIGN KEY (cliente_id)  REFERENCES cliente(id)  ON DELETE RESTRICT,
    CONSTRAINT fk_agendamento_barbeiro FOREIGN KEY (barbeiro_id) REFERENCES barbeiro(id) ON DELETE RESTRICT,
    CONSTRAINT fk_agendamento_servico  FOREIGN KEY (servico_id)  REFERENCES servico(id)  ON DELETE RESTRICT,
    INDEX idx_agendamento_barbeiro_data (barbeiro_id, data_hora),
    INDEX idx_agendamento_data (data_hora)
);
