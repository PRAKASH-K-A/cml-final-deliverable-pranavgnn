package com.cm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class BlackScholesTest {

    @Test
    void callPriceMatchesReferenceValueNearAtTheMoney() {
        double call = BlackScholes.callPrice(100.0, 100.0, 1.0, 0.05, 0.2);
        assertEquals(10.45, call, 0.12);
    }

    @Test
    void callPriceIncreasesWhenSpotIncreases() {
        double lowSpot = BlackScholes.callPrice(90.0, 100.0, 1.0, 0.05, 0.2);
        double highSpot = BlackScholes.callPrice(110.0, 100.0, 1.0, 0.05, 0.2);
        assertTrue(highSpot > lowSpot);
    }

    @Test
    void callPriceForHigherSpotMatchesExpectedRange() {
        double call = BlackScholes.callPrice(110.0, 100.0, 1.0, 0.05, 0.2);
        assertEquals(17.66, call, 0.2);
    }
}