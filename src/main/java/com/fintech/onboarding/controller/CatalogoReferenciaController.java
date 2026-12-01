package com.fintech.onboarding.controller;

import com.fintech.onboarding.exception.ValidacionException;
import com.fintech.onboarding.model.enums.Sexo;
import com.fintech.onboarding.model.request.CodigoPostalRequest;
import com.fintech.onboarding.model.request.CurpCalculoRequest;
import com.fintech.onboarding.model.response.CurpCalculoResponse;
import com.fintech.onboarding.model.response.GenericResponse;
import com.fintech.onboarding.service.CatalogoLaboral;
import com.fintech.onboarding.service.CatalogoReferenciaService;
import com.fintech.onboarding.service.DocumentosLegales;
import com.fintech.onboarding.service.IdentidadOficial;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Catálogos públicos para los formularios de registro (no requieren sesión). */
@RestController
@RequestMapping("/api/catalogos")
public class CatalogoReferenciaController {

    private final CatalogoReferenciaService catalogos;
    private final DocumentosLegales legales;

    public CatalogoReferenciaController(CatalogoReferenciaService catalogos, DocumentosLegales legales) {
        this.catalogos = catalogos;
        this.legales = legales;
    }

    /** Sexos, estados civiles, entidades federativas y rangos de ingreso. */
    @GetMapping
    public ResponseEntity<GenericResponse<Map<String, Object>>> generales() {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("sexos", catalogos.sexos());
        datos.put("estadosCiviles", catalogos.estadosCiviles());
        datos.put("estados", catalogos.estados());
        datos.put("entidadesNacimiento", catalogos.entidadesNacimiento());
        datos.put("rangosIngreso", catalogos.rangosIngreso());
        datos.put("sectoresLaborales", CatalogoLaboral.SECTORES);
        return ResponseEntity.ok(new GenericResponse<>(0, "Catálogos generales", datos));
    }

    /** Términos y condiciones y aviso de privacidad vigentes (los que el cliente acepta al registrarse). */
    @GetMapping("/legales")
    public ResponseEntity<GenericResponse<Map<String, DocumentosLegales.Documento>>> legales() {
        Map<String, DocumentosLegales.Documento> datos = new LinkedHashMap<>();
        datos.put("terminos", legales.terminos());
        datos.put("privacidad", legales.privacidad());
        return ResponseEntity.ok(new GenericResponse<>(0, "Documentos legales vigentes", datos));
    }

    @GetMapping("/paises")
    public ResponseEntity<GenericResponse<List<CatalogoReferenciaService.Pais>>> paises() {
        List<CatalogoReferenciaService.Pais> lista = catalogos.paises();
        return ResponseEntity.ok(new GenericResponse<>(0, lista.size() + " países (" + catalogos.fuentePaises() + ")", lista));
    }

    /** Autocompleta estado, municipio y colonias a partir del código postal. */
    @PostMapping("/codigo-postal")
    public ResponseEntity<GenericResponse<CatalogoReferenciaService.CodigoPostal>> codigoPostal(@Valid @RequestBody CodigoPostalRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0, "Código postal encontrado", catalogos.codigoPostal(request.getCodigoPostal())));
    }

    /** Calcula la CURP y el RFC sugeridos con los algoritmos oficiales. */
    @PostMapping("/curp")
    public ResponseEntity<GenericResponse<CurpCalculoResponse>> calcularCurp(@Valid @RequestBody CurpCalculoRequest r) {
        if (!catalogos.esEntidadValida(r.getEntidadNacimiento())) {
            throw new ValidacionException("entidadNacimiento", "La entidad de nacimiento no existe en el catálogo");
        }
        var calculo = IdentidadOficial.calcular(r.getNombre(), r.getSegundoNombre(), r.getApellidoPaterno(), r.getApellidoMaterno(),
                r.getFechaNacimiento(), Sexo.valueOf(r.getSexo()), r.getEntidadNacimiento());
        return ResponseEntity.ok(new GenericResponse<>(0, "CURP y RFC calculados", new CurpCalculoResponse(calculo.curp(), calculo.rfc(),
                "Calculados con los algoritmos oficiales. Verifica contra tu CURP de RENAPO y tu constancia del SAT: "
                        + "el carácter 17 de la CURP y la homoclave del RFC pueden variar si hay homónimos.")));
    }
}
