ALTER TABLE usuario ADD COLUMN IF NOT EXISTS perfil VARCHAR(20) DEFAULT 'USUARIO' NOT NULL;
-- Incrementada na troca de senha para invalidar sessões emitidas antes dela.
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS sessao_versao INTEGER DEFAULT 0 NOT NULL;

ALTER TABLE animal ADD COLUMN IF NOT EXISTS foto_objeto VARCHAR(100);

ALTER TABLE adocao ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'PENDENTE' NOT NULL;
ALTER TABLE adocao ADD COLUMN IF NOT EXISTS versao BIGINT DEFAULT 0 NOT NULL;
-- Preenchidas apenas em registros ativos: UNIQUE ignora NULL, o que garante as regras
-- no próprio banco e mantém o histórico de registros encerrados.
ALTER TABLE adocao ADD COLUMN IF NOT EXISTS animal_aprovado BIGINT;
ALTER TABLE adocao ADD COLUMN IF NOT EXISTS solicitacao_ativa VARCHAR(40);

UPDATE adocao SET status = 'APROVADA' WHERE aprovado = TRUE;

-- Dados antigos podem violar as novas regras: mantém o registro mais antigo e encerra os demais.
UPDATE adocao SET status = 'DESFEITA'
WHERE status = 'APROVADA'
  AND id_adocao NOT IN (SELECT MIN(id_adocao) FROM adocao WHERE status = 'APROVADA' GROUP BY id_animal);

UPDATE adocao SET status = 'RECUSADA'
WHERE status = 'PENDENTE'
  AND id_animal IN (SELECT id_animal FROM adocao WHERE status = 'APROVADA');

UPDATE adocao SET status = 'CANCELADA'
WHERE status = 'PENDENTE'
  AND id_adocao NOT IN (SELECT MIN(id_adocao) FROM adocao WHERE status = 'PENDENTE' GROUP BY id_usuario, id_animal);

UPDATE adocao SET animal_aprovado = id_animal WHERE status = 'APROVADA';
UPDATE adocao
SET solicitacao_ativa = CAST(id_usuario AS VARCHAR(19)) || ':' || CAST(id_animal AS VARCHAR(19))
WHERE status IN ('PENDENTE', 'APROVADA');

ALTER TABLE adocao DROP COLUMN aprovado;
ALTER TABLE adocao ADD CONSTRAINT uk_adocao_animal_aprovado UNIQUE (animal_aprovado);
ALTER TABLE adocao ADD CONSTRAINT uk_adocao_solicitacao_ativa UNIQUE (solicitacao_ativa);

CREATE INDEX IF NOT EXISTS idx_adocao_usuario ON adocao (id_usuario);
CREATE INDEX IF NOT EXISTS idx_adocao_animal ON adocao (id_animal);
CREATE INDEX IF NOT EXISTS idx_adocao_status ON adocao (status);
CREATE INDEX IF NOT EXISTS idx_animal_status ON animal (status);
CREATE INDEX IF NOT EXISTS idx_animal_abrigo ON animal (id_abrigo);
