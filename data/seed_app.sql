-- Carga manual, exclusiva para ambientes de desenvolvimento com dados ficticios.
-- Execute depois que o backend criar as tabelas no schema app.
BEGIN;

-- Serializa execucoes concorrentes deste mesmo script.
SELECT pg_advisory_xact_lock(73482910, 1);

INSERT INTO app.filme (titulo, genero, ano)
SELECT dados.titulo, dados.genero, dados.ano
FROM (
    SELECT 'Filme ficticio MovieFlix ' || lpad(n::text, 2, '0') AS titulo,
           (ARRAY['Aventura', 'Comedia', 'Drama', 'Ficcao', 'Suspense'])[1 + (n - 1) % 5] AS genero,
           1990 + (n - 1) AS ano
    FROM generate_series(1, 30) AS serie(n)
) AS dados
WHERE NOT EXISTS (
    SELECT 1 FROM app.filme AS filme
    WHERE filme.titulo = dados.titulo
      AND filme.genero = dados.genero
      AND filme.ano = dados.ano
);

INSERT INTO app.usuario (nome, email, pais, idade)
SELECT dados.nome, dados.email, dados.pais, dados.idade
FROM (
    SELECT 'Usuario ficticio MovieFlix ' || lpad(n::text, 2, '0') AS nome,
           'movieflix-seed-' || lpad(n::text, 2, '0') || '@example.com' AS email,
           (ARRAY['Brasil', 'Portugal', 'Chile', 'Argentina', 'Uruguai'])[1 + (n - 1) % 5] AS pais,
           18 + (n - 1) AS idade
    FROM generate_series(1, 30) AS serie(n)
) AS dados
WHERE NOT EXISTS (
    SELECT 1 FROM app.usuario AS usuario
    WHERE usuario.nome = dados.nome
      AND usuario.email = dados.email
      AND usuario.pais = dados.pais
      AND usuario.idade = dados.idade
);

WITH filmes AS (
    SELECT serie.n, min(filme.id) AS id
    FROM generate_series(1, 30) AS serie(n)
    JOIN app.filme AS filme
      ON filme.titulo = 'Filme ficticio MovieFlix ' || lpad(serie.n::text, 2, '0')
     AND filme.genero = (ARRAY['Aventura', 'Comedia', 'Drama', 'Ficcao', 'Suspense'])[1 + (serie.n - 1) % 5]
     AND filme.ano = 1990 + (serie.n - 1)
    GROUP BY serie.n
),
usuarios AS (
    SELECT serie.n, min(usuario.id) AS id
    FROM generate_series(1, 30) AS serie(n)
    JOIN app.usuario AS usuario
      ON usuario.nome = 'Usuario ficticio MovieFlix ' || lpad(serie.n::text, 2, '0')
     AND usuario.email = 'movieflix-seed-' || lpad(serie.n::text, 2, '0') || '@example.com'
     AND usuario.pais = (ARRAY['Brasil', 'Portugal', 'Chile', 'Argentina', 'Uruguai'])[1 + (serie.n - 1) % 5]
     AND usuario.idade = 18 + (serie.n - 1)
    GROUP BY serie.n
),
avaliacoes AS (
    SELECT filmes.id AS filme_id, usuarios.id AS usuario_id,
           1 + (filmes.n + rodada.n - 2) % 5 AS nota,
           timestamp '2024-01-01 12:00:00'
               + (filmes.n - 1) * interval '1 day'
               + (rodada.n - 1) * interval '1 hour' AS data_avaliacao
    FROM filmes
    CROSS JOIN generate_series(1, 3) AS rodada(n)
    JOIN usuarios ON usuarios.n = 1 + (filmes.n + rodada.n - 2) % 30
)
INSERT INTO app.avaliacao (usuario_id, filme_id, nota, data_avaliacao)
SELECT dados.usuario_id, dados.filme_id, dados.nota, dados.data_avaliacao
FROM avaliacoes AS dados
WHERE NOT EXISTS (
    SELECT 1 FROM app.avaliacao AS avaliacao
    WHERE avaliacao.usuario_id = dados.usuario_id
      AND avaliacao.filme_id = dados.filme_id
      AND avaliacao.nota = dados.nota
      AND avaliacao.data_avaliacao = dados.data_avaliacao
);

COMMIT;
