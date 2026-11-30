package com.fintech.onboarding.service;

import com.fintech.onboarding.model.entity.Producto;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lectura de las respuestas XML de Gestopago (getProductList, sendTx, confirmTx, getBalance). */
public final class GestopagoXml {

    private GestopagoXml() {}

    /** Respuesta normalizada de sendTx / confirmTx. CODIGO "01" = éxito. */
    public record RespuestaTx(String codigo, String texto, String idTx, String numAutorizacion, BigDecimal saldo,
                              BigDecimal comision, BigDecimal monto, String fecha, String referencia, String pin,
                              String leyenda) {
        public boolean exitosa() { return "01".equals(codigo); }
    }

    public record Catalogo(String codigo, String texto, List<Producto> productos) {}

    /** Categorías según idCatTipoServicio documentado por Gestopago. */
    private static final Map<Integer, String> CATEGORIAS = Map.ofEntries(
            Map.entry(1, "Recargas Movistar"), Map.entry(2, "Recargas Telcel"), Map.entry(3, "Recargas AT&T"),
            Map.entry(4, "Recargas Unefon"), Map.entry(5, "Pago de Servicios"), Map.entry(6, "Recargas Nextel"),
            Map.entry(7, "Impuestos y Gobierno"), Map.entry(8, "Productos Financieros"),
            Map.entry(9, "Productos por Catálogo"), Map.entry(10, "Tarjetas de Prepago"),
            Map.entry(11, "Entretenimiento"), Map.entry(12, "Recargas Virgin"), Map.entry(13, "Otras Recargas"),
            Map.entry(14, "Seguros"), Map.entry(15, "Pago de Agua"), Map.entry(16, "Juegos y Sorteos"),
            Map.entry(18, "Autopistas y Transporte"));

    /** Tipos de servicio cuyo "telefono" se fija en "#1111111111" (artículos canjeables con PIN). */
    public static final Set<Integer> SERVICIOS_CANJEABLES = Set.of(10, 11);

    public static String categoria(Integer idCatTipoServicio) {
        return CATEGORIAS.getOrDefault(idCatTipoServicio, "Otros servicios");
    }

    // ------------------------------------------------------------------ getProductList

    public static Catalogo leerCatalogo(String xml, String baseUrl) {
        Document doc = parsear(xml);
        List<Producto> productos = new ArrayList<>();
        NodeList nodos = doc.getElementsByTagName("producto");
        for (int i = 0; i < nodos.getLength(); i++) {
            Producto p = mapearProducto((Element) nodos.item(i), baseUrl);
            if (p != null) productos.add(p);
        }
        return new Catalogo(texto(doc, "CODIGO"), texto(doc, "TEXTO"), productos);
    }

    private static Producto mapearProducto(Element e, String baseUrl) {
        Integer idProducto = entero(e.getAttribute("idProducto"));
        Integer idServicio = entero(e.getAttribute("idServicio"));
        Integer tipoFront = entero(e.getAttribute("tipoFront"));
        Integer idCat = entero(e.getAttribute("idCatTipoServicio"));
        // Solo tipoFront 1 (recargas/PIN con precio final) y 2 (pagos con referencia) se venden en este flujo.
        if (idProducto == null || idServicio == null || tipoFront == null || (tipoFront != 1 && tipoFront != 2)) {
            return null;
        }
        BigDecimal precio = decimal(e.getAttribute("precio"));
        Producto p = new Producto();
        p.setIdProducto(idProducto);
        p.setIdServicio(idServicio);
        p.setIdCatTipoServicio(idCat);
        p.setTipoFront(tipoFront);
        p.setCategoria(categoria(idCat));
        p.setServicio(recortar(e.getAttribute("servicio"), 255));
        p.setNombre(recortar(e.getAttribute("producto"), 255));
        p.setDescripcion(recortar(limpiarHtml(textoHijo(e, "legend")), 2000));
        if (tipoFront == 1) {
            p.setPrecio(precio);
            p.setMontoMinimo(precio);
            p.setMontoMaximo(precio);
            p.setTipoReferencia(SERVICIOS_CANJEABLES.contains(idCat) ? "NINGUNO" : "TELEFONO");
        } else {
            p.setComision(precio); // en tipoFront 2 "precio" es la comisión
            p.setMontoMinimo(BigDecimal.ONE);
            p.setMontoMaximo(new BigDecimal("10000"));
            p.setTipoReferencia("REFERENCIA");
        }
        p.setUrlImagen(baseUrl + "/sistema/images/gestopago/servicios/" + idServicio + ".png");
        p.setFuente(Producto.FUENTE_GESTOPAGO);
        p.setActivo(true);
        return p;
    }

    // ------------------------------------------------------------------ sendTx / confirmTx

    public static RespuestaTx leerTransaccion(String xml) {
        Document doc = parsear(xml);
        return new RespuestaTx(
                texto(doc, "CODIGO"),
                texto(doc, "TEXTO"),
                texto(doc, "ID_TX"),
                texto(doc, "NUM_AUTORIZACION"),
                decimal(texto(doc, "SALDO")),
                decimal(texto(doc, "COMISION")),
                decimal(texto(doc, "MONTO")),
                texto(doc, "FECHA"),
                texto(doc, "REFERENCIA"),
                texto(doc, "PIN"),
                limpiarHtml(texto(doc, "legend")));
    }

    // ------------------------------------------------------------------ utilidades

    private static Document parsear(String xml) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            // Protección contra XXE: no se permiten DTD ni entidades externas.
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            f.setExpandEntityReferences(false);
            return f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.trim().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Gestopago devolvió una respuesta que no es XML válido", e);
        }
    }

    private static String texto(Document doc, String etiqueta) {
        NodeList n = doc.getElementsByTagName(etiqueta);
        if (n.getLength() == 0) return null;
        String t = n.item(0).getTextContent();
        return t == null || t.isBlank() ? null : t.trim();
    }

    private static String textoHijo(Element e, String etiqueta) {
        NodeList hijos = e.getChildNodes();
        for (int i = 0; i < hijos.getLength(); i++) {
            Node n = hijos.item(i);
            if (n instanceof Element h && etiqueta.equals(h.getTagName())) return h.getTextContent();
        }
        return null;
    }

    static String limpiarHtml(String s) {
        if (s == null) return null;
        String limpio = s.replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("<[^>]+>", "")
                .replaceAll("[ \\t]+", " ").replaceAll("\\n\\s*", "\n").trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private static String recortar(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static Integer entero(String s) {
        try { return s == null || s.isBlank() ? null : Integer.valueOf(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    private static BigDecimal decimal(String s) {
        try { return s == null || s.isBlank() ? null : new BigDecimal(s.trim()); } catch (NumberFormatException e) { return null; }
    }
}
