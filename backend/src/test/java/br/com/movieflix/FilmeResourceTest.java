package br.com.movieflix;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class FilmeResourceTest {

    @Test
    void criaBuscaEListaFilme() {
        int id = given().contentType(ContentType.JSON)
                .body("{\"titulo\":\"Matrix\",\"genero\":\"Ficcao\",\"ano\":1999}")
                .when().post("/filmes")
                .then().statusCode(201).body("id", notNullValue())
                .body("titulo", org.hamcrest.Matchers.equalTo("Matrix"))
                .header("Location", containsString("/filmes/"))
                .extract().path("id");

        given().when().get("/filmes/{id}", id).then().statusCode(200)
                .body("id", org.hamcrest.Matchers.equalTo(id));
        given().when().get("/filmes").then().statusCode(200).body("id", hasItem(id));
    }

    @Test
    void validaEntradaETrataFilmeInexistente() {
        given().contentType(ContentType.JSON)
                .body("{\"titulo\":\" \",\"genero\":\"Drama\",\"ano\":1887}")
                .when().post("/filmes").then().statusCode(400);

        given().when().get("/filmes/999999").then().statusCode(404)
                .body("status", org.hamcrest.Matchers.equalTo(404))
                .body("mensagem", org.hamcrest.Matchers.equalTo("Filme 999999 não encontrado"));
        given().when().get("/filmes/999999/avaliacoes").then().statusCode(404)
                .body("mensagem", org.hamcrest.Matchers.equalTo("Filme 999999 não encontrado"));
    }
}
