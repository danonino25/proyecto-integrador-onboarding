package com.fintech.onboarding.service;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.exception.CuentaNoEncontradaException;
import com.fintech.onboarding.model.entity.Cuenta;
import com.fintech.onboarding.model.enums.EstatusCuenta;
import com.fintech.onboarding.model.response.CuentaDetalleResponse;
import com.fintech.onboarding.model.response.SaldoResponse;
import com.fintech.onboarding.repository.CuentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CuentaService {

    private final CuentaRepository cuentaRepository;
    private final ControlAcceso acceso;

    public CuentaService(CuentaRepository cuentaRepository, ControlAcceso acceso) {
        this.cuentaRepository = cuentaRepository;
        this.acceso = acceso;
    }

    /** Equivale a GET /cuentas/{numeroCuenta}. */
    @Transactional(readOnly = true)
    public CuentaDetalleResponse consultar(String numeroCuenta, UsuarioAutenticado actor) {
        return ClienteMapper.cuenta(buscarPropia(numeroCuenta, actor));
    }

    /** Consultar saldo de una cuenta. */
    @Transactional(readOnly = true)
    public SaldoResponse saldo(String numeroCuenta, UsuarioAutenticado actor) {
        Cuenta c = buscarPropia(numeroCuenta, actor);
        return new SaldoResponse(c.getNumeroCuenta(), c.getSaldo(), c.getMoneda(), c.getEstatus().name(), LocalDateTime.now());
    }

    /** Consultar cuentas activas (ejecutivo). */
    @Transactional(readOnly = true)
    public List<CuentaDetalleResponse> activas(UsuarioAutenticado actor) {
        acceso.exigirEjecutivo(actor);
        return cuentaRepository.buscarPorEstatus(EstatusCuenta.ACTIVA).stream().map(ClienteMapper::cuenta).toList();
    }

    /** Un cliente solo puede ver sus cuentas; si no es suya responde "no encontrada" para no revelar que existe. */
    private Cuenta buscarPropia(String numeroCuenta, UsuarioAutenticado actor) {
        Cuenta c = cuentaRepository.findByNumeroCuenta(numeroCuenta.trim()).orElseThrow(() -> new CuentaNoEncontradaException(numeroCuenta));
        if (!acceso.esEjecutivo(actor) && (actor.idCliente() == null || !actor.idCliente().equals(c.getCliente().getId()))) {
            throw new CuentaNoEncontradaException(numeroCuenta);
        }
        return c;
    }
}
