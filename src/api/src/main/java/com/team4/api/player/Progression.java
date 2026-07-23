package com.team4.api.player;

/**
 * Reguli de progresie. Level-ul este derivat din XP (nu se stocheaza separat),
 * astfel incat sa ramana mereu consistent cu progresul acumulat.
 * Formula curenta: fiecare 1000 XP inseamna un nivel; jucatorii incep la nivelul 1.
 */
public final class Progression {

    public static final long XP_PER_LEVEL = 1000L;

    private Progression() {
    }

    public static int levelForXp(long xp) {
        if (xp <= 0) {
            return 1;
        }
        return (int) (xp / XP_PER_LEVEL) + 1;
    }
}
