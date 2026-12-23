import contextlib
import importlib.util
import io
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import pandas as pd
from sqlalchemy import create_engine, event, text


SCRIPT = Path(__file__).resolve().parents[1] / "carregar_dw.py"
SPEC = importlib.util.spec_from_file_location("carregar_dw", SCRIPT)
etl = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(etl)


class CargaDwTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.path = Path(self.tmp.name)
        (self.path / "movies.csv").write_text(
            "movie_id,titulo,genero,ano\n"
            "1,  Primeiro  , Drama ,2001\n1,Outro,Drama,2002\n"
            "2,Invalido,,2001\n3,Antigo,Drama,1700\n",
            encoding="utf-8",
        )
        (self.path / "users.csv").write_text(
            "user_id,nome,email,pais,idade\n"
            "1,Ana,ana@exemplo.com,Brasil,17\n"
            "2,Bia,bia@exemplo.com,Portugal,60\n"
            "2,Outra,outra@exemplo.com,Brasil,20\n"
            "3,Invalido,inv@exemplo.com,Brasil,0\n",
            encoding="utf-8",
        )
        (self.path / "ratings.csv").write_text(
            "rating_id,user_id,movie_id,nota,data_avaliacao\n"
            "1,1,1,3,2024-01-01T10:00:00\n"
            "2,1,1,5,2024-01-02T10:00:00\n"
            "3,2,1,1,2024-01-03T10:00:00\n"
            "4,2,1,7,2024-01-04T10:00:00\n"
            "5,2,99,4,2024-01-05T10:00:00\n"
            "6,2,1,3,data-invalida\n",
            encoding="utf-8",
        )

    def engine(self, fail_insert=False):
        engine = create_engine("sqlite://")

        @event.listens_for(engine, "connect")
        def schema(dbapi_connection, _):
            dbapi_connection.execute("ATTACH DATABASE ? AS dw", (str(self.path / "dw.sqlite"),))

        @event.listens_for(engine, "before_cursor_execute", retval=True)
        def adaptar(connection, cursor, statement, parameters, context, executemany):
            if statement.startswith("TRUNCATE "):
                for tabela in ("fato_avaliacao", "dim_usuario", "dim_filme"):
                    cursor.execute(f"DELETE FROM dw.{tabela}")
                return "SELECT 1", parameters
            if fail_insert and statement.startswith("INSERT INTO dw.fato_avaliacao"):
                raise RuntimeError("falha simulada")
            return statement, parameters

        return engine

    def preparar_banco(self):
        engine = self.engine()
        with engine.begin() as conn:
            conn.execute(text("CREATE TABLE dw.dim_filme "
                              "(filme_id INTEGER PRIMARY KEY, titulo TEXT, genero TEXT, ano INTEGER, decada INTEGER)"))
            conn.execute(text("CREATE TABLE dw.dim_usuario "
                              "(usuario_id INTEGER PRIMARY KEY, pais TEXT, idade INTEGER, faixa_etaria TEXT)"))
            conn.execute(text("CREATE TABLE dw.fato_avaliacao "
                              "(avaliacao_id INTEGER PRIMARY KEY, usuario_id INTEGER, filme_id INTEGER, "
                              "nota INTEGER, data_avaliacao DATE)"))
        engine.dispose()

    def test_limpeza_carga_repetida_e_rollback(self):
        self.preparar_banco()
        with patch.object(etl, "LAKE", self.path), patch.object(etl, "create_engine", side_effect=lambda _: self.engine()):
            saida = io.StringIO()
            with contextlib.redirect_stdout(saida):
                etl.main()
                etl.main()
            self.assertIn("dw.dim_filme: lidas=4, descartadas=3, carregadas=1", saida.getvalue())
            self.assertIn("avaliacao antiga do mesmo par: 1", saida.getvalue())
        engine = self.engine()
        with engine.connect() as conn:
            self.assertEqual(conn.execute(text("SELECT titulo, decada FROM dw.dim_filme")).all(), [("Primeiro", 2000)])
            self.assertEqual(conn.execute(text("SELECT faixa_etaria FROM dw.dim_usuario ORDER BY usuario_id")).scalars().all(),
                             ["<18", "60+"])
            self.assertEqual(conn.execute(text("SELECT avaliacao_id, nota FROM dw.fato_avaliacao "
                                               "ORDER BY avaliacao_id")).all(), [(2, 5), (3, 1)])
        engine.dispose()

        with patch.object(etl, "LAKE", self.path), patch.object(
            etl, "create_engine", side_effect=lambda _: self.engine(fail_insert=True)
        ):
            with self.assertRaisesRegex(RuntimeError, "falha simulada"):
                etl.main()
        engine = self.engine()
        with engine.connect() as conn:
            self.assertEqual(conn.execute(text("SELECT COUNT(*) FROM dw.fato_avaliacao")).scalar_one(), 2)
        engine.dispose()


if __name__ == "__main__":
    unittest.main()
