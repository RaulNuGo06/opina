package com.opina.comun;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

class LimitePeticionesTest {

    static final String OPINAR = "/api/negocios/bar-la-plaza/opiniones";

    final RelojManual reloj = new RelojManual();
    LimitePeticiones limite;

    @BeforeEach
    void preparar() {
        limite = new LimitePeticiones(2, Duration.ofMinutes(10), "", reloj);
    }

    @Test
    void alPasarseDelLimiteResponde429YDiceCuantoEsperar() {
        pedir("POST", OPINAR, "1.1.1.1");
        pedir("POST", OPINAR, "1.1.1.1");
        reloj.avanzar(Duration.ofMinutes(4));

        var respuesta = new MockHttpServletResponse();
        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> limite.preHandle(peticion("POST", OPINAR, "1.1.1.1"), respuesta, this))
                .satisfies(e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        assertThat(respuesta.getHeader("Retry-After")).isEqualTo("360");
    }

    @Test
    void cadaIpTieneSuCuenta() {
        gastar(OPINAR, "1.1.1.1");

        assertThatNoException().isThrownBy(() -> pedir("POST", OPINAR, "2.2.2.2"));
    }

    @Test
    void opinarMuchoNoImpideEntrarEnElPanel() {
        gastar(OPINAR, "1.1.1.1");

        assertThatNoException().isThrownBy(() -> pedir("POST", "/api/auth/login", "1.1.1.1"));
    }

    @Test
    void leerNoGastaPeticiones() {
        for (int i = 0; i < 10; i++) {
            pedir("GET", OPINAR, "1.1.1.1");
        }

        assertThatNoException().isThrownBy(() -> pedir("POST", OPINAR, "1.1.1.1"));
    }

    @Test
    void pasadaLaVentanaSePuedeVolverAPedir() {
        gastar(OPINAR, "1.1.1.1");
        reloj.avanzar(Duration.ofMinutes(10));

        assertThatNoException().isThrownBy(() -> pedir("POST", OPINAR, "1.1.1.1"));
    }

    @Test
    void sinConfigurarlaNoSeFiaDeLaCabecera() {
        gastar(OPINAR, "1.1.1.1");
        var conCabecera = peticion("POST", OPINAR, "1.1.1.1");
        conCabecera.addHeader("CF-Connecting-IP", "9.9.9.9");

        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> limite.preHandle(conCabecera, new MockHttpServletResponse(), this));
    }

    @Test
    void detrasDeUnProxyCuentaPorLaIpDeLaCabeceraConfigurada() {
        limite = new LimitePeticiones(1, Duration.ofMinutes(10), "CF-Connecting-IP", reloj);
        var ana = peticion("POST", OPINAR, "10.0.0.1");
        ana.addHeader("CF-Connecting-IP", "1.1.1.1");
        var luis = peticion("POST", OPINAR, "10.0.0.1");
        luis.addHeader("CF-Connecting-IP", "2.2.2.2");
        limite.preHandle(ana, new MockHttpServletResponse(), this);

        assertThatNoException().isThrownBy(() -> limite.preHandle(luis, new MockHttpServletResponse(), this));
        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> limite.preHandle(ana, new MockHttpServletResponse(), this));
    }

    private void gastar(String ruta, String ip) {
        pedir("POST", ruta, ip);
        pedir("POST", ruta, ip);
        assertThatExceptionOfType(ResponseStatusException.class).isThrownBy(() -> pedir("POST", ruta, ip));
    }

    private void pedir(String metodo, String ruta, String ip) {
        limite.preHandle(peticion(metodo, ruta, ip), new MockHttpServletResponse(), this);
    }

    private static MockHttpServletRequest peticion(String metodo, String ruta, String ip) {
        var peticion = new MockHttpServletRequest(metodo, ruta);
        peticion.setRemoteAddr(ip);
        return peticion;
    }

    private static class RelojManual extends Clock {

        private Instant ahora = Instant.parse("2027-01-04T10:00:00Z");

        void avanzar(Duration cuanto) {
            ahora = ahora.plus(cuanto);
        }

        @Override
        public Instant instant() {
            return ahora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }
    }
}
