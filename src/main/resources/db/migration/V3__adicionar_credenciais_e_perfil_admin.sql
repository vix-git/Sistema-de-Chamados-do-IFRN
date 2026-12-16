ALTER TABLE usuarios
    ADD COLUMN senha VARCHAR(60),
    ADD COLUMN ativo BOOLEAN NOT NULL DEFAULT FALSE,
    DROP CONSTRAINT ck_usuarios_tipo,
    DROP CONSTRAINT ck_usuarios_setor_tecnico;

ALTER TABLE usuarios
    ADD CONSTRAINT ck_usuarios_tipo CHECK (tipo IN ('SOLICITANTE', 'TECNICO', 'ADMIN')),
    ADD CONSTRAINT ck_usuarios_setor_tecnico CHECK (
        (tipo = 'TECNICO' AND setor_id IS NOT NULL)
        OR (tipo IN ('SOLICITANTE', 'ADMIN') AND setor_id IS NULL)
    ),
    ADD CONSTRAINT ck_usuarios_senha_bcrypt CHECK (
        (senha IS NULL OR senha ~ '^[$]2[aby][$][0-9]{2}[$][./A-Za-z0-9]{53}$')
        AND (NOT ativo OR senha IS NOT NULL)
    );
