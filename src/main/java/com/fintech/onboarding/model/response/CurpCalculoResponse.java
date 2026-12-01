package com.fintech.onboarding.model.response;

/** CURP y RFC sugeridos a partir de los datos personales. */
public record CurpCalculoResponse(String curp, String rfc, String nota) {}
