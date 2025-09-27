package virtuz.rush.magnalio.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import virtuz.rush.magnalio.repository.PaymentRepository;
import virtuz.rush.magnalio.repository.ProviderRepository;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Servicio para gestión de métricas personalizadas de negocio
 */
@Service
@Slf4j
public class MetricsService {

    private final MeterRegistry meterRegistry;
    private final PaymentRepository paymentRepository;
    private final ProviderRepository providerRepository;

    // Contadores
    private final Counter paymentsCreatedCounter;
    private final Counter paymentsPaidCounter;
    private final Counter paymentsCancelledCounter;
    private final Counter paymentsApprovedCounter;
    private final Counter paymentsRejectedCounter;
    private final Counter providersCreatedCounter;
    private final Counter providersDeactivatedCounter;

    // Timers para medir duración de operaciones
    private final Timer paymentCreationTimer;
    private final Timer paymentProcessingTimer;
    private final Timer providerCreationTimer;

    // Gauges para métricas en tiempo real
    private final AtomicLong totalActiveProviders = new AtomicLong(0);
    private final AtomicLong totalPendingPayments = new AtomicLong(0);
    private final AtomicLong totalApprovedPayments = new AtomicLong(0);

    public MetricsService(MeterRegistry meterRegistry, PaymentRepository paymentRepository, ProviderRepository providerRepository) {
        this.meterRegistry = meterRegistry;
        this.paymentRepository = paymentRepository;
        this.providerRepository = providerRepository;

        // Inicializar contadores
        this.paymentsCreatedCounter = Counter.builder("magnalio.payments.created")
                .description("Total de pagos creados")
                .tag("type", "business")
                .register(meterRegistry);

        this.paymentsPaidCounter = Counter.builder("magnalio.payments.paid")
                .description("Total de pagos procesados")
                .tag("type", "business")
                .register(meterRegistry);

        this.paymentsCancelledCounter = Counter.builder("magnalio.payments.cancelled")
                .description("Total de pagos cancelados")
                .tag("type", "business")
                .register(meterRegistry);

        this.paymentsApprovedCounter = Counter.builder("magnalio.payments.approved")
                .description("Total de pagos aprobados")
                .tag("type", "business")
                .register(meterRegistry);

        this.paymentsRejectedCounter = Counter.builder("magnalio.payments.rejected")
                .description("Total de pagos rechazados")
                .tag("type", "business")
                .register(meterRegistry);

        this.providersCreatedCounter = Counter.builder("magnalio.providers.created")
                .description("Total de proveedores creados")
                .tag("type", "business")
                .register(meterRegistry);

        this.providersDeactivatedCounter = Counter.builder("magnalio.providers.deactivated")
                .description("Total de proveedores desactivados")
                .tag("type", "business")
                .register(meterRegistry);

        // Inicializar timers
        this.paymentCreationTimer = Timer.builder("magnalio.payments.creation.duration")
                .description("Tiempo de creación de pagos")
                .tag("operation", "create")
                .register(meterRegistry);

        this.paymentProcessingTimer = Timer.builder("magnalio.payments.processing.duration")
                .description("Tiempo de procesamiento de pagos")
                .tag("operation", "process")
                .register(meterRegistry);

        this.providerCreationTimer = Timer.builder("magnalio.providers.creation.duration")
                .description("Tiempo de creación de proveedores")
                .tag("operation", "create")
                .register(meterRegistry);

        // Inicializar gauges
        Gauge.builder("magnalio.providers.active.total", this, MetricsService::getActiveProvidersCount)
                .description("Número total de proveedores activos")
                .tag("status", "active")
                .register(meterRegistry);

        Gauge.builder("magnalio.payments.pending.total", this, MetricsService::getPendingPaymentsCount)
                .description("Número total de pagos pendientes")
                .tag("status", "pending")
                .register(meterRegistry);

        Gauge.builder("magnalio.payments.approved.total", this, MetricsService::getApprovedPaymentsCount)
                .description("Número total de pagos aprobados")
                .tag("status", "approved")
                .register(meterRegistry);

        // Inicializar valores
        updateGauges();
    }

    // Métodos para incrementar contadores
    public void incrementPaymentsCreated() {
        paymentsCreatedCounter.increment();
        updateGauges();
        log.debug("Incremented payments created counter");
    }

    public void incrementPaymentsPaid() {
        paymentsPaidCounter.increment();
        updateGauges();
        log.debug("Incremented payments paid counter");
    }

    public void incrementPaymentsCancelled() {
        paymentsCancelledCounter.increment();
        updateGauges();
        log.debug("Incremented payments cancelled counter");
    }

    public void incrementPaymentsApproved() {
        paymentsApprovedCounter.increment();
        updateGauges();
        log.debug("Incremented payments approved counter");
    }

    public void incrementPaymentsRejected() {
        paymentsRejectedCounter.increment();
        updateGauges();
        log.debug("Incremented payments rejected counter");
    }

    public void incrementProvidersCreated() {
        providersCreatedCounter.increment();
        updateGauges();
        log.debug("Incremented providers created counter");
    }

    public void incrementProvidersDeactivated() {
        providersDeactivatedCounter.increment();
        updateGauges();
        log.debug("Incremented providers deactivated counter");
    }

    // Métodos para medir tiempo de operaciones
    public Timer.Sample startPaymentCreationTimer() {
        return Timer.start(meterRegistry);
    }

    public void stopPaymentCreationTimer(Timer.Sample sample) {
        sample.stop(paymentCreationTimer);
    }

    public Timer.Sample startPaymentProcessingTimer() {
        return Timer.start(meterRegistry);
    }

    public void stopPaymentProcessingTimer(Timer.Sample sample) {
        sample.stop(paymentProcessingTimer);
    }

    public Timer.Sample startProviderCreationTimer() {
        return Timer.start(meterRegistry);
    }

    public void stopProviderCreationTimer(Timer.Sample sample) {
        sample.stop(providerCreationTimer);
    }

    // Métodos para actualizar gauges
    private void updateGauges() {
        try {
            totalActiveProviders.set(providerRepository.findByActiveTrue().size());
            totalPendingPayments.set(paymentRepository.findAll().stream()
                    .filter(p -> "PENDING_APPROVAL".equals(p.getStatus()) || "APPROVED".equals(p.getStatus()))
                    .count());
            totalApprovedPayments.set(paymentRepository.findAll().stream()
                    .filter(p -> "APPROVED".equals(p.getStatus()))
                    .count());
        } catch (Exception e) {
            log.warn("Failed to update gauges: {}", e.getMessage());
        }
    }

    // Métodos getter para gauges
    private double getActiveProvidersCount() {
        return totalActiveProviders.get();
    }

    private double getPendingPaymentsCount() {
        return totalPendingPayments.get();
    }

    private double getApprovedPaymentsCount() {
        return totalApprovedPayments.get();
    }

    /**
     * Registrar métrica personalizada de tiempo
     */
    public void recordCustomTimer(String name, Duration duration, String... tags) {
        Timer.builder(name)
                .tags(tags)
                .register(meterRegistry)
                .record(duration);
    }

    /**
     * Registrar métrica personalizada de contador
     */
    public void recordCustomCounter(String name, String... tags) {
        Counter.builder(name)
                .tags(tags)
                .register(meterRegistry)
                .increment();
    }
}