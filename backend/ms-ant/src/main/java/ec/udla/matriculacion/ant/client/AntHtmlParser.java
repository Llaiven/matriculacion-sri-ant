package ec.udla.matriculacion.ant.client;

import ec.udla.matriculacion.ant.dto.Citacion;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extrae los puntos y las citaciones del HTML de la ANT.
 * El portal no es una API: si cambia su maquetación, este es el único punto a ajustar.
 */
@Component
public class AntHtmlParser {

    private static final Pattern PUNTOS = Pattern.compile("(?i)puntos?\\s*(?:de\\s+licencia)?\\s*[:=]?\\s*(\\d{1,2})\\b");

    public record Resultado(boolean valido, Integer puntos, List<Citacion> citaciones) {
    }

    public Resultado parse(String html) {
        if (html == null || html.isBlank()) {
            return new Resultado(false, null, List.of());
        }
        Document doc = Jsoup.parse(html);
        String texto = doc.text();

        // Una página de error del servidor no es "respuesta adecuada" → no se guarda en caché
        String lower = texto.toLowerCase();
        if (lower.contains("http status 500") || lower.contains("service unavailable")
                || lower.contains("error interno") || lower.contains("exception")) {
            return new Resultado(false, null, List.of());
        }

        Integer puntos = null;
        Matcher m = PUNTOS.matcher(texto);
        if (m.find()) {
            puntos = Integer.parseInt(m.group(1));
        }

        List<Citacion> citaciones = extraerTabla(doc);
        // Es válida si se reconoció alguna estructura (puntos o tabla)
        boolean valido = puntos != null || !citaciones.isEmpty() || lower.contains("citaci");
        return new Resultado(valido, puntos, citaciones);
    }

    private List<Citacion> extraerTabla(Document doc) {
        List<Citacion> lista = new ArrayList<>();
        for (Element table : doc.select("table")) {
            Elements rows = table.select("tr");
            if (rows.size() < 2) {
                continue;
            }
            List<String> headers = rows.get(0).select("th,td").stream().map(Element::text).toList();
            boolean esTablaCitaciones = headers.stream()
                    .anyMatch(h -> h.toLowerCase().matches(".*(citaci|infracci|placa|valor|fecha).*"));
            if (!esTablaCitaciones || headers.size() < 2) {
                continue;
            }
            for (int i = 1; i < rows.size(); i++) {
                List<String> cells = rows.get(i).select("td").stream().map(Element::text).toList();
                if (cells.size() != headers.size() || cells.stream().allMatch(String::isBlank)) {
                    continue;
                }
                Map<String, String> campos = new LinkedHashMap<>();
                for (int c = 0; c < headers.size(); c++) {
                    campos.put(headers.get(c), cells.get(c));
                }
                lista.add(new Citacion(campos));
            }
            if (!lista.isEmpty()) {
                break;
            }
        }
        return lista;
    }
}
