-- =====================================================================
--  BarberManager - Script do banco de dados (MySQL 8+)
--  DDL: estrutura das tabelas | DML: dados iniciais
--  Como rodar: abra no MySQL Workbench e execute tudo (raio ⚡),
--  ou no terminal:  mysql -u root -p < database/barbermanager.sql
--  ATENÇÃO: recria o banco do zero (apaga os dados existentes).
-- =====================================================================

DROP DATABASE IF EXISTS barbermanager;
CREATE DATABASE barbermanager
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE barbermanager;

-- ---------------------------------------------------------------------
--  DDL
-- ---------------------------------------------------------------------

CREATE TABLE cliente (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    nome          VARCHAR(100) NOT NULL,
    telefone      VARCHAR(11)  NOT NULL,
    email         VARCHAR(120) NULL,
    criado_em     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_cliente_telefone UNIQUE (telefone)
);

CREATE TABLE barbeiro (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    nome          VARCHAR(100) NOT NULL,
    telefone      VARCHAR(11)  NOT NULL,
    especialidade VARCHAR(80)  NULL,
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE servico (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    nome            VARCHAR(80)   NOT NULL,
    preco           DECIMAL(10,2) NOT NULL,
    duracao_minutos INT           NOT NULL,
    CONSTRAINT uk_servico_nome   UNIQUE (nome),
    CONSTRAINT ck_servico_preco  CHECK (preco > 0),
    CONSTRAINT ck_servico_duracao CHECK (duracao_minutos BETWEEN 5 AND 240)
);

CREATE TABLE agendamento (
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

-- ---------------------------------------------------------------------
--  DML - dados iniciais
-- ---------------------------------------------------------------------

INSERT INTO cliente (nome, telefone, email) VALUES
    ('João Silva',        '88999999999', 'joao.silva@email.com'),
    ('Pedro Henrique',    '88998887766', NULL),
    ('Lucas Oliveira',    '85987654321', 'lucas.oliveira@email.com'),
    ('Mateus Ferreira',   '88996543210', NULL),
    ('Rafael Costa',      '85991234567', 'rafael.costa@email.com');

INSERT INTO barbeiro (nome, telefone, especialidade, ativo) VALUES
    ('Carlos Mendes',  '88991112233', 'Degradê e navalhado', TRUE),
    ('André Souza',    '88992223344', 'Barba e bigode',      TRUE),
    ('Felipe Rocha',   '88993334455', 'Cortes clássicos',    TRUE),
    ('Bruno Lima',     '88994445566', 'Coloração',           FALSE);

INSERT INTO servico (nome, preco, duracao_minutos) VALUES
    ('Corte masculino',        35.00, 30),
    ('Barba',                  25.00, 20),
    ('Corte + Barba',          55.00, 50),
    ('Degradê',                40.00, 40),
    ('Sobrancelha',            10.00, 10),
    ('Pigmentação',            45.00, 45);

-- Agendamentos relativos à data em que o script for executado.
-- @dia1 e @dia2 são os próximos dias úteis (pulando domingo, quando a barbearia fecha).
SET @dia1 = DATE_ADD(CURDATE(), INTERVAL IF(DAYOFWEEK(DATE_ADD(CURDATE(), INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @dia2 = DATE_ADD(@dia1,     INTERVAL IF(DAYOFWEEK(DATE_ADD(@dia1,     INTERVAL 1 DAY)) = 1, 2, 1) DAY);

INSERT INTO agendamento (cliente_id, barbeiro_id, servico_id, data_hora, status, observacao) VALUES
    (1, 1, 1, TIMESTAMP(DATE_SUB(@dia1, INTERVAL 7 DAY), '09:00:00'), 'CONCLUIDO', NULL),
    (2, 2, 2, TIMESTAMP(DATE_SUB(@dia2, INTERVAL 7 DAY), '14:30:00'), 'CANCELADO', 'Cliente desmarcou por telefone'),
    (3, 1, 3, TIMESTAMP(@dia1, '10:00:00'), 'AGENDADO', NULL),
    (4, 3, 4, TIMESTAMP(@dia1, '15:00:00'), 'AGENDADO', 'Primeira visita'),
    (5, 2, 2, TIMESTAMP(@dia2, '11:00:00'), 'AGENDADO', NULL);
