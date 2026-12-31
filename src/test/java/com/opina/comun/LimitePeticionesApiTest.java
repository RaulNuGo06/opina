package com.opina.comun;

import com.opina.PruebaDeApi;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/** Que el límite está puesto de verdad en las rutas públicas y responde como el resto de errores. */
@TestPropertySource(properties = "opina.limite.maximo=1")
class LimitePeticionesApiTest extends PruebaDeApi {

    @Test
    void laSegundaOpinionSeguidaSeRechazaConElFormatoDeErrorDeLaApi() {
        String ruta = "/api/negocios/" + nuevoNegocio(nuevaCuenta()).getSlug() + "/opiniones";

        assertThat(mvc.post().uri(ruta).contentType(MediaType.APPLICATION_JSON).content("{\"puntuacion\": 5}").exchange())
                .hasStatus(HttpStatus.CREATED);

        var segunda = mvc.post().uri(ruta).contentType(MediaType.APPLICATION_JSON).content("{\"puntuacion\": 5}").exchange();
        assertThat(segunda).hasStatus(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(segunda).headers().containsHeader("Retry-After");
        assertThat(segunda).bodyJson().extractingPath("$.detail")
                .isEqualTo("Demasiadas peticiones seguidas. Espera unos minutos e inténtalo de nuevo");
    }

    @Test
    void elLoginTambienTieneLimite() {
        String login = "{\"email\": \"nadie@prueba.es\", \"contrasena\": \"no-es-esta-contrasena\"}";

        assertThat(mvc.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login).exchange())
                .hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login).exchange())
                .hasStatus(HttpStatus.TOO_MANY_REQUESTS);
    }
}
