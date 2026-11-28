CREATE TABLE usuario_roles (
    usuario_id  integer     NOT NULL,
    rol         varchar(20) NOT NULL CHECK (rol IN ('ADMIN','TECNICO','COMERCIAL','GESTOR')),
    PRIMARY KEY (usuario_id, rol),
    CONSTRAINT fk_usuario_roles FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE
);

INSERT INTO usuario_roles (usuario_id, rol)
SELECT id, rol FROM usuario WHERE rol IS NOT NULL;

ALTER TABLE usuario DROP COLUMN rol;
