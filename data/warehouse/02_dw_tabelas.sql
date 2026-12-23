CREATE TABLE IF NOT EXISTS dw.dim_filme (
    filme_id     BIGINT PRIMARY KEY,
    titulo       VARCHAR(200) NOT NULL,
    genero       VARCHAR(50)  NOT NULL,
    ano          INT          NOT NULL,
    decada       INT          NOT NULL
);

CREATE TABLE IF NOT EXISTS dw.dim_usuario (
    usuario_id   BIGINT PRIMARY KEY,
    pais         VARCHAR(60)  NOT NULL,
    idade        INT          NOT NULL,
    faixa_etaria VARCHAR(10)  NOT NULL
);

CREATE TABLE IF NOT EXISTS dw.fato_avaliacao (
    avaliacao_id   BIGINT PRIMARY KEY,
    usuario_id     BIGINT   NOT NULL REFERENCES dw.dim_usuario (usuario_id),
    filme_id       BIGINT   NOT NULL REFERENCES dw.dim_filme (filme_id),
    nota           SMALLINT NOT NULL CHECK (nota BETWEEN 1 AND 5),
    data_avaliacao DATE     NOT NULL
);
