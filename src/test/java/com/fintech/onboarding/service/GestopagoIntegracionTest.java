package com.fintech.onboarding.service;

import com.fintech.onboarding.model.entity.Producto;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Valida el cifrado y la lectura de XML con los ejemplos oficiales de la documentación de Gestopago. */
class GestopagoIntegracionTest {

    private static final String KEY = "HPo7OLqB4Fkk4E2yGOtwqw8H5fHR9kNx67OR4g4UdlA=";
    private static final String IV = "p5ldmBPdd/9pjC0bDC/nSg==";

    @Test
    void descifraElEjemploOficialYCifraDeFormaReversible() {
        String esperadoDoc = "+LWZ7icI60/DAI8ggv/SpDvJpFYeaYOZ5J7hPGK7g/87r9PRJfgFRBoBLYpBxW33ouvuwQPnhhKHXqzbiqLhMSH4gSH8SMvW6PvHfeklNfTrZnbgWFWDPSy/nqFCP0B/gKavafHG0tW5UP4KPwyhECZK2pLT+I3qYAA85uQaAPQ=";
        String plano = "{'idProducto':582,'idServicio':133,'telefono':'5555555551','horaLocal':'20220101235900','upc':'test_UPC_83_182'}";
        assertEquals(plano, GestopagoCifrado.descifrar(esperadoDoc, KEY, IV));
        assertEquals(esperadoDoc, GestopagoCifrado.cifrar(plano, KEY, IV));
    }

    @Test
    void generaElPayloadJsonDeSendTx() {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("idProducto", 205);
        p.put("referencia", "25720381");
        p.put("montoPago", new BigDecimal("601.99"));
        assertEquals("{\"idProducto\":205,\"referencia\":\"25720381\",\"montoPago\":601.99}", GestopagoClient.aJson(p));
    }

    @Test
    void leeElCatalogoDeEjemplo() throws Exception {
        String xml;
        try (InputStream in = getClass().getResourceAsStream("/gestopago/productos-ejemplo.xml")) {
            xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        GestopagoXml.Catalogo c = GestopagoXml.leerCatalogo(xml, "https://gestopago.portalventas.net");
        assertEquals("01", c.codigo());
        List<Producto> productos = c.productos();
        assertEquals(4, productos.size());

        Producto amazon = productos.stream().filter(p -> p.getIdProducto() == 200).findFirst().orElseThrow();
        assertEquals(1, amazon.getTipoFront());
        assertEquals(new BigDecimal("100.0"), amazon.getPrecio());
        assertEquals("NINGUNO", amazon.getTipoReferencia()); // idCatTipoServicio 10 → PIN canjeable
        assertEquals("Tarjetas de Prepago", amazon.getCategoria());
        assertEquals("https://gestopago.portalventas.net/sistema/images/gestopago/servicios/71.png", amazon.getUrlImagen());

        Producto agua = productos.stream().filter(p -> p.getIdProducto() == 185).findFirst().orElseThrow();
        assertEquals(2, agua.getTipoFront());
        assertNull(agua.getPrecio());
        assertEquals(new BigDecimal("10.0"), agua.getComision()); // en tipoFront 2 el precio es la comisión
        assertEquals("REFERENCIA", agua.getTipoReferencia());
        assertNotNull(agua.getDescripcion());
    }

    @Test
    void leeRespuestasDeSendTxYConfirmTx() {
        GestopagoXml.RespuestaTx ok = GestopagoXml.leerTransaccion("<?xml version='1.0' encoding='UTF-8'?><RESPONSE><ID_TX>291437188</ID_TX><NUM_AUTORIZACION>100024988</NUM_AUTORIZACION><SALDO>157731.83</SALDO><COMISION>0.7</COMISION><FECHA>25/Feb/2022 18:15:25</FECHA><MONTO>10.0</MONTO><MENSAJE><CODIGO>01</CODIGO><TEXTO>Operacion realizada con exito</TEXTO><REFERENCIA></REFERENCIA></MENSAJE></RESPONSE>");
        assertTrue(ok.exitosa());
        assertEquals("291437188", ok.idTx());
        assertEquals("100024988", ok.numAutorizacion());

        GestopagoXml.RespuestaTx gift = GestopagoXml.leerTransaccion("<RESPONSE><ID_TX>291676393</ID_TX><NUM_AUTORIZACION>65765544</NUM_AUTORIZACION><MENSAJE><CODIGO>01</CODIGO><PIN>40919958</PIN><legend><![CDATA[Para comenzar a ver: <br>1. Visita la pagina<br>2. Ingresa el codigo]]></legend></MENSAJE></RESPONSE>");
        assertEquals("40919958", gift.pin());
        assertTrue(gift.leyenda().contains("1. Visita la pagina"));

        GestopagoXml.RespuestaTx timeout = GestopagoXml.leerTransaccion("<RESPONSE><NUM_AUTORIZACION>-1</NUM_AUTORIZACION><MENSAJE><CODIGO>82</CODIGO><TEXTO>Tiempo de espera alcanzado, la transacción no ha sido registrada</TEXTO></MENSAJE></RESPONSE>");
        assertFalse(timeout.exitosa());
        assertEquals("82", timeout.codigo());

        GestopagoXml.RespuestaTx noAplicada = GestopagoXml.leerTransaccion("<RESPONSE><NUM_AUTORIZACION>0</NUM_AUTORIZACION><MENSAJE><CODIGO>70</CODIGO><TEXTO>La transaccion no fue aplicada</TEXTO><ID_TX>-1</ID_TX></MENSAJE></RESPONSE>");
        assertEquals("70", noAplicada.codigo());
    }
}
