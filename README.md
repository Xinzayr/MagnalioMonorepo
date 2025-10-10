# Magnalio Stack - Sistema de Pagos y Aprobaciones

Sistema completo de gestión de pagos con aprobaciones, desarrollado con Spring Boot.

## 🚀 Inicio Rápido

**Para stack completo (recomendado para desarrollo):**
```bash
./start.sh           # inicia y sale (no sigue logs)
./start.sh -f        # inicia y sigue logs de app/panel
```

**Para solo backend esencial (más confiable):**
```bash
./start-simple.sh    # inicia y sale (no sigue logs)
./start-simple.sh -f # inicia y sigue logs del backend
```

**Para parar:**
```bash
./stop.sh           # Parar (mantener datos)
./stop.sh clean     # Parar y limpiar todo
```

## ✅ Estado Actual: FUNCIONAL

- ✅ **Backend API**: Completamente funcional
- ✅ **Base de datos**: PostgreSQL con migraciones automáticas
- ✅ **Eureka**: Registro de servicios funcionando
- ⚠️ **Panel UI**: Disponible pero puede tener problemas de construcción por red

## 📋 Servicios Disponibles

| Servicio | URL | Estado |
|----------|-----|--------|
| **Backend API** | http://localhost:8080 | ✅ Funcional |
| **Swagger UI** | http://localhost:8080/swagger-ui.html | ✅ Funcional |
| **Eureka Dashboard** | http://localhost:8761 | ✅ Funcional |
| **PostgreSQL** | localhost:45432 | ✅ Funcional |
| **Panel UI** | http://localhost:4321 | ⚠️ Opcional |

## 🛠 Requisitos

- **Docker** con compose
- **Sistema operativo**: Linux, macOS, Windows (WSL)
- **Arquitectura**: x86_64, ARM64

## 📁 Estructura

```
magnalio/
├── start.sh              # Script universal (stack completo)
├── start-simple.sh       # Solo backend esencial (recomendado)
├── stop.sh               # Parar servicios
├── magnalio/             # Backend (Spring Boot + PostgreSQL)
├── magnalio-panel/       # Frontend (Astro)
├── eureka-server/        # Servidor de descubrimiento
└── loadtest/             # Pruebas de carga
```

## 🔧 Configuración

### Primera vez

1. **Instalar Docker**:
   ```bash
   # Ubuntu/Debian
   sudo apt install docker.io docker-compose-v2
   sudo usermod -aG docker $USER
   # Reiniciar sesión
   ```

2. **Ejecutar el stack**:
   ```bash
   # Opción confiable (solo backend)
   ./start-simple.sh

   # O stack completo
   ./start.sh
   ```

## 💾 Base de Datos

- **Host**: localhost:45432
- **Usuario**: postgres
- **Contraseña**: Unknown201
- **Base de datos**: maglinum

## 🔄 Comandos Útiles

```bash
# Para stack simple
docker compose -f magnalio/docker-compose.simple.yml logs -f
docker compose -f magnalio/docker-compose.simple.yml down

# Para stack completo
docker compose -f magnalio/docker-compose.yml logs -f
docker compose -f magnalio/docker-compose.yml down

# Estado de contenedores
docker ps
```

Notas sobre logs:
- Por defecto, los scripts no se quedan siguiendo logs. Usa `-f`/`--follow` para que el script permanezca mostrando logs.

## 🧪 API REST

El backend expone una API REST completa documentada en Swagger UI:

- **Endpoints de pagos**: `/api/payments/*`
- **Endpoints de proveedores**: `/api/providers/*`
- **Documentación**: http://localhost:8080/swagger-ui.html
- **Actuator**: http://localhost:8080/actuator/*

## 📋 Funcionalidades

- ✅ Gestión de proveedores
- ✅ Creación y seguimiento de pagos
- ✅ Sistema de aprobaciones
- ✅ Base de datos con migraciones automáticas
- ✅ Métricas y health checks
- ✅ Registro de servicios con Eureka

## 🔍 Solución de Problemas

Si tienes problemas con el panel UI, usa `./start-simple.sh` que solo despliega los servicios esenciales y está garantizado que funcione.

Para problemas de Docker, consulta `README_DOCKER_SETUP.md`.

## 📝 Notas

- **start-simple.sh** es más confiable y arranca más rápido
- Los datos se conservan entre reinicios
- El sistema funciona completamente sin el panel UI
- Compatible con múltiples arquitecturas y sistemas operativos
