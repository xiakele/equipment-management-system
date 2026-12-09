package equipmentdesk.ui;

import javax.swing.*;
import java.awt.*;

final class MetricCard extends JPanel {
    private final JLabel value = Theme.text("00", Theme.mono(26f), Theme.PRIMARY);

    MetricCard(String caption) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        Theme.styleCard(this, new Insets(14, 16, 14, 16));
        add(Theme.leftAligned(value));
        add(Box.createVerticalStrut(2));
        add(Theme.leftAligned(Theme.text(caption, Theme.meta(), Theme.TEXT_SECONDARY)));
    }

    void setValue(int count) {
        value.setText(String.format("%02d", count));
    }
}
