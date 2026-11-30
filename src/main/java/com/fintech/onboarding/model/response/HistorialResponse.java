package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class HistorialResponse {
    private int pagina;
    private int tamanoPagina;
    private long totalElementos;
    private int totalPaginas;
    private List<TransaccionResponse> transacciones;
}
