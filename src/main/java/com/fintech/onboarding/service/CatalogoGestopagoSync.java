package com.fintech.onboarding.service;

import com.fintech.onboarding.exception.GestopagoNoDisponibleException;
import com.fintech.onboarding.exception.GestopagoSinRespuestaException;
import com.fintech.onboarding.model.entity.Producto;
import com.fintech.onboarding.repository.ProductoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Sincroniza el catálogo de Gestopago hacia la tabla productos, como exige la documentación:
 * getProductList se llama máximo una vez al día (límite duro: 3 por IP) y el frontend
 * siempre lee de nuestra BD. El XML descargado se guarda en disco para sobrevivir reinicios de H2.
 */
@Service
public class CatalogoGestopagoSync {

    private static final Logger log = LoggerFactory.getLogger(CatalogoGestopagoSync.class);
    private static final Duration VIGENCIA_CATALOGO = Duration.ofHours(24);

    private final GestopagoClient cliente;
    private final ProductoRepository productoRepository;
    private final TransactionTemplate tx;
    private final Path archivoCatalogo;
    private final boolean sincronizarAlIniciar;

    private volatile LocalDateTime ultimaSincronizacion;
    private volatile String ultimoError;

    public CatalogoGestopagoSync(GestopagoClient cliente, ProductoRepository productoRepository, TransactionTemplate tx,
                                 @Value("${gestopago.cache-dir:./.gestopago-cache}") String cacheDir,
                                 @Value("${gestopago.catalogo.sincronizar-al-iniciar:true}") boolean sincronizarAlIniciar,
                                 @Value("${pagos.proveedor:INTERNO}") String proveedor) {
        this.cliente = cliente;
        this.productoRepository = productoRepository;
        this.tx = tx;
        this.archivoCatalogo = Path.of(cacheDir).resolve("productos.xml");
        // Solo se consulta Gestopago cuando es el procesador activo (evita gastar el límite diario de su API).
        this.sincronizarAlIniciar = sincronizarAlIniciar && "GESTOPAGO".equalsIgnoreCase(proveedor.trim());
    }

    public LocalDateTime getUltimaSincronizacion() { return ultimaSincronizacion; }
    public String getUltimoError() { return ultimoError; }

    @EventListener(ApplicationReadyEvent.class)
    public void alIniciar() {
        if (sincronizarAlIniciar) sincronizar(false);
    }

    /** Actualización diaria a las 6:00 a. m. */
    @Scheduled(cron = "0 0 6 * * *")
    public void diaria() {
        if (sincronizarAlIniciar) sincronizar(true);
    }

    public synchronized void sincronizar(boolean forzarDescarga) {
        GestopagoXml.Catalogo enCache = leerCache();
        boolean cacheVigente = enCache != null && !enCache.productos().isEmpty() && edadCache().compareTo(VIGENCIA_CATALOGO) < 0;

        if (cacheVigente && !forzarDescarga) {
            cargar(enCache.productos(), "caché del día");
            return;
        }

        if (cliente.puedeDescargarCatalogo()) {
            try {
                String xml = cliente.descargarCatalogo();
                GestopagoXml.Catalogo nuevo = GestopagoXml.leerCatalogo(xml, cliente.getBaseUrl());
                if (!nuevo.productos().isEmpty()) {
                    guardarCache(xml);
                    cargar(nuevo.productos(), "getProductList.do");
                    return;
                }
                ultimoError = "Gestopago no devolvió productos (CODIGO " + nuevo.codigo() + ": " + nuevo.texto() + ")";
            } catch (GestopagoNoDisponibleException | GestopagoSinRespuestaException | IllegalStateException e) {
                ultimoError = e.getMessage();
            }
        } else {
            ultimoError = "Se alcanzó el límite diario de consultas a getProductList; se reintentará mañana";
        }
        log.warn("[GESTOPAGO] Catálogo no actualizado: {}", ultimoError);

        // Si hay un catálogo real anterior (aunque tenga más de 24 h), se conserva: sigue siendo información de Gestopago.
        if (enCache != null && !enCache.productos().isEmpty() && productoRepository.countByFuente(Producto.FUENTE_GESTOPAGO) == 0) {
            cargar(enCache.productos(), "caché anterior");
        }
    }

    private void cargar(List<Producto> productos, String origen) {
        tx.executeWithoutResult(s -> {
            productoRepository.eliminarPorFuente(Producto.FUENTE_GESTOPAGO);
            productoRepository.saveAll(productos);
        });
        ultimaSincronizacion = LocalDateTime.now();
        ultimoError = null;
        log.info("[GESTOPAGO] Catálogo cargado desde {}: {} productos", origen, productos.size());
    }

    private GestopagoXml.Catalogo leerCache() {
        try {
            if (!Files.exists(archivoCatalogo)) return null;
            return GestopagoXml.leerCatalogo(Files.readString(archivoCatalogo), cliente.getBaseUrl());
        } catch (IOException | IllegalStateException e) {
            return null;
        }
    }

    private Duration edadCache() {
        try {
            FileTime t = Files.getLastModifiedTime(archivoCatalogo);
            return Duration.between(t.toInstant(), Instant.now());
        } catch (IOException e) {
            return Duration.ofDays(365);
        }
    }

    private void guardarCache(String xml) {
        try {
            Files.createDirectories(archivoCatalogo.getParent());
            Files.writeString(archivoCatalogo, xml);
        } catch (IOException e) {
            log.warn("[GESTOPAGO] No se pudo guardar el catálogo en caché: {}", e.getMessage());
        }
    }
}
