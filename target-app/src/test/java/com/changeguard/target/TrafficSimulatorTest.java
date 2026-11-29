package com.changeguard.target;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrafficSimulatorTest {
    private double rate(TrafficSimulator sim) {
        long requests = 0, errors = 0;
        for (int i = 0; i < 500; i++) { Sample s = sim.nextSecond(); requests += s.requests(); errors += s.errors(); }
        return 100.0 * errors / requests;
    }

    @Test
    void mode_mauvais_changement_donne_environ_50_pour_cent_d_erreurs() {
        double r = rate(new TrafficSimulator(true, 50, 20));
        assertTrue(r > 45 && r < 55, "taux = " + r);
    }

    @Test
    void mode_normal_donne_environ_1_pour_cent_d_erreurs() {
        double r = rate(new TrafficSimulator(false, 50, 20));
        assertTrue(r < 3, "taux = " + r);
    }
}
