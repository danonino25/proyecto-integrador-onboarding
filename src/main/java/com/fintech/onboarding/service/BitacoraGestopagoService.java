package com.fintech.onboarding.service;

import com.fintech.onboarding.model.entity.BitacoraGestopago;
import com.fintech.onboarding.repository.BitacoraGestopagoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Guarda cada solicitud/respuesta intercambiada con Gestopago en una transacción independiente. */
@Service
public class BitacoraGestopagoService {

    private final BitacoraGestopagoRepository repository;

    public BitacoraGestopagoService(BitacoraGestopagoRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String operacion, String upc, String solicitud, Integer httpStatus, String respuesta, long duracionMs) {
        BitacoraGestopago b = new BitacoraGestopago();
        b.setOperacion(operacion);
        b.setUpc(upc);
        b.setSolicitud(recortar(solicitud, 2000));
        b.setHttpStatus(httpStatus);
        b.setRespuesta(recortar(respuesta, 4000));
        b.setDuracionMs(duracionMs);
        b.setFecha(LocalDateTime.now());
        repository.save(b);
    }

    private static String recortar(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
