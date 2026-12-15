package com.alertanorte.backend.service;

import com.alertanorte.backend.dto.AiChatResponse;
import com.alertanorte.backend.dto.AiTriageResponse;
import com.alertanorte.backend.model.IncidentSeverity;
import com.alertanorte.backend.model.IncidentStatus;
import com.alertanorte.backend.model.IncidentType;
import com.alertanorte.backend.repository.IncidentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AiAssistantService {

    private final IncidentRepository incidentRepository;
    private final OfficialDataService officialDataService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${GEMINI_API_KEY:}")
    private String geminiApiKey;

    public AiAssistantService(
        IncidentRepository incidentRepository,
        OfficialDataService officialDataService,
        ObjectMapper objectMapper
    ) {
        this.incidentRepository = incidentRepository;
        this.officialDataService = officialDataService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();
    }

    public AiChatResponse chat(String rawMessage, String district) {
        long activeCritical = incidentRepository.findAll().stream()
            .filter(i -> i.getSeverity() == IncidentSeverity.CRITICA && i.getStatus() != IncidentStatus.ATENDIDO)
            .count();

        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            String llmReply = tryGeminiChat(rawMessage, district, activeCritical);
            if (llmReply != null && !llmReply.isBlank()) {
                return new AiChatResponse(
                    llmReply,
                    List.of(
                        "Ver albergues y rutas seguras en el mapa",
                        "Consultar números SOS (115 / 106 / 116)",
                        "Reportar incidente en tu zona"
                    ),
                    officialDataService.getEmergencyNumbers(),
                    "gemini",
                    "Orientación preventiva basada en guías INDECI/MINSA. En peligro inminente llama al 115 o 106."
                );
            }
        }

        return buildLocalExpertResponse(rawMessage, district, activeCritical);
    }

    public AiTriageResponse triageIncident(String description, String zone) {
        String text = normalize(description + " " + (zone == null ? "" : zone));

        IncidentType type = IncidentType.INUNDACION;
        if (containsAny(text, "huaico", "lodo", "piedra", "quebrada", "desliz", "san ildefonso", "el leon")) {
            type = IncidentType.HUAICO;
        } else if (containsAny(text, "bloquea", "cerrad", "poste", "puente", "carretera", "transito", "panamericana", "calle cortada")) {
            type = IncidentType.VIA_BLOQUEADA;
        } else if (containsAny(text, "desborde", "rio", "ribera", "crecida", "caudal", "defensa", "moche")) {
            type = IncidentType.RIESGO_DESBORDE;
        }

        IncidentSeverity severity = IncidentSeverity.MEDIA;
        String reasoning;

        if (containsAny(text, "urgente", "atrapad", "nino", "anciano", "adulto mayor", "vivienda", "casas", "entrando", "40 cm", "50 cm", "metro", "rescate", "ambulancia", "electro", "colapso", "lodo y piedras")) {
            severity = IncidentSeverity.CRITICA;
            reasoning = "Detectado riesgo directo sobre viviendas, personas vulnerables o flujo activo de lodo/agua de alto impacto.";
        } else if (containsAny(text, "despejado", "leve", "charco", "menor", "precaucion", "lento")) {
            severity = IncidentSeverity.BAJA;
            reasoning = "Indicadores de afectación acotada o en proceso de mitigación sin peligro inmediato reportado.";
        } else {
            reasoning = "Afectación urbana o de tránsito que requiere validación vecinal y monitoreo preventivo.";
        }

        return new AiTriageResponse(type, severity, reasoning, "local-triage-ai");
    }

    private AiChatResponse buildLocalExpertResponse(String rawMessage, String district, long activeCritical) {
        String q = normalize(rawMessage);
        String zoneCtx = (district != null && !district.isBlank()) ? " en " + district.trim() : " en Trujillo";

        String reply;
        List<String> actions = new ArrayList<>();

        if (containsAny(q, "huaico", "lodo", "quebrada", "san ildefonso", "el leon")) {
            reply = "Ante un huaico o activación de quebrada" + zoneCtx + ":\n"
                + "1. Aléjate de inmediato del cauce y sube hacia zonas altas o pisos superiores.\n"
                + "2. Corta la llave general de luz y gas antes de evacuar.\n"
                + "3. No intentes cruzar corrientes de agua o barro ni a pie ni en vehículo.\n"
                + "4. Albergues cercanos habilitados: Estadio Mansiche (Centro) y Polideportivo Alto Trujillo / El Porvenir.";
            actions.add("Activar capa 'Zonas SIGRID' y 'Rutas Seguras' en el mapa");
            actions.add("Llamar al 115 (Defensa Civil) o 116 (Bomberos)");
            actions.add("Publicar pedido de evacuación en Muro de Ayuda");
        } else if (containsAny(q, "inund", "aniego", "agua en casa", "lluvia", "desborde", "rio")) {
            reply = "Si el agua está subiendo" + zoneCtx + ":\n"
                + "1. Desconecta la energía eléctrica y evita tocar cables o artefactos mojados.\n"
                + "2. Eleva medicinas, documentos en bolsa hermética y víveres.\n"
                + "3. Revisa en el Mapa la capa de Albergues Oficiales (Estadio Mansiche, Coliseo Víctor Larco, Polideportivo El Porvenir).\n"
                + "4. Actualmente hay " + activeCritical + " alertas críticas activas registradas por vecinos.";
            actions.add("Ver albergues y rutas de evacuación en el mapa");
            actions.add("Solicitar motobomba o sacos terreros en Muro de Ayuda");
            actions.add("Llamar al 115 si necesitas evacuación");
        } else if (containsAny(q, "dengue", "fiebre", "medic", "farmacia", "botica", "diarrea", "dolor", "salud", "hospital")) {
            reply = "Orientación preventiva de salud (MINSA / DIGEMID):\n"
                + "• Si hay fiebre alta, dolor detrás de los ojos, dolor abdominal intenso o sangrado: NO te automediques (evita ibuprofeno/aspirina ante sospecha de dengue) y acude de inmediato al Hospital Regional, Hospital Belén o Centro de Salud El Porvenir.\n"
                + "• Usa sales de rehidratación oral ante diarreas y consume solo agua hervida o clorada.\n"
                + "• Puedes consultar disponibilidad y precios referenciales en la pestaña 'Prevención y Salud > Medicinas'.";
            actions.add("Abrir buscador de medicinas y boticas de turno");
            actions.add("Llamar al 113 (MINSA Infosalud) o 106 (SAMU)");
        } else if (containsAny(q, "mochila", "plan", "preven", "preparar", "adulto mayor", "nino")) {
            reply = "Recomendaciones de preparación familiar (INDECI):\n"
                + "• Prepara tu Mochila de Emergencia para 24h: agua (2L por persona), alimentos no perecibles, linterna, radio a pilas, botiquín, repelente y copias de DNI en bolsa sellada.\n"
                + "• Para adultos mayores: incluye medicación crónica para 3 días, lentes/audífonos y tarjeta con teléfono familiar.\n"
                + "• Marca el progreso de tu mochila en 'Prevención y Salud > Plan y Mochila'.";
            actions.add("Abrir Checklist interactivo de Mochila de Emergencia");
            actions.add("Activar 'Modo Lectura Fácil' (Aa+) en la barra superior");
        } else if (containsAny(q, "albergue", "refugio", "evacu", "donde ir", "ruta")) {
            reply = "Puntos de refugio y rutas seguras habilitadas en Trujillo (INDECI / MPT):\n"
                + "• Trujillo Centro: Explanada Estadio Mansiche (cap. 250).\n"
                + "• Víctor Larco: Coliseo Municipal Víctor Larco (cap. 140).\n"
                + "• El Porvenir: Polideportivo Alto Trujillo (cap. 180).\n"
                + "• La Esperanza: Complejo Deportivo Parte Alta (cap. 160).\n"
                + "Activa las capas 'Albergues' y 'Rutas Seguras' en la pestaña Mapa.";
            actions.add("Ver albergues en el Mapa interactivo");
            actions.add("Buscar transporte solidario en Muro de Ayuda");
        } else {
            reply = "Soy el Asistente Ciudadano de AlertaNorte. Puedo guiarte paso a paso ante el Fenómeno El Niño" + zoneCtx + ":\n"
                + "• Qué hacer en caso de huaico, inundación o desborde.\n"
                + "• Albergues oficiales y rutas de evacuación en Trujillo.\n"
                + "• Mochila de emergencia, adultos mayores y prevención del dengue.\n"
                + "• Boticas disponibles y números de emergencia (115, 106, 116, 105, 113).";
            actions.add("Preguntar: ¿Qué hago si entra agua o lodo a mi casa?");
            actions.add("Preguntar: ¿Dónde están los albergues seguros?");
            actions.add("Preguntar: Síntomas de alerta de dengue y boticas");
        }

        return new AiChatResponse(
            reply,
            actions,
            officialDataService.getEmergencyNumbers(),
            "local-expert-ai",
            "Orientación informativa basada en guías INDECI y MINSA. No reemplaza evaluación médica ni órdenes oficiales de evacuación."
        );
    }

    private String tryGeminiChat(String message, String district, long activeCritical) {
        try {
            String prompt = "Eres el asistente de emergencias ciudadanas de Trujillo (Perú) frente al Fenómeno El Niño. "
                + "Responde en español claro, empático, conciso (máximo 5 viñetas), apto para lectura bajo estrés o adultos mayores. "
                + "Contexto actual: hay " + activeCritical + " alertas críticas activas. Distrito del usuario: "
                + (district == null || district.isBlank() ? "Trujillo" : district)
                + ". Si menciona síntomas graves recuerda no automedicarse y acudir al MINSA (113) o SAMU (106). "
                + "Consulta del ciudadano: " + message;

            String bodyJson = objectMapper.writeValueAsString(
                Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))))
            );

            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + geminiApiKey))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(6))
                .POST(HttpRequest.BodyPublishers.ofString(bodyJson))
                .build();

            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(res.body());
                return root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText(null);
            }
        } catch (Exception ignored) {
            // Fallback limpio al motor experto local
        }
        return null;
    }

    private static String normalize(String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
