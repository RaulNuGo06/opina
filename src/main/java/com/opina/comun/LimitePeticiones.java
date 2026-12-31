package com.opina.comun;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Frena a quien manda muchas peticiones seguidas desde la misma IP: opiniones basura, cuentas en serie
 * o contraseñas probadas a lo bruto. Las rutas están en {@link WebConfig}.
 *
 * Cuenta en memoria, por ventanas de tiempo: al empezar una nueva se olvida todo, así el mapa no crece sin fin.
 * Con varias instancias cada una llevaría su cuenta; entonces tocaría llevarla a un sitio común, como Redis.
 */
@Component
public class LimitePeticiones implements HandlerInterceptor {

    private final int maximo;
    private final Duration ventana;
    private final String cabeceraIp;
    private final Clock reloj;

    private final Map<String, Integer> cuentas = new HashMap<>();
    private Instant finDeVentana = Instant.MIN;

    public LimitePeticiones(@Value("${opina.limite.maximo}") int maximo,
                            @Value("${opina.limite.ventana}") Duration ventana,
                            @Value("${opina.limite.cabecera-ip:}") String cabeceraIp,
                            Clock reloj) {
        this.maximo = maximo;
        this.ventana = ventana;
        this.cabeceraIp = cabeceraIp;
        this.reloj = reloj;
    }

    @Override
    public boolean preHandle(HttpServletRequest peticion, HttpServletResponse respuesta, Object controlador) {
        if (!"POST".equals(peticion.getMethod())) {
            return true;
        }
        // Las cuentas (registro y login) van aparte: opinar mucho no debe impedir entrar en el panel
        String grupo = peticion.getRequestURI().startsWith("/api/auth/") ? "cuenta " : "negocio ";
        long segundos = segundosDeEspera(grupo + ip(peticion));
        if (segundos > 0) {
            respuesta.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(segundos));
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiadas peticiones seguidas. Espera unos minutos e inténtalo de nuevo");
        }
        return true;
    }

    /** 0 si la petición puede pasar; si no, cuánto falta para la siguiente ventana. */
    private synchronized long segundosDeEspera(String clave) {
        Instant ahora = Instant.now(reloj);
        if (!ahora.isBefore(finDeVentana)) {
            cuentas.clear();
            finDeVentana = ahora.plus(ventana);
        }
        if (cuentas.merge(clave, 1, Integer::sum) <= maximo) {
            return 0;
        }
        return Math.max(1, Duration.between(ahora, finDeVentana).toSeconds());
    }

    /**
     * Detrás de un proxy, la IP del cliente llega en una cabecera, pero cualquiera puede inventarse una cabecera.
     * Por eso solo se lee la que se indique en la configuración, que tiene que ser una que ponga el propio proxy.
     */
    private String ip(HttpServletRequest peticion) {
        String deCabecera = cabeceraIp.isBlank() ? null : peticion.getHeader(cabeceraIp);
        return deCabecera == null || deCabecera.isBlank() ? peticion.getRemoteAddr() : deCabecera.strip();
    }
}
