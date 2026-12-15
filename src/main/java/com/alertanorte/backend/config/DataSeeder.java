package com.alertanorte.backend.config;

import com.alertanorte.backend.model.*;
import com.alertanorte.backend.repository.HelpPostRepository;
import com.alertanorte.backend.repository.IncidentCommentRepository;
import com.alertanorte.backend.repository.IncidentConfirmationRepository;
import com.alertanorte.backend.repository.IncidentRepository;
import com.alertanorte.backend.repository.MedicineResourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final IncidentRepository incidentRepository;
    private final IncidentConfirmationRepository confirmationRepository;
    private final IncidentCommentRepository commentRepository;
    private final HelpPostRepository helpPostRepository;
    private final MedicineResourceRepository medicineRepository;

    public DataSeeder(
        IncidentRepository incidentRepository,
        IncidentConfirmationRepository confirmationRepository,
        IncidentCommentRepository commentRepository,
        HelpPostRepository helpPostRepository,
        MedicineResourceRepository medicineRepository
    ) {
        this.incidentRepository = incidentRepository;
        this.confirmationRepository = confirmationRepository;
        this.commentRepository = commentRepository;
        this.helpPostRepository = helpPostRepository;
        this.medicineRepository = medicineRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (incidentRepository.count() == 0) {
            seedIncidents();
        }
        if (helpPostRepository.count() == 0) {
            seedHelpPosts();
        }
        if (medicineRepository.count() == 0) {
            seedMedicines();
        }
        log.info(
            "[AlertaNorte DB] Listo: {} incidentes, {} publicaciones de ayuda, {} medicinas/kits",
            incidentRepository.count(),
            helpPostRepository.count(),
            medicineRepository.count()
        );
    }

    private void seedIncidents() {
        List<SeedIncidentSpec> specs = List.of(
            new SeedIncidentSpec(
                "seed-inc-001",
                IncidentType.HUAICO,
                IncidentSeverity.CRITICA,
                IncidentStatus.REPORTADO,
                "El Porvenir - Quebrada San Ildefonso",
                "Flujo activo de lodo y piedras desciende por la calle Hipólito Unanue. El agua está ingresando a las viviendas de la parte baja.",
                -8.0812,
                -78.9985,
                2,
                18
            ),
            new SeedIncidentSpec(
                "seed-inc-002",
                IncidentType.INUNDACION,
                IncidentSeverity.CRITICA,
                IncidentStatus.CONFIRMADO,
                "Víctor Larco - Buenos Aires Sur (Av. Larco cdra. 14)",
                "Aniego severo supera los 45 cm de altura e impide el tránsito vehicular y peatonal. Se requiere motobomba urgente.",
                -8.1365,
                -79.0512,
                5,
                42
            ),
            new SeedIncidentSpec(
                "seed-inc-003",
                IncidentType.VIA_BLOQUEADA,
                IncidentSeverity.MEDIA,
                IncidentStatus.CONFIRMADO,
                "Moche - Puente Moche (Panamericana Norte)",
                "Acumulación de sedimentos y caída de poste eléctrico restringen el paso en un carril sentido sur a norte.",
                -8.1632,
                -79.0108,
                3,
                65
            ),
            new SeedIncidentSpec(
                "seed-inc-004",
                IncidentType.RIESGO_DESBORDE,
                IncidentSeverity.CRITICA,
                IncidentStatus.REPORTADO,
                "Laredo - Ribera del Río Moche (Sector Quirihuac)",
                "Caudal del río aumentó rápidamente tras lluvias en la sierra; el agua está a menos de 40 cm del borde de la defensa ribereña.",
                -8.0845,
                -78.9390,
                1,
                28
            ),
            new SeedIncidentSpec(
                "seed-inc-005",
                IncidentType.INUNDACION,
                IncidentSeverity.MEDIA,
                IncidentStatus.REPORTADO,
                "La Esperanza - Parte Alta (Av. Indoamérica)",
                "Escorrentía fuerte desde las partes altas ha colapsado los buzones de desagüe en tres cuadras.",
                -8.0715,
                -79.0435,
                0,
                12
            ),
            new SeedIncidentSpec(
                "seed-inc-006",
                IncidentType.VIA_BLOQUEADA,
                IncidentSeverity.BAJA,
                IncidentStatus.ATENDIDO,
                "Huanchaco - Curva del Sun (Vía Costanera)",
                "Lodo y ramas sobre la calzada fueron despejados por cuadrilla municipal; tránsito restablecido con precaución.",
                -8.0942,
                -79.1064,
                4,
                140
            ),
            new SeedIncidentSpec(
                "seed-inc-007",
                IncidentType.HUAICO,
                IncidentSeverity.MEDIA,
                IncidentStatus.CONFIRMADO,
                "Florencia de Mora - Calle 20 de Junio",
                "Deslizamiento menor de tierra húmeda cubre la vereda y bloquea el acceso de ambulancias hacia la posta local.",
                -8.0858,
                -79.0215,
                3,
                55
            )
        );

        LocalDateTime now = LocalDateTime.now();
        for (SeedIncidentSpec spec : specs) {
            LocalDateTime ts = now.minusMinutes(spec.minutesAgo());
            Incident incident = new Incident();
            incident.setClientUuid(spec.clientUuid());
            incident.setType(spec.type());
            incident.setSeverity(spec.severity());
            incident.setStatus(spec.status());
            incident.setZone(spec.zone());
            incident.setDescription(spec.description());
            incident.setLatitude(spec.latitude());
            incident.setLongitude(spec.longitude());
            incident.setConfirmationsCount(spec.confirmationsCount());
            incident.setCreatedAt(ts);
            incident.setUpdatedAt(ts);

            Incident saved = incidentRepository.save(incident);
            for (int i = 1; i <= spec.confirmationsCount(); i++) {
                IncidentConfirmation conf = new IncidentConfirmation();
                conf.setIncident(saved);
                conf.setDeviceId("seed-neighbor-" + i);
                conf.setClientUuid(spec.clientUuid() + "-conf-" + i);
                conf.setCreatedAt(ts);
                confirmationRepository.save(conf);
            }

            if ("seed-inc-001".equals(spec.clientUuid())) {
                IncidentComment c1 = new IncidentComment();
                c1.setClientUuid("seed-comment-001");
                c1.setIncident(saved);
                c1.setAuthorName("Vecina Juana Ríos (Mz. B)");
                c1.setAuthorRole("CIUDADANO");
                c1.setContent("El agua ya llegó hasta la esquina del colegio; por favor no pasen con motos.");
                c1.setCreatedAt(ts.plusMinutes(5));
                commentRepository.save(c1);

                IncidentComment c2 = new IncidentComment();
                c2.setClientUuid("seed-comment-002");
                c2.setIncident(saved);
                c2.setAuthorName("Brigada Vecinal El Porvenir");
                c2.setAuthorRole("CIUDADANO");
                c2.setContent("Estamos colocando sacos en la cuadra 4 y guiando hacia el Polideportivo.");
                c2.setCreatedAt(ts.plusMinutes(9));
                commentRepository.save(c2);
            }
        }
    }

    private void seedHelpPosts() {
        List<SeedHelpSpec> specs = List.of(
            new SeedHelpSpec(
                HelpPostType.DEMANDA,
                "AGUA",
                "Agua potable urgente para 15 familias aisladas",
                "Corte total de agua desde ayer por rotura de tubería matriz tras el paso del huaico. Hay niños y adultos mayores.",
                "Alto Trujillo - Barrio 3 (Mz. K)",
                "Rosa Mendoza",
                "949123456",
                HelpPostStatus.ABIERTO,
                25
            ),
            new SeedHelpSpec(
                HelpPostType.DEMANDA,
                "EVACUACION",
                "Evacuación para adulto mayor en silla de ruedas",
                "El agua está entrando al primer piso y necesitamos ayuda con vehículo alto para trasladarlo a casa de familiares en Centro.",
                "El Porvenir - Av. Sánchez Carrión cdra. 8",
                "Luis Quispe",
                "948221334",
                HelpPostStatus.ABIERTO,
                15
            ),
            new SeedHelpSpec(
                HelpPostType.DEMANDA,
                "VIVERES",
                "Víveres no perecibles y leche para albergue temporal",
                "Estamos alojando a 22 vecinos evacuados en la losa deportiva. Se necesita arroz, conservas, agua y pañales.",
                "Víctor Larco - Coliseo Municipal",
                "María Elena Chávez",
                "947556789",
                HelpPostStatus.EN_COORDINACION,
                50
            ),
            new SeedHelpSpec(
                HelpPostType.DEMANDA,
                "ABRIGO",
                "Frazadas, colchonetas y plásticos para techos",
                "Lluvia intensa filtró techos de calamina en 6 viviendas precarias. Necesitamos rollos de plástico grueso y frazadas.",
                "La Esperanza - Sector Jerusalén",
                "Jorge Valverde",
                "944332211",
                HelpPostStatus.ABIERTO,
                35
            ),
            new SeedHelpSpec(
                HelpPostType.OFERTA,
                "TRANSPORTE",
                "Camioneta 4x4 disponible para evacuación o carga",
                "Disponible hasta las 11:00 p. m. para trasladar personas vulnerables o llevar agua/víveres a zonas con barro.",
                "Trujillo Centro - Óvalo Papal",
                "Carlos Paredes",
                "948654321",
                HelpPostStatus.ABIERTO,
                20
            ),
            new SeedHelpSpec(
                HelpPostType.OFERTA,
                "ACOPIO",
                "Punto de acopio vecinal y estación de carga eléctrica",
                "Contamos con generador eléctrico para cargar celulares y recepción de donaciones de agua, ropa seca y botas.",
                "Urb. Primavera - Parroquia San Esteban",
                "Ana Sofía Rojas",
                "949876543",
                HelpPostStatus.ABIERTO,
                70
            ),
            new SeedHelpSpec(
                HelpPostType.OFERTA,
                "VOLUNTARIOS",
                "Brigada de 6 voluntarios con palas, picos y botas",
                "Equipo juvenil organizado listo para apoyar en llenado de sacos terreros o limpieza de accesos bloqueados.",
                "Florencia de Mora - Plaza de Armas",
                "Diego Morales",
                "946112233",
                HelpPostStatus.EN_COORDINACION,
                45
            ),
            new SeedHelpSpec(
                HelpPostType.OFERTA,
                "INSUMOS",
                "200 sacos terreros y botiquín de primeros auxilios",
                "Entregados a la junta vecinal de la zona baja para contención de agua en las esquinas críticas.",
                "Moche Pueblo - Plaza Principal",
                "Elena Torres",
                "945998877",
                HelpPostStatus.ATENDIDO,
                120
            )
        );

        LocalDateTime now = LocalDateTime.now();
        int idx = 1;
        for (SeedHelpSpec spec : specs) {
            LocalDateTime ts = now.minusMinutes(spec.minutesAgo());
            HelpPost post = new HelpPost();
            post.setClientUuid("seed-help-" + String.format("%03d", idx++));
            post.setPostType(spec.postType());
            post.setCategory(spec.category());
            post.setTitle(spec.title());
            post.setDescription(spec.description());
            post.setZone(spec.zone());
            post.setContactName(spec.contactName());
            post.setContactPhone(spec.contactPhone());
            post.setStatus(spec.status());
            post.setCreatedAt(ts);
            post.setUpdatedAt(ts);
            helpPostRepository.save(post);
        }
    }

    private void seedMedicines() {
        List<SeedMedicineSpec> specs = List.of(
            new SeedMedicineSpec("Sales de Rehidratación Oral (sobre)", "HIDRATACION", "Botica Solidaria Municipal", "Trujillo Centro", "Av. España 1240", 1.50, "DISPONIBLE", false, true, "949100201", "Observatorio DIGEMID / MINSA"),
            new SeedMedicineSpec("Paracetamol 500mg (blíster x10)", "BOTIQUIN", "Botica de Turno Víctor Larco", "Víctor Larco", "Av. Larco 1120", 2.00, "DISPONIBLE", false, true, "948200302", "Observatorio DIGEMID / MINSA"),
            new SeedMedicineSpec("Repelente DEET 15% (prevención dengue)", "DENGUE_PREVENCION", "Botica Solidaria Municipal", "Trujillo Centro", "Av. España 1240", 14.90, "DISPONIBLE", false, true, "949100201", "MINSA / Prevención Dengue"),
            new SeedMedicineSpec("Pastillas Potabilizadoras de Agua (x20)", "AGUA_SEGURA", "Farmacia Comunitaria El Porvenir", "El Porvenir", "Av. Pumacahua 650", 8.50, "STOCK_BAJO", false, true, "947300403", "DIGESA / MINSA"),
            new SeedMedicineSpec("Kit Botiquín Básico de Emergencia", "BOTIQUIN", "Botica Santa Rosa", "La Esperanza", "Av. José G. Condorcanqui 980", 24.00, "DISPONIBLE", false, true, "946400504", "INDECI / MINSA"),
            new SeedMedicineSpec("Mosquitero Impregnado Familiar", "DENGUE_PREVENCION", "Centro de Salud Materno El Porvenir", "El Porvenir", "Av. Sánchez Carrión cdra. 4", 0.00, "DISPONIBLE", false, false, "945500605", "MINSA / GERESA La Libertad"),
            new SeedMedicineSpec("Suero Fisiológico 0.9% 500ml", "HIDRATACION", "Botica de Turno Víctor Larco", "Víctor Larco", "Av. Larco 1120", 6.50, "DISPONIBLE", false, true, "948200302", "Observatorio DIGEMID / MINSA"),
            new SeedMedicineSpec("Amoxicilina 500mg (solo con receta)", "ANTIBIOTICO_RECETA", "Botica Santa Rosa", "La Esperanza", "Av. José G. Condorcanqui 980", 7.80, "STOCK_BAJO", true, true, "946400504", "Observatorio DIGEMID (Venta bajo receta)")
        );

        for (SeedMedicineSpec spec : specs) {
            MedicineResource m = new MedicineResource();
            m.setName(spec.name());
            m.setCategory(spec.category());
            m.setPharmacyName(spec.pharmacyName());
            m.setDistrict(spec.district());
            m.setAddress(spec.address());
            m.setReferencePricePen(spec.price());
            m.setStockStatus(spec.stockStatus());
            m.setRequiresPrescription(spec.requiresPrescription());
            m.setDeliveryAvailable(spec.deliveryAvailable());
            m.setContactPhone(spec.phone());
            m.setSourceCitation(spec.source());
            medicineRepository.save(m);
        }
    }

    private record SeedIncidentSpec(
        String clientUuid,
        IncidentType type,
        IncidentSeverity severity,
        IncidentStatus status,
        String zone,
        String description,
        Double latitude,
        Double longitude,
        int confirmationsCount,
        int minutesAgo
    ) {}

    private record SeedHelpSpec(
        HelpPostType postType,
        String category,
        String title,
        String description,
        String zone,
        String contactName,
        String contactPhone,
        HelpPostStatus status,
        int minutesAgo
    ) {}

    private record SeedMedicineSpec(
        String name,
        String category,
        String pharmacyName,
        String district,
        String address,
        double price,
        String stockStatus,
        boolean requiresPrescription,
        boolean deliveryAvailable,
        String phone,
        String source
    ) {}
}
