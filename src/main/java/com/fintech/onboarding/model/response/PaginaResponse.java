package com.fintech.onboarding.model.response;

import java.util.List;

public record PaginaResponse<T>(int pagina, int tamanoPagina, long totalElementos, int totalPaginas, List<T> contenido) {}
