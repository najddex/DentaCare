package com.dentacare.ui;

import javax.swing.JPanel;
import java.awt.LayoutManager;

/** Panneau dont le fond suit la charte (« Fond d'écran » clair ou sombre), quel que soit le thème actif. */
class FondPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    FondPanel() {
        super();
    }

    FondPanel(LayoutManager layout) {
        super(layout);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        setBackground(Theme.fond());
    }
}
