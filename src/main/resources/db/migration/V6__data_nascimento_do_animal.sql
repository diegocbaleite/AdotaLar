-- A idade gravada envelhecia com o tempo; a data de nascimento (aproximada) não.
ALTER TABLE animal ADD COLUMN data_nascimento DATE;

UPDATE animal SET data_nascimento = (CURRENT_DATE - idade * INTERVAL '1 year')::date;

ALTER TABLE animal ALTER COLUMN data_nascimento SET NOT NULL;
ALTER TABLE animal DROP COLUMN idade;
