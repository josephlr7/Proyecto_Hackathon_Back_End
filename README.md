# AlertaNorte — Backend API (Java 21 + Spring Boot 3.4.5)

API REST para la plataforma comunitaria de emergencias por el **Fenómeno El Niño** (Trujillo / La Libertad), con soporte para validación en 2 niveles, fusión geoespacial (150 m), sincronización *Outbox* offline-first, datos meteorológicos/SIGRID, salud y asistente de IA.

## Requisitos
- **Java 21+** (incluye Maven Wrapper `./mvnw` y `mvnw.cmd`)

## Ejecución local (Perfil H2 embebido)

```powershell
.\mvnw.cmd spring-boot:run
```

El servidor inicia en `http://localhost:3001` con datos seed automáticos (`7` incidentes, `2` comentarios, `8` publicaciones de ayuda y `8` insumos de salud).

## Pruebas automatizadas

```powershell
.\mvnw.cmd test
```

## Despliegue en Render / Docker con PostgreSQL (Neon / Supabase / Render Postgres)

Variables de entorno requeridas en producción:
- `SPRING_PROFILES_ACTIVE=postgres`
- `DB_URL` *(o por separado `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_SSLMODE=require`)*
- `DB_USER` y `DB_PASS`
- `ADMIN_PIN` *(PIN de perfil Autoridad COER, por defecto `2026`)*
- `ADMIN_SECRET` *(clave secreta para firma HMAC-SHA256 de tokens)*
- `GEMINI_API_KEY` *(opcional, para chat IA generativa)*
