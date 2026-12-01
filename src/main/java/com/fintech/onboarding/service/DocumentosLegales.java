package com.fintech.onboarding.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Términos y condiciones y aviso de privacidad integral (LFPDPPP). La Web y la app muestran estos
 * mismos textos y, al registrarse, se guarda en el cliente la versión aceptada y la fecha.
 * Al cambiar un texto se debe subir su versión.
 */
@Service
public class DocumentosLegales {

    public static final String VERSION_TERMINOS = "1.0";
    public static final String VERSION_PRIVACIDAD = "1.0";
    private static final String VIGENCIA = "1 de diciembre de 2026";

    public record Seccion(String titulo, List<String> parrafos) {}
    public record Documento(String id, String titulo, String version, String vigencia, String resumen, List<Seccion> secciones) {}

    private final Documento terminos;
    private final Documento privacidad;

    public DocumentosLegales(@Value("${app.legal.correo-contacto:privacidad@pagofacil.mx}") String correoContacto) {
        this.terminos = new Documento("terminos", "Términos y condiciones de uso", VERSION_TERMINOS, VIGENCIA,
                "Reglas para abrir y usar tu cuenta PagoFácil: requisitos, seguridad de tu acceso, operaciones y cancelación.",
                List.of(
                        new Seccion("1. Objeto", List.of(
                                "Estos términos regulan el registro como cliente persona física de PagoFácil, la apertura automática de una cuenta "
                                        + "y el uso de la plataforma Web y de la aplicación móvil para comprar recargas, paquetes y pagar servicios.",
                                "PagoFácil es un proyecto académico de la Universidad Tecnológica del Norte de Guanajuato (UTNG). Las operaciones "
                                        + "se realizan con saldo de prueba y no implican movimientos de dinero real.")),
                        new Seccion("2. Requisitos para registrarte", List.of(
                                "Ser persona física, mayor de 18 años y con capacidad legal para obligarte.",
                                "Proporcionar información verdadera, completa y actualizada: nombre, CURP, RFC, domicilio, información laboral y "
                                        + "un correo electrónico propio, que se verifica con un código antes de crear la cuenta.",
                                "Solo puede existir un registro por CURP, por RFC y por correo electrónico.")),
                        new Seccion("3. Tu cuenta", List.of(
                                "Al completar el registro se abre una cuenta con número único, saldo inicial y estatus ACTIVA, y se crea un usuario "
                                        + "de acceso con tu correo. El número de cuenta, la CURP y el RFC no se pueden modificar.",
                                "El saldo nunca puede ser negativo: una compra solo procede si el saldo disponible la cubre.")),
                        new Seccion("4. Seguridad de tu acceso", List.of(
                                "Tu contraseña y tu PIN son personales e intransferibles. PagoFácil nunca te los pedirá por correo, teléfono ni mensaje.",
                                "Cada inicio de sesión requiere un código de verificación enviado a tu correo (doble factor) y solo puede haber una "
                                        + "sesión activa a la vez. Tras 5 intentos fallidos el acceso se bloquea 15 minutos.",
                                "Eres responsable de las operaciones hechas con tus credenciales. Si sospechas un uso no autorizado, cambia tu "
                                        + "contraseña de inmediato y avísanos.")),
                        new Seccion("5. Operaciones", List.of(
                                "Antes de cada compra se muestra el producto, el monto y la comisión, y se solicita tu PIN. Una operación confirmada "
                                        + "no puede cancelarse; si el proveedor la rechaza, el saldo se reintegra automáticamente.",
                                "Puedes consultar tu historial de operaciones en todo momento.")),
                        new Seccion("6. Baja de la cuenta", List.of(
                                "Puedes solicitar la baja con tu ejecutivo. La baja es lógica: tus cuentas quedan INACTIVAS, tu usuario ya no puede "
                                        + "iniciar sesión y tu información se conserva el tiempo que exige la ley.",
                                "PagoFácil puede suspender cuentas con información falsa o uso indebido, previa notificación por correo.")),
                        new Seccion("7. Cambios a estos términos", List.of(
                                "Cualquier cambio se publicará en la plataforma con su nueva versión y fecha de vigencia. Guardamos la versión que "
                                        + "aceptaste y la fecha en que lo hiciste.")),
                        new Seccion("8. Contacto y legislación", List.of(
                                "Dudas y aclaraciones: " + correoContacto + ".",
                                "Estos términos se rigen por las leyes de los Estados Unidos Mexicanos."))));

        this.privacidad = new Documento("privacidad", "Aviso de privacidad integral", VERSION_PRIVACIDAD, VIGENCIA,
                "Qué datos personales recabamos, para qué los usamos, con quién los compartimos y cómo ejercer tus derechos ARCO.",
                List.of(
                        new Seccion("1. Responsable", List.of(
                                "PagoFácil (proyecto académico de la UTNG), es responsable del tratamiento de tus datos personales conforme a la "
                                        + "Ley Federal de Protección de Datos Personales en Posesión de los Particulares (LFPDPPP) y su Reglamento.")),
                        new Seccion("2. Datos que recabamos", List.of(
                                "Identificación: nombre completo, fecha y entidad de nacimiento, sexo, estado civil, nacionalidad, CURP y RFC.",
                                "Contacto: correo electrónico y teléfonos.",
                                "Domicilio: calle, números, colonia, municipio, estado, código postal y país.",
                                "Laborales y patrimoniales: sector, puesto, empresa, ingreso mensual y rango de ingreso. Estos datos patrimoniales "
                                        + "se tratan con tu consentimiento expreso, que otorgas al aceptar este aviso.",
                                "Acceso: contraseña y PIN, que se guardan cifrados (BCrypt) y nadie puede leerlos; registros de inicio de sesión.",
                                "No recabamos datos personales sensibles.")),
                        new Seccion("3. Finalidades primarias (necesarias)", List.of(
                                "Verificar tu identidad y que tu correo te pertenece; abrir y administrar tu cuenta; crear tu usuario de acceso.",
                                "Procesar tus compras y pagos; enviarte códigos de verificación y avisos de seguridad.",
                                "Cumplir las reglas de negocio (mayoría de edad, CURP/RFC/correo únicos) y obligaciones legales aplicables.")),
                        new Seccion("4. Finalidades secundarias", List.of(
                                "Generar estadísticas anónimas para mejorar el servicio. Puedes oponerte escribiendo a " + correoContacto
                                        + "; tu negativa no afecta tu cuenta.")),
                        new Seccion("5. Transferencias", List.of(
                                "Compartimos solo los datos indispensables con: el proveedor de recargas y pagos (número telefónico o de referencia y "
                                        + "monto) para completar tus operaciones; el proveedor de envío de correos (tu correo y nombre); y autoridades "
                                        + "competentes cuando la ley lo requiera. Son transferencias necesarias para cumplir la relación contigo, por lo que la ley no exige tu consentimiento.",
                                "No vendemos ni rentamos tus datos personales.")),
                        new Seccion("6. Derechos ARCO y revocación", List.of(
                                "Puedes Acceder, Rectificar, Cancelar u Oponerte al tratamiento de tus datos, así como revocar tu consentimiento o "
                                        + "limitar su uso, enviando una solicitud a " + correoContacto + " con tu nombre, el correo de tu cuenta, el "
                                        + "derecho que ejerces y una identificación.",
                                "Responderemos en un máximo de 20 días hábiles y, si procede, haremos efectivo el cambio dentro de los 15 días "
                                        + "hábiles siguientes. Puedes actualizar tu domicilio, teléfonos y datos laborales desde Mi perfil.")),
                        new Seccion("7. Seguridad y conservación", List.of(
                                "Aplicamos medidas administrativas, técnicas y físicas: cifrado de contraseñas, conexión segura, doble factor de "
                                        + "autenticación, sesión única y control de acceso por rol.",
                                "Conservamos tus datos mientras tu cuenta exista y, después de la baja, el tiempo que exijan las leyes aplicables.")),
                        new Seccion("8. Cookies y almacenamiento local", List.of(
                                "La Web guarda en tu navegador solo el token de sesión y, si lo permites, los correos con los que iniciaste sesión "
                                        + "para sugerirlos. Nunca se guarda tu contraseña.")),
                        new Seccion("9. Cambios al aviso", List.of(
                                "Cualquier cambio se publicará en la plataforma con su nueva versión. Si cambian las finalidades, te pediremos de "
                                        + "nuevo tu consentimiento.",
                                "Si consideras que tu derecho a la protección de datos fue vulnerado, puedes acudir a la autoridad competente en "
                                        + "materia de protección de datos personales."))));
    }

    public Documento terminos() { return terminos; }

    public Documento privacidad() { return privacidad; }
}
