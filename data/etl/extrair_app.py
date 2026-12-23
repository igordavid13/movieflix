import os
from pathlib import Path

import pandas as pd
from sqlalchemy import create_engine, text


LAKE = Path(__file__).resolve().parent.parent / "lake"
DW_URL_PADRAO = "postgresql+psycopg2://movieflix:movieflix@localhost:5432/movieflix"


def main():
    url = os.environ.get("DW_URL", DW_URL_PADRAO)
    if not url:
        raise ValueError("DW_URL nao pode ser vazio.")
    engine = create_engine(url)
    try:
        with engine.connect().execution_options(isolation_level="REPEATABLE READ") as conexao:
            usuarios = pd.read_sql_query(text(
                "SELECT id AS user_id, nome, email, pais, idade FROM app.usuario ORDER BY id"
            ), conexao)
            avaliacoes = pd.read_sql_query(text(
                "SELECT id AS rating_id, usuario_id AS user_id, filme_id AS movie_id, "
                "nota, data_avaliacao FROM app.avaliacao ORDER BY id"
            ), conexao)
        LAKE.mkdir(parents=True, exist_ok=True)
        for nome, dados in (("users.csv", usuarios), ("ratings.csv", avaliacoes)):
            caminho = LAKE / nome
            dados.to_csv(caminho, index=False, encoding="utf-8")
            print(f"{caminho}: {len(dados)} linhas.")
    finally:
        engine.dispose()


if __name__ == "__main__":
    main()
