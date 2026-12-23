import csv
import os
import random
import sys
from pathlib import Path

import requests


CATALOGO = Path(__file__).resolve().parent.parent / "lake" / "movies.csv"
USUARIOS = [
    {"nome": "Ana Silva", "email": "ana@exemplo.com", "pais": "Brasil", "idade": 16},
    {"nome": "Bruno Costa", "email": "bruno@exemplo.com", "pais": "Portugal", "idade": 23},
    {"nome": "Clara Lima", "email": "clara@exemplo.com", "pais": "Chile", "idade": 31},
    {"nome": "Daniel Souza", "email": "daniel@exemplo.com", "pais": "Argentina", "idade": 40},
    {"nome": "Elisa Rocha", "email": "elisa@exemplo.com", "pais": "Brasil", "idade": 52},
    {"nome": "Felipe Alves", "email": "felipe@exemplo.com", "pais": "Portugal", "idade": 70},
    {"nome": "Gabriela Melo", "email": "gabriela@exemplo.com", "pais": "Chile", "idade": 19},
    {"nome": "Henrique Dias", "email": "henrique@exemplo.com", "pais": "Argentina", "idade": 35},
    {"nome": "Isabela Nunes", "email": "isabela@exemplo.com", "pais": "Brasil", "idade": 45},
    {"nome": "Joao Martins", "email": "joao@exemplo.com", "pais": "Uruguai", "idade": 61},
]


def carregar_filmes(caminho):
    filmes = {}
    with caminho.open(encoding="utf-8-sig", newline="") as arquivo:
        leitor = csv.DictReader(arquivo)
        if not {"movie_id", "titulo", "genero", "ano"}.issubset(leitor.fieldnames or []):
            raise ValueError("O catalogo nao contem todas as colunas obrigatorias.")
        for linha in leitor:
            titulo = (linha["titulo"] or "").strip()
            genero = (linha["genero"] or "").strip()
            try:
                movie_id = int(linha["movie_id"])
                ano = int(linha["ano"])
            except (TypeError, ValueError):
                continue
            if movie_id <= 0 or not titulo or not genero or not 1888 <= ano <= 2100:
                continue
            if movie_id not in filmes:
                filmes[movie_id] = {"titulo": titulo, "genero": genero, "ano": ano}
    if not filmes:
        raise ValueError("O catalogo nao contem filmes validos.")
    return dict(sorted(filmes.items()))


def verificar_banco_vazio(session, base_url):
    for recurso in ("filmes", "usuarios", "avaliacoes"):
        resposta = session.get(f"{base_url}/{recurso}", timeout=15)
        resposta.raise_for_status()
        dados = resposta.json()
        if not isinstance(dados, list):
            raise ValueError(f"Resposta inesperada ao consultar /{recurso}.")
        if dados:
            raise ValueError(
                f"O banco nao esta vazio (/{recurso}); a seed exige um banco recem-criado."
            )


def criar(session, base_url, recurso, dados):
    resposta = session.post(f"{base_url}/{recurso}", json=dados, timeout=15)
    resposta.raise_for_status()
    if resposta.status_code != 201:
        raise ValueError(f"POST /{recurso} retornou HTTP {resposta.status_code}, esperado 201.")
    resultado = resposta.json()
    if not isinstance(resultado, dict) or type(resultado.get("id")) is not int or resultado["id"] <= 0:
        raise ValueError(f"POST /{recurso} nao retornou um id valido.")
    return resultado["id"]


def main():
    base_url = os.environ.get("API_URL", "http://localhost").rstrip("/")
    if not base_url:
        raise ValueError("API_URL nao pode ser vazio.")
    filmes = carregar_filmes(CATALOGO)
    if len(filmes) * len(USUARIOS) < 57:
        raise ValueError("O catalogo nao possui filmes suficientes para 57 pares distintos.")
    contagem = {"filmes": 0, "usuarios": 0, "avaliacoes": 0}
    ids_filmes = []
    with requests.Session() as session:
        verificar_banco_vazio(session, base_url)
        for movie_id, filme in filmes.items():
            filme_id = criar(session, base_url, "filmes", filme)
            contagem["filmes"] += 1
            if filme_id != movie_id:
                print(f"Aviso: movie_id {movie_id} recebeu o id {filme_id} na API.", file=sys.stderr)
            ids_filmes.append(filme_id)

        usuarios = []
        for usuario in USUARIOS:
            usuarios.append(criar(session, base_url, "usuarios", usuario))
            contagem["usuarios"] += 1

        random.seed(42)
        pares = [(usuario_id, filme_id) for usuario_id in usuarios for filme_id in ids_filmes]
        selecionados = random.sample(pares, 57)
        for usuario_id, filme_id in selecionados + selecionados[:3]:
            criar(session, base_url, "avaliacoes", {
                "usuarioId": usuario_id,
                "filmeId": filme_id,
                "nota": random.randint(1, 5),
            })
            contagem["avaliacoes"] += 1

    print(f"Criados: {contagem['filmes']} filmes, {contagem['usuarios']} usuarios "
          f"e {contagem['avaliacoes']} avaliacoes.")


if __name__ == "__main__":
    try:
        main()
    except (OSError, requests.RequestException, ValueError) as erro:
        print(f"Erro na seed: {erro}. Caso a carga tenha iniciado, os registros ja criados "
              "permanecem no banco.", file=sys.stderr)
        sys.exit(1)
