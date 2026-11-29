package com.changeguard.health.error;

/** Aucune mesure exploitable dans la fenetre : devient NOT_FOUND cote gRPC. */
public class NoMeasureException extends RuntimeException {
    public NoMeasureException(String serviceName) {
        super("Aucune mesure pour " + serviceName);
    }
}
