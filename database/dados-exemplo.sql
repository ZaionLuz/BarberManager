-- =====================================================================
--  BarberManager - Dados de exemplo (MySQL 8+)
--
--  Rode DEPOIS de database/barbermanager.sql.
--  Seguro: cada tabela só recebe os exemplos se estiver vazia, então rodar de
--  novo (ou rodar com dados reais já cadastrados) não duplica nem altera nada.
--
--  Como rodar:  mysql -u root -p < database/dados-exemplo.sql
-- =====================================================================

USE barbermanager;

INSERT INTO cliente (nome, telefone, email)
SELECT * FROM (
    SELECT 'João Silva' AS nome, '88999999999' AS telefone, 'joao.silva@email.com' AS email
    UNION ALL SELECT 'Pedro Henrique',  '88998887766', NULL
    UNION ALL SELECT 'Lucas Oliveira',  '85987654321', 'lucas.oliveira@email.com'
    UNION ALL SELECT 'Mateus Ferreira', '88996543210', NULL
    UNION ALL SELECT 'Rafael Costa',    '85991234567', 'rafael.costa@email.com'
) AS exemplos
WHERE NOT EXISTS (SELECT 1 FROM cliente);

INSERT INTO barbeiro (nome, telefone, especialidade, ativo)
SELECT * FROM (
    SELECT 'Carlos Mendes' AS nome, '88991112233' AS telefone, 'Degradê e navalhado' AS especialidade, TRUE AS ativo
    UNION ALL SELECT 'André Souza',  '88992223344', 'Barba e bigode',   TRUE
    UNION ALL SELECT 'Felipe Rocha', '88993334455', 'Cortes clássicos', TRUE
    UNION ALL SELECT 'Bruno Lima',   '88994445566', 'Coloração',        FALSE
) AS exemplos
WHERE NOT EXISTS (SELECT 1 FROM barbeiro);

INSERT INTO servico (nome, preco, duracao_minutos)
SELECT * FROM (
    SELECT 'Corte masculino' AS nome, 35.00 AS preco, 30 AS duracao_minutos
    UNION ALL SELECT 'Barba',          25.00, 20
    UNION ALL SELECT 'Corte + Barba',  55.00, 50
    UNION ALL SELECT 'Degradê',        40.00, 40
    UNION ALL SELECT 'Sobrancelha',    10.00, 10
    UNION ALL SELECT 'Pigmentação',    45.00, 45
) AS exemplos
WHERE NOT EXISTS (SELECT 1 FROM servico);

-- Agendamentos relativos à data em que o script for executado.
-- @dia1 e @dia2 são os próximos dias úteis (pulando domingo, quando a barbearia fecha).
-- Cliente, barbeiro e serviço são localizados por telefone/nome (não por número de id),
-- então funcionam mesmo se os ids da tabela forem diferentes.
SET @dia1 = DATE_ADD(CURDATE(), INTERVAL IF(DAYOFWEEK(DATE_ADD(CURDATE(), INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @dia2 = DATE_ADD(@dia1,     INTERVAL IF(DAYOFWEEK(DATE_ADD(@dia1,     INTERVAL 1 DAY)) = 1, 2, 1) DAY);

INSERT INTO agendamento (cliente_id, barbeiro_id, servico_id, data_hora, status, observacao)
SELECT c.id, b.id, s.id, x.data_hora, x.status, x.observacao
FROM (
    SELECT '88999999999' AS cliente_tel, '88991112233' AS barbeiro_tel, 'Corte masculino' AS servico_nome,
           TIMESTAMP(DATE_SUB(@dia1, INTERVAL 7 DAY), '09:00:00') AS data_hora,
           'CONCLUIDO' AS status, NULL AS observacao
    UNION ALL SELECT '88998887766', '88992223344', 'Barba',
           TIMESTAMP(DATE_SUB(@dia2, INTERVAL 7 DAY), '14:30:00'), 'CANCELADO', 'Cliente desmarcou por telefone'
    UNION ALL SELECT '85987654321', '88991112233', 'Corte + Barba',
           TIMESTAMP(@dia1, '10:00:00'), 'AGENDADO', NULL
    UNION ALL SELECT '88996543210', '88993334455', 'Degradê',
           TIMESTAMP(@dia1, '15:00:00'), 'AGENDADO', 'Primeira visita'
    UNION ALL SELECT '85991234567', '88992223344', 'Barba',
           TIMESTAMP(@dia2, '11:00:00'), 'AGENDADO', NULL
) AS x
JOIN cliente  c ON c.telefone = x.cliente_tel
JOIN barbeiro b ON b.telefone = x.barbeiro_tel
JOIN servico  s ON s.nome     = x.servico_nome
WHERE NOT EXISTS (SELECT 1 FROM agendamento);
