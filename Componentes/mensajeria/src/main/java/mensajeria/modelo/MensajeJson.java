package mensajeria.modelo;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Convierte Mensaje &lt;-&gt; String JSON. Sobre fijo; el campo "contenido" es un JSON INCRUSTADO
 * (no un String escapado) que mensajería no interpreta:
 * {"version":1,"tipo":"NORMAL","accion":null,"remitente":"Pedro","destinatario":"Luis",
 *  "origen":{"ip":"127.0.0.1","puerto":5000},"destino":{"ip":"127.0.0.1","puerto":5001},
 *  "timestamp":1763618400000,"contenido":{"evento":"LINEA_TRAZADA","datos":{"fila":2,"columna":3}}}
 * Lector tolerante: se ignoran campos desconocidos.
 */
public final class MensajeJson {
    private MensajeJson() { }

    public static String aJson(Mensaje m) {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("version", BigDecimal.valueOf(m.getVersion()));
        o.put("tipo", m.getTipo().name());
        o.put("accion", m.getAccion() == null ? null : m.getAccion().name());
        o.put("remitente", m.getRemitente());
        o.put("destinatario", m.getDestinatario());
        o.put("origen", direccion(m.getDireccionOrigen()));
        o.put("destino", direccion(m.getDireccionDestino()));
        o.put("timestamp", BigDecimal.valueOf(m.getTimestamp()));
        o.put("contenido", m.getContenido() == null ? null : JsonMinimo.parsear(m.getContenido()));
        return JsonMinimo.escribir(o);
    }

    /** @throws IllegalArgumentException si el JSON es inválido o le faltan campos obligatorios. */
    public static Mensaje desdeJson(String json) {
        Map<String, Object> o = objeto(JsonMinimo.parsear(json));
        int version = o.get("version") == null ? Mensaje.VERSION_ACTUAL : entero(o.get("version"), "version");
        TipoMensaje tipo = enumeracion(TipoMensaje.class, texto(o, "tipo", true), "tipo");
        String accionTxt = texto(o, "accion", false);
        AccionAdministrativa accion = accionTxt == null ? null
                : enumeracion(AccionAdministrativa.class, accionTxt, "accion");
        Object ts = o.get("timestamp");
        long timestamp = ts == null ? 0L : largo(ts, "timestamp");
        Object cont = o.get("contenido");
        return new Mensaje(version, tipo, accion, texto(o, "remitente", false), texto(o, "destinatario", false),
                cont == null ? null : JsonMinimo.escribir(cont),
                direccion(o.get("origen")), direccion(o.get("destino")), timestamp);
    }

    public static boolean esJsonValido(String texto) {
        return texto != null && JsonMinimo.esValido(texto);
    }

    /** Contenido plano de REGISTRAR_BUZON / DESACTIVAR_BUZON: {nombreJugador, ip, puerto}. */
    public static String entradaAJson(EntradaDirectorio e) {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("nombreJugador", e.getNombreJugador());
        o.put("ip", e.getDireccion().getIp());
        o.put("puerto", BigDecimal.valueOf(e.getDireccion().getPuerto()));
        return JsonMinimo.escribir(o);
    }

    public static EntradaDirectorio entradaDesdeJson(String json) {
        Map<String, Object> o = objeto(JsonMinimo.parsear(json));
        String nombre = texto(o, "nombreJugador", true);
        String ip = texto(o, "ip", true);
        int puerto = entero(o.get("puerto"), "puerto");
        return new EntradaDirectorio(nombre, new DireccionFisica(ip, puerto));
    }

    // ---------------- auxiliares ----------------
    private static Map<String, Object> direccion(DireccionFisica d) {
        if (d == null) return null;
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("ip", d.getIp());
        o.put("puerto", BigDecimal.valueOf(d.getPuerto()));
        return o;
    }

    private static DireccionFisica direccion(Object v) {
        if (v == null) return null;
        Map<String, Object> o = objeto(v);
        return new DireccionFisica(texto(o, "ip", true), entero(o.get("puerto"), "puerto"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> objeto(Object v) {
        if (!(v instanceof Map)) throw new IllegalArgumentException("se esperaba un objeto JSON");
        return (Map<String, Object>) v;
    }

    private static String texto(Map<String, Object> o, String campo, boolean obligatorio) {
        Object v = o.get(campo);
        if (v == null) {
            if (obligatorio) throw new IllegalArgumentException("falta el campo '" + campo + "'");
            return null;
        }
        if (!(v instanceof String s)) throw new IllegalArgumentException("'" + campo + "' debe ser texto");
        return s;
    }

    private static int entero(Object v, String campo) {
        if (!(v instanceof BigDecimal n)) throw new IllegalArgumentException("'" + campo + "' debe ser numérico");
        try { return n.intValueExact(); }
        catch (ArithmeticException ex) { throw new IllegalArgumentException("'" + campo + "' fuera de rango"); }
    }

    private static long largo(Object v, String campo) {
        if (!(v instanceof BigDecimal n)) throw new IllegalArgumentException("'" + campo + "' debe ser numérico");
        try { return n.longValueExact(); }
        catch (ArithmeticException ex) { throw new IllegalArgumentException("'" + campo + "' fuera de rango"); }
    }

    private static <E extends Enum<E>> E enumeracion(Class<E> tipo, String texto, String campo) {
        try { return Enum.valueOf(tipo, texto); }
        catch (IllegalArgumentException ex) { throw new IllegalArgumentException("valor desconocido en '" + campo + "': " + texto); }
    }
}
