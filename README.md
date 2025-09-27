# Magnalio - Sistema de Pagos y Aprobaciones

Este es un monorepo que contiene tanto el backend como el frontend del sistema Magnalio.

## Estructura del Proyecto

```
magnalio/
├── magnalio/         # Backend (Spring Boot)
├── magnalio-panel/   # Frontend (Astro)
├── eureka-server/    # Servidor de descubrimiento
├── loadtest/         # Pruebas de carga
└── docker-compose.yml
```

## Backend (Spring Boot)

El backend está ubicado en la carpeta `magnalio/` y es una aplicación Spring Boot con:

- API REST para gestión de pagos
- Sistema de aprobaciones
- Integración con base de datos
- Microservicios con Eureka

### Ejecutar el Backend

```bash
cd magnalio
mvn spring-boot:run
```

## Frontend (Astro)

El frontend está ubicado en la carpeta `magnalio-panel/` y es una aplicación Astro con:

- Panel de administración
- Gestión de proveedores
- Sistema de aprobaciones
- Interfaz para pagos

### Ejecutar el Frontend

```bash
cd magnalio-panel
pnpm install
pnpm dev
```

## Desarrollo

### Requisitos

- Java 11+
- Maven 3.6+
- Node.js 18+
- pnpm

### Ejecutar todo el sistema

```bash
# Usar Docker Compose para ejecutar todos los servicios
docker-compose up
```

## Contribuir

1. Fork el repositorio
2. Crea una rama para tu feature (`git checkout -b feature/AmazingFeature`)
3. Commit tus cambios (`git commit -m 'Add some AmazingFeature'`)
4. Push a la rama (`git push origin feature/AmazingFeature`)
5. Abre un Pull Request
