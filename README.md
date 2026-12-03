# Sistema de Gestión de Reuniones Académicas

Aplicación web full-stack para gestionar solicitudes, aprobaciones, reprogramaciones y evaluaciones de reuniones entre estudiantes, docentes y coordinadores.

## Arquitectura y Tecnologías
- **Frontend:** React + Vite + Axios + Bootstrap 5
- **Backend:** Java + Spring Boot 3.2.5 + Spring Security + Spring Data JPA
- **Base de Datos:** PostgreSQL (Neon.tech)
- **Documentación API:** Swagger UI / OpenAPI 3 (`/swagger-ui/index.html`)

## Enlaces de Despliegue
- **Aplicación Web (Frontend):** *(Pendiente URL de Vercel)*
- **API REST (Backend):** *(Pendiente URL de Render)*
- **Documentación Swagger UI:** *(Pendiente URL de Render)*/swagger-ui/index.html

## Ejecución Local
1. **Backend:** Configurar variables de entorno de PostgreSQL y ejecutar `mvn spring-boot:run` dentro de `/backend` (puerto `8181`).
2. **Frontend:** Ejecutar `npm install` y `npm run dev` dentro de `/frontend` (puerto `5173`).
