import os
from pathlib import Path

import pandas as pd
from sqlalchemy import create_engine, text


LAKE = Path(__file__).resolve().parent.parent / "lake"
DW_URL_PADRAO = "postgresql+psycopg2://movieflix:movieflix@localhost:5432/movieflix"


def ler_csv(nome, colunas):
    dados = pd.read_csv(LAKE / nome, dtype=str, keep_default_na=False)
    ausentes = set(colunas) - set(dados.columns)
    if ausentes:
        raise ValueError(f"{nome}: colunas ausentes: {', '.join(sorted(ausentes))}")
    return dados


def descartar(dados, invalido, relatorio, motivo):
    invalido = invalido.fillna(True)
    relatorio[motivo] = int(invalido.sum())
    return dados.loc[~invalido].copy()


def inteiro(serie):
    numero = pd.to_numeric(serie, errors="coerce")
    return numero.where(numero.notna() & (numero % 1 == 0))


def limpar_filmes(dados):
    relatorio = {}
    dados = dados.copy()
    dados["titulo"] = dados["titulo"].str.strip()
    dados["genero"] = dados["genero"].str.strip()
    dados["movie_id"] = inteiro(dados["movie_id"])
    dados["ano"] = inteiro(dados["ano"])
    dados = descartar(dados, dados["movie_id"].isna() | (dados["movie_id"] <= 0),
                      relatorio, "movie_id invalido")
    dados = descartar(dados, dados["titulo"].isna() | dados["titulo"].eq("")
                      | dados["genero"].isna() | dados["genero"].eq("")
                      | ~dados["ano"].between(1888, 2100), relatorio, "campos invalidos")
    dados = descartar(dados, dados.duplicated("movie_id"), relatorio, "movie_id duplicado")
    dados["movie_id"] = dados["movie_id"].astype("int64")
    dados["ano"] = dados["ano"].astype("int64")
    dados["decada"] = (dados["ano"] // 10) * 10
    return dados.rename(columns={"movie_id": "filme_id"})[
        ["filme_id", "titulo", "genero", "ano", "decada"]
    ], relatorio


def limpar_usuarios(dados):
    relatorio = {}
    dados = dados.copy()
    dados["pais"] = dados["pais"].str.strip()
    dados["user_id"] = inteiro(dados["user_id"])
    dados["idade"] = inteiro(dados["idade"])
    dados = descartar(dados, dados["user_id"].isna() | (dados["user_id"] <= 0)
                      | dados["pais"].isna() | dados["pais"].eq("")
                      | ~dados["idade"].between(1, 120), relatorio, "campos invalidos")
    dados = descartar(dados, dados.duplicated("user_id"), relatorio, "user_id duplicado")
    dados["user_id"] = dados["user_id"].astype("int64")
    dados["idade"] = dados["idade"].astype("int64")
    dados["faixa_etaria"] = pd.cut(
        dados["idade"], bins=[0, 17, 24, 34, 44, 59, 120],
        labels=["<18", "18-24", "25-34", "35-44", "45-59", "60+"],
    ).astype(str)
    return dados.rename(columns={"user_id": "usuario_id"})[
        ["usuario_id", "pais", "idade", "faixa_etaria"]
    ], relatorio


def limpar_avaliacoes(dados, filmes, usuarios):
    relatorio = {}
    dados = dados.copy()
    for coluna in ("rating_id", "user_id", "movie_id", "nota"):
        dados[coluna] = inteiro(dados[coluna])
    dados["data_avaliacao"] = pd.to_datetime(
        dados["data_avaliacao"], errors="coerce", format="mixed", utc=True
    )
    invalido = (dados["rating_id"].isna() | (dados["rating_id"] <= 0)
                | dados["user_id"].isna() | dados["movie_id"].isna()
                | ~dados["nota"].between(1, 5) | dados["data_avaliacao"].isna())
    dados = descartar(dados, invalido, relatorio, "campos invalidos")
    dados = descartar(dados, ~dados["user_id"].isin(usuarios["usuario_id"])
                      | ~dados["movie_id"].isin(filmes["filme_id"]),
                      relatorio, "referencia inexistente")
    dados = dados.sort_values(["data_avaliacao", "rating_id"], kind="stable", ascending=False)
    dados = descartar(dados, dados.duplicated(["user_id", "movie_id"]),
                      relatorio, "avaliacao antiga do mesmo par")
    dados = descartar(dados, dados.duplicated("rating_id"), relatorio, "rating_id duplicado")
    for coluna in ("rating_id", "user_id", "movie_id", "nota"):
        dados[coluna] = dados[coluna].astype("int64")
    dados["data_avaliacao"] = dados["data_avaliacao"].dt.date
    return dados.rename(columns={
        "rating_id": "avaliacao_id", "user_id": "usuario_id", "movie_id": "filme_id"
    })[["avaliacao_id", "usuario_id", "filme_id", "nota", "data_avaliacao"]], relatorio


def imprimir_relatorio(tabela, lidas, dados, motivos):
    print(f"{tabela}: lidas={lidas}, descartadas={lidas - len(dados)}, carregadas={len(dados)}")
    for motivo, quantidade in motivos.items():
        print(f"  {motivo}: {quantidade}")


def main():
    origem_filmes = ler_csv("movies.csv", ["movie_id", "titulo", "genero", "ano"])
    origem_usuarios = ler_csv("users.csv", ["user_id", "pais", "idade"])
    origem_avaliacoes = ler_csv(
        "ratings.csv", ["rating_id", "user_id", "movie_id", "nota", "data_avaliacao"]
    )
    filmes, motivos_filmes = limpar_filmes(origem_filmes)
    usuarios, motivos_usuarios = limpar_usuarios(origem_usuarios)
    avaliacoes, motivos_avaliacoes = limpar_avaliacoes(origem_avaliacoes, filmes, usuarios)

    url = os.environ.get("DW_URL", DW_URL_PADRAO)
    if not url:
        raise ValueError("DW_URL nao pode ser vazio.")
    engine = create_engine(url)
    try:
        with engine.begin() as conexao:
            conexao.execute(text("TRUNCATE dw.fato_avaliacao, dw.dim_usuario, dw.dim_filme"))
            filmes.to_sql("dim_filme", conexao, schema="dw", if_exists="append", index=False)
            usuarios.to_sql("dim_usuario", conexao, schema="dw", if_exists="append", index=False)
            avaliacoes.to_sql("fato_avaliacao", conexao, schema="dw", if_exists="append", index=False)
    finally:
        engine.dispose()

    imprimir_relatorio("dw.dim_filme", len(origem_filmes), filmes, motivos_filmes)
    imprimir_relatorio("dw.dim_usuario", len(origem_usuarios), usuarios, motivos_usuarios)
    imprimir_relatorio("dw.fato_avaliacao", len(origem_avaliacoes), avaliacoes, motivos_avaliacoes)


if __name__ == "__main__":
    main()
