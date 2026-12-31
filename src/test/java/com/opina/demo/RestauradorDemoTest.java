package com.opina.demo;

import com.opina.AsistenteFalso;
import com.opina.PruebaDeApi;
import com.opina.cuenta.Usuario;
import com.opina.negocio.Negocio;
import com.opina.opinion.Opinion;
import com.opina.opinion.OpinionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("demo")
class RestauradorDemoTest extends PruebaDeApi {

    @Autowired
    RestauradorDemo restaurador;

    @Autowired
    OpinionRepository opiniones;

    @Autowired
    AsistenteFalso asistente;

    Negocio bar;

    @BeforeEach
    void preparar() {
        asistente.reiniciar();
        restaurador.restaurar();
        bar = negocios.findBySlug("bar-la-plaza").orElseThrow();
    }

    @Test
    void borraLoQueDejanLasVisitasYVuelvenLasOpinionesDeEjemplo() {
        opiniones.save(new Opinion(bar, 1, "basura de una visita", Instant.now()));
        Cuenta visita = nuevaCuenta();
        hacerEmpleado(bar, visita);

        restaurador.restaurar();

        assertThat(opiniones.findByNegocioOrderByCreadaEnDesc(bar, Pageable.unpaged()))
                .hasSize(12)
                .extracting(Opinion::getComentario).doesNotContain("basura de una visita");
        assertThat(miembros.findByNegocioOrderByCreadoEn(bar)).hasSize(1);
    }

    @Test
    void noTocaLosDemasNegocios() {
        Negocio otro = nuevoNegocio(nuevaCuenta());
        opiniones.save(new Opinion(otro, 4, "se queda", Instant.now()));

        restaurador.restaurar();

        assertThat(opiniones.findByNegocioOrderByCreadaEnDesc(otro, Pageable.unpaged())).hasSize(1);
    }

    @Test
    void lasOpinionesDeLaSemanaSiguenSiendoloHastaLaSiguienteRestauracion() {
        // Se restaura cada 12 horas: las 9 de la última semana no pueden salirse del informe antes
        Instant haceUnaSemana = Instant.now().plus(Duration.ofHours(12)).minus(Duration.ofDays(7));

        assertThat(opiniones.findByNegocioOrderByCreadaEnDesc(bar, Pageable.unpaged()))
                .filteredOn(o -> o.getCreadaEn().isAfter(haceUnaSemana))
                .hasSize(9);
    }

    @Test
    void sinClaveDeIaEnsenaElResumenDeEjemploYDiceQueLoEs() {
        asistente.activo = false;

        for (int dias : new int[]{7, 30, 90}) {
            var informe = informe(dias);
            assertThat(informe).bodyJson().extractingPath("$.resumen").asString().contains("espera de los sábados");
            assertThat(informe).bodyJson().extractingPath("$.resumenDeEjemplo").isEqualTo(true);
        }
    }

    @Test
    void conClaveLaIaEscribeUnoDeVerdad() {
        var informe = informe(7);

        assertThat(informe).bodyJson().extractingPath("$.resumen").isEqualTo("Resumen de prueba de 8 opiniones");
        assertThat(informe).bodyJson().extractingPath("$.resumenDeEjemplo").isEqualTo(false);
    }

    private MvcTestResult informe(int dias) {
        Usuario duena = usuarios.findByEmail("dueno@barlaplaza.demo").orElseThrow();
        return mvc.get().uri("/api/negocios/bar-la-plaza/opiniones/informe?dias=" + dias)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.emitir(duena).token()).exchange();
    }
}
