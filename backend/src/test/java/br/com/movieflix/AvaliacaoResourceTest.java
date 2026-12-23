package br.com.movieflix;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class AvaliacaoResourceTest {

    @Test
    void rejeitaNotasInvalidas() {
        for (int nota : new int[] {0, 6, 7}) {
            given().contentType(ContentType.JSON)
                    .body("{\"usuarioId\":1,\"filmeId\":1,\"nota\":" + nota + "}")
                    .when().post("/avaliacoes").then().statusCode(400);
        }
    }

    @Test
    void trataFilmeEUsuarioInexistentes() {
        int usuarioId = criarUsuario();
        given().contentType(ContentType.JSON)
                .body("{\"usuarioId\":" + usuarioId + ",\"filmeId\":999999,\"nota\":5}")
                .when().post("/avaliacoes").then().statusCode(404)
                .body("status", equalTo(404))
                .body("mensagem", equalTo("Filme 999999 não encontrado"));

        int filmeId = criarFilme();
        given().contentType(ContentType.JSON)
                .body("{\"usuarioId\":999999,\"filmeId\":" + filmeId + ",\"nota\":5}")
                .when().post("/avaliacoes").then().statusCode(404)
                .body("mensagem", equalTo("Usuário 999999 não encontrado"));
    }

    @Test
    void criaListaEFiltraAvaliacoesInclusiveDuplicadas() {
        int usuarioId = criarUsuario();
        int filmeId = criarFilme();
        int outroFilmeId = criarFilme();
        int primeiroId = criarAvaliacao(usuarioId, filmeId);
        int outroId = criarAvaliacao(usuarioId, outroFilmeId);
        int segundoId = criarAvaliacao(usuarioId, filmeId);

        given().when().get("/avaliacoes").then().statusCode(200).body("id", hasItem(primeiroId));
        given().when().get("/filmes/{id}/avaliacoes", filmeId).then().statusCode(200)
                .body("id", equalTo(java.util.List.of(primeiroId, segundoId)));
        given().when().get("/filmes/{id}/avaliacoes", outroFilmeId).then().statusCode(200)
                .body("id", equalTo(java.util.List.of(outroId)));
        given().when().get("/usuarios").then().statusCode(200).body("id", hasItem(usuarioId));
    }

    @Test
    void rejeitaUsuarioInvalido() {
        given().contentType(ContentType.JSON)
                .body("{\"nome\":\"Ana\",\"email\":\"invalido\",\"pais\":\"Brasil\",\"idade\":0}")
                .when().post("/usuarios").then().statusCode(400);
    }

    private int criarUsuario() {
        return given().contentType(ContentType.JSON)
                .body("{\"nome\":\"Ana\",\"email\":\"ana@exemplo.com\",\"pais\":\"Brasil\",\"idade\":28}")
                .when().post("/usuarios").then().statusCode(201)
                .body("id", notNullValue()).header("Location", containsString("/usuarios/"))
                .extract().path("id");
    }

    private int criarFilme() {
        return given().contentType(ContentType.JSON)
                .body("{\"titulo\":\"Matrix\",\"genero\":\"Ficcao\",\"ano\":1999}")
                .when().post("/filmes").then().statusCode(201).extract().path("id");
    }

    private int criarAvaliacao(int usuarioId, int filmeId) {
        return given().contentType(ContentType.JSON)
                .body("{\"usuarioId\":" + usuarioId + ",\"filmeId\":" + filmeId + ",\"nota\":5}")
                .when().post("/avaliacoes").then().statusCode(201)
                .body("id", notNullValue()).body("usuarioId", equalTo(usuarioId))
                .body("filmeId", equalTo(filmeId)).body("dataAvaliacao", notNullValue())
                .header("Location", containsString("/avaliacoes/"))
                .extract().path("id");
    }
}
