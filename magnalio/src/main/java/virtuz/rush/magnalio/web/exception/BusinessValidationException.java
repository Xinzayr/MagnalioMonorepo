package virtuz.rush.magnalio.web.exception;

/**
 * Excepción para violaciones de reglas de negocio
 */
public class BusinessValidationException extends RuntimeException {
    
    public BusinessValidationException(String message) {
        super(message);
    }
    
    public BusinessValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}