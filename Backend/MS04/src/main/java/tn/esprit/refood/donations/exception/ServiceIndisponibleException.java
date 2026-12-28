package tn.esprit.refood.donations.exception;

/** Un microservice appelé par OpenFeign est arrêté ou ne répond pas (HTTP 503). */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
