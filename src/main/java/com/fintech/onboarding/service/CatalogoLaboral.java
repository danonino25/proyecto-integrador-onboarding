package com.fintech.onboarding.service;

import java.util.List;
import java.util.Optional;

/**
 * Catálogo de sectores económicos y puestos de trabajo (basado en los grandes grupos del
 * Sistema Nacional de Clasificación de Ocupaciones, SINCO, del INEGI). El cliente elige primero
 * el sector y después un puesto de ese sector; el servidor valida que el puesto pertenezca al sector.
 */
public final class CatalogoLaboral {

    private CatalogoLaboral() {}

    public record Sector(String clave, String nombre, List<String> puestos) {
        public boolean tienePuesto(String puesto) {
            return puesto != null && puestos.stream().anyMatch(p -> p.equalsIgnoreCase(puesto.trim()));
        }
    }

    public static final List<Sector> SECTORES = List.of(
            new Sector("AGR", "Agricultura, ganadería y pesca", List.of(
                    "Agricultor(a)", "Ganadero(a)", "Jornalero(a) agrícola", "Pescador(a)", "Apicultor(a)",
                    "Técnico(a) agropecuario(a)", "Ingeniero(a) agrónomo(a)", "Médico(a) veterinario(a) zootecnista")),
            new Sector("MAN", "Industria manufacturera", List.of(
                    "Operador(a) de producción", "Supervisor(a) de producción", "Técnico(a) de mantenimiento",
                    "Ingeniero(a) industrial", "Ingeniero(a) de calidad", "Inspector(a) de calidad", "Soldador(a)",
                    "Operador(a) de máquinas CNC", "Almacenista", "Gerente de planta")),
            new Sector("CON", "Construcción e inmobiliario", List.of(
                    "Albañil", "Maestro(a) de obra", "Residente de obra", "Arquitecto(a)", "Ingeniero(a) civil",
                    "Electricista", "Plomero(a)", "Topógrafo(a)", "Agente inmobiliario(a)")),
            new Sector("COM", "Comercio", List.of(
                    "Vendedor(a) de mostrador", "Cajero(a)", "Encargado(a) de tienda", "Gerente de sucursal",
                    "Agente de ventas", "Ejecutivo(a) comercial", "Comprador(a)", "Comerciante")),
            new Sector("TRA", "Transporte y logística", List.of(
                    "Chofer de transporte de pasajeros", "Operador(a) de tractocamión", "Repartidor(a)",
                    "Conductor(a) de plataforma digital", "Coordinador(a) de logística", "Despachador(a)",
                    "Piloto aviador(a)", "Agente aduanal")),
            new Sector("TIC", "Tecnologías de la información", List.of(
                    "Desarrollador(a) de software", "Ingeniero(a) de software", "Analista de sistemas",
                    "Técnico(a) de soporte", "Administrador(a) de redes", "Científico(a) de datos",
                    "Diseñador(a) UX/UI", "Especialista en ciberseguridad", "Líder de proyectos de TI")),
            new Sector("FIN", "Servicios financieros y contables", List.of(
                    "Contador(a)", "Auditor(a)", "Asesor(a) financiero(a)", "Ejecutivo(a) bancario(a)",
                    "Cajero(a) bancario(a)", "Analista de crédito", "Agente de seguros", "Actuario(a)")),
            new Sector("ADM", "Administración y oficinas", List.of(
                    "Asistente administrativo(a)", "Auxiliar administrativo(a)", "Recepcionista", "Secretario(a)",
                    "Especialista en recursos humanos", "Gerente administrativo(a)", "Director(a) general",
                    "Agente de atención a clientes")),
            new Sector("PRO", "Servicios profesionales y jurídicos", List.of(
                    "Abogado(a)", "Notario(a) público(a)", "Consultor(a)", "Traductor(a) o intérprete",
                    "Gestor(a) de trámites", "Economista", "Ingeniero(a) consultor(a)")),
            new Sector("SAL", "Salud", List.of(
                    "Médico(a) general", "Médico(a) especialista", "Enfermero(a)", "Cirujano(a) dentista",
                    "Químico(a) farmacobiólogo(a)", "Fisioterapeuta", "Nutriólogo(a)", "Psicólogo(a)",
                    "Paramédico(a)", "Encargado(a) de farmacia")),
            new Sector("EDU", "Educación e investigación", List.of(
                    "Educador(a) de preescolar", "Profesor(a) de primaria", "Profesor(a) de secundaria",
                    "Profesor(a) de bachillerato", "Docente universitario(a)", "Investigador(a)",
                    "Director(a) escolar", "Instructor(a) o capacitador(a)")),
            new Sector("GOB", "Gobierno y seguridad", List.of(
                    "Servidor(a) público(a)", "Funcionario(a) de gobierno", "Policía", "Elemento de las Fuerzas Armadas",
                    "Bombero(a)", "Guardia de seguridad privada", "Custodio(a)")),
            new Sector("TUR", "Turismo, hotelería y alimentos", List.of(
                    "Cocinero(a)", "Chef", "Mesero(a)", "Barista", "Gerente de restaurante",
                    "Recepcionista de hotel", "Camarista", "Guía de turistas", "Agente de viajes")),
            new Sector("ART", "Arte, diseño y comunicación", List.of(
                    "Diseñador(a) gráfico(a)", "Fotógrafo(a)", "Periodista", "Community manager", "Publicista",
                    "Productor(a) audiovisual", "Músico(a)", "Locutor(a)")),
            new Sector("SER", "Oficios y servicios personales", List.of(
                    "Mecánico(a) automotriz", "Técnico(a) en reparación de equipos", "Estilista", "Carpintero(a)",
                    "Costurero(a)", "Trabajador(a) del hogar", "Cuidador(a) de personas", "Personal de limpieza")),
            new Sector("EMP", "Negocio propio o independiente", List.of(
                    "Dueño(a) de negocio", "Franquiciatario(a)", "Profesionista independiente",
                    "Trabajador(a) freelance", "Comerciante independiente")),
            new Sector("OTR", "Otras fuentes de ingreso", List.of(
                    "Jubilado(a) o pensionado(a)", "Estudiante con ingreso", "Rentista (ingresos por arrendamiento)",
                    "Inversionista"))
    );

    public static Optional<Sector> sector(String clave) {
        return SECTORES.stream().filter(s -> s.clave().equals(clave)).findFirst();
    }
}
