package com.opina.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * En la demo pública cualquiera puede opinar y entrar como la dueña de Bar La Plaza. Al arrancar y cada 12 horas
 * se borra lo que hayan dejado las visitas en ese bar y se vuelven a poner las opiniones de ejemplo, con fechas recientes.
 * No toca ningún otro negocio, y sin el perfil "demo" esta clase ni se carga.
 */
@Component
@Profile("demo")
public class RestauradorDemo {

    private static final Logger log = LoggerFactory.getLogger(RestauradorDemo.class);

    private final DataSource datos;
    private final TransactionTemplate transaccion;

    public RestauradorDemo(DataSource datos, TransactionTemplate transaccion) {
        this.datos = datos;
        this.transaccion = transaccion;
    }

    /** Todo en una transacción: quien esté mirando el panel nunca lo ve a medias. */
    @Scheduled(fixedRate = 12, timeUnit = TimeUnit.HOURS)
    public void restaurar() {
        var script = new ResourceDatabasePopulator(new ClassPathResource("demo/restaurar.sql"));
        script.setSqlScriptEncoding(StandardCharsets.UTF_8.name());
        transaccion.executeWithoutResult(estado -> script.execute(datos));
        log.info("Demo restaurada: Bar La Plaza vuelve a tener sus opiniones de ejemplo");
    }
}
