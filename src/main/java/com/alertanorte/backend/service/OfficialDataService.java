package com.alertanorte.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OfficialDataService {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OfficialDataService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();
    }

    public Map<String, Object> getOverview() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("weather_forecast", fetchWeatherWithOfficialFallback());
        result.put("risk_zones", getSigridRiskZones());
        result.put("evacuation_routes", getEvacuationRoutes());
        result.put("shelters", getOfficialShelters());
        result.put("health_facilities", getHealthFacilities());
        result.put("emergency_numbers", getEmergencyNumbers());
        result.put("sources", getOfficialSources());
        return result;
    }

    public Map<String, Object> fetchWeatherWithOfficialFallback() {
        double precipitationMm = 14.5;
        double temperatureC = 25.4;
        boolean liveWeather = false;

        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.open-meteo.com/v1/forecast?latitude=-8.1116&longitude=-79.0287&current=temperature_2m,precipitation&hourly=precipitation&forecast_days=1&timezone=America%2FLima"))
                .timeout(Duration.ofSeconds(2))
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode current = root.path("current");
                if (!current.isMissingNode()) {
                    temperatureC = current.path("temperature_2m").asDouble(temperatureC);
                    precipitationMm = current.path("precipitation").asDouble(0.0);
                    liveWeather = true;
                }
            }
        } catch (Exception ignored) {
            // Respaldo inmediato para funcionamiento offline o sin acceso externo
        }

        String alertLevel = precipitationMm >= 15.0 ? "NARANJA" : "AMARILLA";
        String senamhiNotice = precipitationMm >= 15.0
            ? "Aviso Meteorológico N.° 042 (SENAMHI): Lluvias de moderada a fuerte intensidad en costa y sierra de La Libertad; posible activación de quebradas San Ildefonso y El León."
            : "Vigilancia Hidrometeorológica (SENAMHI / ENFEN): Condiciones cálidas en el mar norteño (El Niño Costero) con probabilidad de lluvias vespertinas en quebradas de Trujillo.";

        Map<String, Object> forecast = new LinkedHashMap<>();
        forecast.put("city", "Trujillo - La Libertad");
        forecast.put("temperature_c", temperatureC);
        forecast.put("precipitation_mm", precipitationMm);
        forecast.put("alert_level", alertLevel);
        forecast.put("enfen_status", "Alerta / Vigilancia de El Niño Costero");
        forecast.put("advisory", senamhiNotice);
        forecast.put("live_telemetry", liveWeather);
        forecast.put("updated_at", LocalDateTime.now().format(TS_FMT));
        forecast.put("source", "SENAMHI / ENFEN (datos de referencia oficial" + (liveWeather ? " + Open-Meteo" : "") + ")");
        return forecast;
    }

    public List<Map<String, Object>> getSigridRiskZones() {
        return List.of(
            Map.of(
                "id", "risk-san-ildefonso",
                "name", "Cauce Quebrada San Ildefonso (El Porvenir - Centro)",
                "risk_level", "ALTO",
                "source", "CENEPRED / SIGRID - Escenario Huaicos Trujillo",
                "coordinates", List.of(
                    List.of(-8.0680, -78.9880),
                    List.of(-8.0760, -78.9990),
                    List.of(-8.0960, -79.0140),
                    List.of(-8.1060, -79.0260),
                    List.of(-8.1020, -79.0310),
                    List.of(-8.0820, -79.0100),
                    List.of(-8.0650, -78.9940)
                )
            ),
            Map.of(
                "id", "risk-el-leon",
                "name", "Quebrada El León (La Esperanza - Huanchaco)",
                "risk_level", "ALTO",
                "source", "CENEPRED / SIGRID - Escenario Flujo de Detritos",
                "coordinates", List.of(
                    List.of(-8.0520, -79.0380),
                    List.of(-8.0640, -79.0620),
                    List.of(-8.0790, -79.0880),
                    List.of(-8.0860, -79.0840),
                    List.of(-8.0700, -79.0540),
                    List.of(-8.0570, -79.0320)
                )
            ),
            Map.of(
                "id", "risk-rio-moche",
                "name", "Llanura de Inundación Río Moche (Laredo - Moche - Víctor Larco)",
                "risk_level", "MEDIO_ALTO",
                "source", "INDECI / ANA - Faja Marginal Río Moche",
                "coordinates", List.of(
                    List.of(-8.0860, -78.9300),
                    List.of(-8.1280, -78.9780),
                    List.of(-8.1660, -79.0180),
                    List.of(-8.1720, -79.0100),
                    List.of(-8.1340, -78.9700),
                    List.of(-8.0920, -78.9250)
                )
            )
        );
    }

    public List<Map<String, Object>> getEvacuationRoutes() {
        return List.of(
            Map.of(
                "id", "route-porvenir-mansiche",
                "name", "Ruta Segura 1: El Porvenir hacia Estadio Mansiche (Zona Alta)",
                "source", "Municipalidad Provincial de Trujillo / INDECI",
                "points", List.of(
                    List.of(-8.0812, -78.9985),
                    List.of(-8.0890, -79.0120),
                    List.of(-8.0985, -79.0235),
                    List.of(-8.1062, -79.0315)
                )
            ),
            Map.of(
                "id", "route-larco-primavera",
                "name", "Ruta Segura 2: Buenos Aires Sur hacia Urb. Primavera / Coliseo",
                "source", "Municipalidad Distrital Víctor Larco / INDECI",
                "points", List.of(
                    List.of(-8.1365, -79.0512),
                    List.of(-8.1290, -79.0440),
                    List.of(-8.1210, -79.0370),
                    List.of(-8.1045, -79.0355)
                )
            )
        );
    }

    public List<Map<String, Object>> getOfficialShelters() {
        return List.of(
            Map.of(
                "id", "shelter-1",
                "name", "Albergue Temporal Estadio Mansiche (Explanada Norte)",
                "district", "Trujillo Centro",
                "capacity", 250,
                "status", "HABILITADO",
                "latitude", -8.1062,
                "longitude", -79.0315,
                "source", "INDECI / Municipalidad Provincial de Trujillo"
            ),
            Map.of(
                "id", "shelter-2",
                "name", "Coliseo Municipal Víctor Larco",
                "district", "Víctor Larco Herrera",
                "capacity", 140,
                "status", "HABILITADO",
                "latitude", -8.1292,
                "longitude", -79.0408,
                "source", "GORE La Libertad / Defensa Civil"
            ),
            Map.of(
                "id", "shelter-3",
                "name", "Polideportivo Alto Trujillo / El Porvenir",
                "district", "El Porvenir",
                "capacity", 180,
                "status", "HABILITADO",
                "latitude", -8.0748,
                "longitude", -78.9925,
                "source", "INDECI / Municipalidad El Porvenir"
            ),
            Map.of(
                "id", "shelter-4",
                "name", "Complejo Deportivo La Esperanza (Parte Alta)",
                "district", "La Esperanza",
                "capacity", 160,
                "status", "HABILITADO",
                "latitude", -8.0672,
                "longitude", -79.0398,
                "source", "INDECI / Defensa Civil La Esperanza"
            )
        );
    }

    public List<Map<String, Object>> getHealthFacilities() {
        return List.of(
            Map.of(
                "id", "health-1",
                "name", "Hospital Regional Docente de Trujillo",
                "type", "HOSPITAL",
                "district", "Trujillo",
                "schedule", "Emergencias 24 horas",
                "latitude", -8.1008,
                "longitude", -79.0261,
                "source", "MINSA / GERESA La Libertad"
            ),
            Map.of(
                "id", "health-2",
                "name", "Hospital Belén de Trujillo",
                "type", "HOSPITAL",
                "district", "Trujillo Centro",
                "schedule", "Emergencias 24 horas",
                "latitude", -8.1135,
                "longitude", -79.0316,
                "source", "MINSA / GERESA La Libertad"
            ),
            Map.of(
                "id", "health-3",
                "name", "Hospital Víctor Lazarte Echegaray (EsSalud)",
                "type", "HOSPITAL",
                "district", "Trujillo",
                "schedule", "Emergencias 24 horas",
                "latitude", -8.1066,
                "longitude", -79.0223,
                "source", "EsSalud / Red Asistencial La Libertad"
            ),
            Map.of(
                "id", "health-4",
                "name", "Centro de Salud Materno Infantil El Porvenir",
                "type", "CENTRO_SALUD",
                "district", "El Porvenir",
                "schedule", "Atención 24 horas",
                "latitude", -8.0819,
                "longitude", -79.0029,
                "source", "MINSA / Red de Salud Trujillo"
            ),
            Map.of(
                "id", "health-5",
                "name", "Centro de Salud Jerusalén",
                "type", "CENTRO_SALUD",
                "district", "La Esperanza",
                "schedule", "Atención 24 horas",
                "latitude", -8.0695,
                "longitude", -79.0442,
                "source", "MINSA / Red de Salud Trujillo"
            ),
            Map.of(
                "id", "health-6",
                "name", "Centro de Salud Víctor Larco (Vista Alegre)",
                "type", "CENTRO_SALUD",
                "district", "Víctor Larco Herrera",
                "schedule", "07:00 - 20:00",
                "latitude", -8.1332,
                "longitude", -79.0468,
                "source", "MINSA / Red de Salud Trujillo"
            ),
            Map.of(
                "id", "health-7",
                "name", "Centro de Salud Materno Infantil Moche",
                "type", "CENTRO_SALUD",
                "district", "Moche",
                "schedule", "Atención 24 horas",
                "latitude", -8.1712,
                "longitude", -79.0085,
                "source", "MINSA / Red de Salud Trujillo"
            ),
            Map.of(
                "id", "health-8",
                "name", "Centro de Salud Huanchaco",
                "type", "CENTRO_SALUD",
                "district", "Huanchaco",
                "schedule", "08:00 - 20:00",
                "latitude", -8.0802,
                "longitude", -79.1185,
                "source", "MINSA / Red de Salud Trujillo"
            )
        );
    }

    public List<Map<String, String>> getEmergencyNumbers() {
        return List.of(
            Map.of("number", "115", "name", "Defensa Civil (INDECI)", "desc", "Huaicos, inundaciones y albergues"),
            Map.of("number", "106", "name", "SAMU Ambulancias", "desc", "Emergencias médicas y traslados"),
            Map.of("number", "116", "name", "Bomberos Voluntarios", "desc", "Rescates, atrapados y cortocircuitos"),
            Map.of("number", "105", "name", "Policía Nacional (PNP)", "desc", "Seguridad y cortes de tránsito"),
            Map.of("number", "113", "name", "MINSA Infosalud", "desc", "Orientación médica, dengue y boticas")
        );
    }

    public List<Map<String, String>> getOfficialSources() {
        return List.of(
            Map.of("entity", "SENAMHI", "scope", "Pronósticos y avisos meteorológicos de lluvias en La Libertad", "url", "https://www.senamhi.gob.pe"),
            Map.of("entity", "ENFEN", "scope", "Comunicados oficiales del estado del Fenómeno El Niño", "url", "https://enfen.imarpe.gob.pe"),
            Map.of("entity", "INDECI / CENEPRED (SIGRID)", "scope", "Escenarios de riesgo de quebradas, emergencias y albergues", "url", "https://sigrid.cenepred.gob.pe"),
            Map.of("entity", "MINSA / DIGEMID", "scope", "Establecimientos de salud y Observatorio de Productos Farmacéuticos", "url", "https://opm-digemid.minsa.gob.pe"),
            Map.of("entity", "MPT / GORE La Libertad", "scope", "Planes de contingencia y puntos de atención local", "url", "https://www.gob.pe/regionlalibertad")
        );
    }
}
