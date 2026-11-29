package com.changeguard.target;

import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Trafic FICTIF : aucune vraie requete n'est repartie (vagues simulees, CC 5.4). */
@Component
public class TrafficSimulator {
    private static final Logger log = LoggerFactory.getLogger(TrafficSimulator.class);
    private final Random random = new Random();
    private final boolean badChange;
    private final int badPercent;
    private final int perSecond;

    public TrafficSimulator(@Value("${changeguard.target.bad-change}") boolean badChange,
                            @Value("${changeguard.target.bad-change-error-percent}") int badPercent,
                            @Value("${changeguard.target.requests-per-second}") int perSecond) {
        this.badChange = badChange;
        this.badPercent = badPercent;
        this.perSecond = perSecond;
        log.info("target-app demarre : BAD_CHANGE={} ({} % d'erreurs)", badChange, badChange ? badPercent : 1);
    }

    public Sample nextSecond() {
        int errorPercent = badChange ? badPercent : 1;   // 1 % de bruit en fonctionnement normal
        long errors = 0, latencySum = 0;
        for (int i = 0; i < perSecond; i++) {
            if (random.nextInt(100) < errorPercent) errors++;
            latencySum += 50 + random.nextInt(100);      // 50 a 149 ms
        }
        return new Sample(perSecond, errors, latencySum / perSecond);
    }
}
