BEGIN;

CREATE OR REPLACE VIEW mart.media_por_genero AS
SELECT
    filme.genero,
    COUNT(*) AS qtd_avaliacoes,
    ROUND(AVG(avaliacao.nota)::numeric, 2) AS media_nota
FROM dw.fato_avaliacao AS avaliacao
JOIN dw.dim_filme AS filme ON filme.filme_id = avaliacao.filme_id
GROUP BY filme.genero
ORDER BY media_nota DESC;

CREATE OR REPLACE VIEW mart.ranking_filmes AS
WITH resultados AS (
    SELECT
        filme.filme_id,
        filme.titulo,
        filme.genero,
        COUNT(*) AS qtd_avaliacoes,
        ROUND(AVG(avaliacao.nota)::numeric, 2) AS media_nota
    FROM dw.fato_avaliacao AS avaliacao
    JOIN dw.dim_filme AS filme ON filme.filme_id = avaliacao.filme_id
    GROUP BY filme.filme_id, filme.titulo, filme.genero
    HAVING COUNT(*) >= 2
)
SELECT
    RANK() OVER (ORDER BY media_nota DESC, qtd_avaliacoes DESC) AS posicao,
    titulo,
    genero,
    qtd_avaliacoes,
    media_nota
FROM resultados
ORDER BY posicao;

CREATE OR REPLACE VIEW mart.avaliacoes_por_pais AS
SELECT
    usuario.pais,
    COUNT(*) AS qtd_avaliacoes,
    ROUND(AVG(avaliacao.nota)::numeric, 2) AS media_nota
FROM dw.fato_avaliacao AS avaliacao
JOIN dw.dim_usuario AS usuario ON usuario.usuario_id = avaliacao.usuario_id
GROUP BY usuario.pais
ORDER BY qtd_avaliacoes DESC;

CREATE OR REPLACE VIEW mart.genero_por_faixa_etaria AS
SELECT
    usuario.faixa_etaria,
    filme.genero,
    COUNT(*) AS qtd_avaliacoes,
    ROUND(AVG(avaliacao.nota)::numeric, 2) AS media_nota
FROM dw.fato_avaliacao AS avaliacao
JOIN dw.dim_usuario AS usuario ON usuario.usuario_id = avaliacao.usuario_id
JOIN dw.dim_filme AS filme ON filme.filme_id = avaliacao.filme_id
GROUP BY usuario.faixa_etaria, filme.genero
ORDER BY usuario.faixa_etaria, qtd_avaliacoes DESC;

CREATE OR REPLACE VIEW mart.media_por_decada AS
SELECT
    filme.decada,
    COUNT(*) AS qtd_avaliacoes,
    ROUND(AVG(avaliacao.nota)::numeric, 2) AS media_nota
FROM dw.fato_avaliacao AS avaliacao
JOIN dw.dim_filme AS filme ON filme.filme_id = avaliacao.filme_id
GROUP BY filme.decada
ORDER BY filme.decada;

COMMIT;
