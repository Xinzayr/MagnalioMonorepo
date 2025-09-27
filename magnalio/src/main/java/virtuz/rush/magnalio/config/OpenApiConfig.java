package virtuz.rush.magnalio.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuración personalizada para documentación OpenAPI/Swagger
 */
@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private String serverPort;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Magnalio - API de Gestión de Pagos a Proveedores")
                        .description("""
                                ## API REST para gestión integral de pagos a proveedores
                                
                                Esta API proporciona un sistema completo para:
                                - **Gestión de Proveedores**: CRUD completo con validaciones de negocio
                                - **Gestión de Pagos**: Creación, procesamiento y seguimiento de pagos
                                - **Flujo de Aprobación**: Workflow completo de aprobación antes del pago
                                - **Métricas y Monitoreo**: Endpoints para observabilidad y salud del sistema
                                
                                ### Arquitectura
                                - **Backend**: Spring Boot 3.5.5 con Java 21
                                - **Base de Datos**: PostgreSQL (prod) / H2 (dev)
                                - **Caché**: Caffeine para optimización de rendimiento  
                                - **Métricas**: Prometheus/Micrometer para observabilidad
                                - **Descubrimiento**: Eureka Server para microservicios
                                
                                ### Estados de Pago
                                - `CREATED`: Pago creado, listo para envío a aprobación
                                - `PENDING_APPROVAL`: Enviado a aprobación, esperando respuesta
                                - `APPROVED`: Aprobado, listo para procesamiento
                                - `REJECTED`: Rechazado, puede reenviarse
                                - `PAID`: Procesado exitosamente
                                - `CANCELLED`: Cancelado por el usuario
                                
                                ### Validaciones de Negocio
                                - Proveedores deben estar activos para crear pagos
                                - Montos entre $0.01 y $50,000.00
                                - Solo pagos aprobados pueden ser procesados
                                - Transiciones de estado validadas
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Equipo Magnalio")
                                .email("dev@magnalio.com")
                                .url("https://github.com/magnalio/api"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Servidor de Desarrollo"),
                        new Server()
                                .url("https://api.magnalio.com")
                                .description("Servidor de Producción")))
                .tags(List.of(
                        new Tag()
                                .name("Providers")
                                .description("Gestión de proveedores - CRUD completo con cache y paginación"),
                        new Tag()
                                .name("Payments") 
                                .description("Gestión de pagos - Creación, procesamiento y seguimiento"),
                        new Tag()
                                .name("Approvals")
                                .description("Flujo de aprobación - Envío, aprobación y callbacks"),
                        new Tag()
                                .name("Monitoring")
                                .description("Endpoints de salud, métricas y estado del sistema")));
    }
}