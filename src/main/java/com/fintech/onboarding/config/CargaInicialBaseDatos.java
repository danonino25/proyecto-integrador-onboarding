package com.fintech.onboarding.config;

import com.fintech.onboarding.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Perfil "prod" (Supabase): con ddl-auto=update Hibernate NO ejecuta import.sql, así que la primera vez
 * que arranca contra una base vacía se insertan aquí los mismos datos de import.sql (usuarios, cuentas
 * y catálogo). Si ya hay usuarios no hace nada, de modo que las compras e historial se conservan.
 */
@Component
@Profile("prod")
public class CargaInicialBaseDatos implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicialBaseDatos.class);

    private final UsuarioRepository usuarioRepository;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public CargaInicialBaseDatos(UsuarioRepository usuarioRepository, JdbcTemplate jdbc, TransactionTemplate tx) {
        this.usuarioRepository = usuarioRepository;
        this.jdbc = jdbc;
        this.tx = tx;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (usuarioRepository.count() > 0) {
            log.info("[CARGA INICIAL] La base de datos ya tiene información; no se insertan datos de ejemplo");
            return;
        }
        String script = new ClassPathResource("import.sql").getContentAsString(StandardCharsets.UTF_8);
        List<String> sentencias = Arrays.stream(script.split("\\R"))
                .map(String::trim)
                .filter(l -> l.toUpperCase().startsWith("INSERT"))
                .map(l -> l.endsWith(";") ? l.substring(0, l.length() - 1) : l)
                .toList();
        tx.executeWithoutResult(s -> sentencias.forEach(jdbc::update));
        log.info("[CARGA INICIAL] Se insertaron {} registros de import.sql en la base de datos", sentencias.size());
    }
}
