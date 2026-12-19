package com.dentacare.ui;

import javax.swing.Timer;
import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;

/** Ferme la session après {@value #MINUTES} minutes sans clic, frappe ni mouvement de souris. */
final class SurveillanceInactivite {

    static final int MINUTES = 30;

    private volatile long derniereActivite = System.currentTimeMillis();
    private final AWTEventListener ecouteur = e -> derniereActivite = System.currentTimeMillis();
    private final Timer timer;

    SurveillanceInactivite(Runnable expiration) {
        Toolkit.getDefaultToolkit().addAWTEventListener(ecouteur,
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.KEY_EVENT_MASK);
        timer = new Timer(15_000, e -> {
            if (System.currentTimeMillis() - derniereActivite > MINUTES * 60_000L) {
                arreter();
                expiration.run();
            }
        });
        timer.start();
    }

    void arreter() {
        timer.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(ecouteur);
    }
}
