import contextlib
import importlib.util
import io
import tempfile
import unittest
from pathlib import Path
from unittest.mock import MagicMock, patch

import pandas as pd


SCRIPT = Path(__file__).resolve().parents[1] / "extrair_app.py"
SPEC = importlib.util.spec_from_file_location("extrair_app", SCRIPT)
extrair = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(extrair)


class ExtracaoTest(unittest.TestCase):
    def test_exporta_usuarios_e_avaliacoes_sem_alterar_catalogo(self):
        usuarios = pd.DataFrame([{
            "user_id": 1, "nome": "Ana", "email": "ana@exemplo.com", "pais": "Brasil", "idade": 28
        }])
        avaliacoes = pd.DataFrame([{
            "rating_id": 2, "user_id": 1, "movie_id": 3, "nota": 5, "data_avaliacao": "2024-01-02"
        }])
        engine = MagicMock()
        with tempfile.TemporaryDirectory() as tmp:
            lake = Path(tmp)
            catalogo = lake / "movies.csv"
            catalogo.write_text("catalogo preservado", encoding="utf-8")
            with patch.object(extrair, "LAKE", lake), patch.object(
                extrair, "create_engine", return_value=engine
            ), patch.object(
                extrair.pd, "read_sql_query", side_effect=[usuarios, avaliacoes]
            ) as consultas, contextlib.redirect_stdout(io.StringIO()):
                extrair.main()
            self.assertEqual(list(pd.read_csv(lake / "users.csv").columns),
                             ["user_id", "nome", "email", "pais", "idade"])
            self.assertEqual(list(pd.read_csv(lake / "ratings.csv").columns),
                             ["rating_id", "user_id", "movie_id", "nota", "data_avaliacao"])
            self.assertEqual(catalogo.read_text(encoding="utf-8"), "catalogo preservado")
            self.assertIn("FROM app.usuario", str(consultas.call_args_list[0].args[0]))
            self.assertIn("FROM app.avaliacao", str(consultas.call_args_list[1].args[0]))
            engine.dispose.assert_called_once()


if __name__ == "__main__":
    unittest.main()
