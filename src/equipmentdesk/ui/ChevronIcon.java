package equipmentdesk.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;

final class ChevronIcon implements Icon {
    enum Direction { RIGHT, UP }

    private final Direction direction;
    private final Color color;

    ChevronIcon(Direction direction, Color color) {
        this.direction = direction;
        this.color = color;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D path = new Path2D.Float();
        if (direction == Direction.RIGHT) {
            path.moveTo(x + 4, y + 2);
            path.lineTo(x + 8, y + 6);
            path.lineTo(x + 4, y + 10);
        } else {
            path.moveTo(x + 2, y + 8);
            path.lineTo(x + 6, y + 4);
            path.lineTo(x + 10, y + 8);
        }
        g.draw(path);
        g.dispose();
    }

    @Override
    public int getIconWidth() {
        return 12;
    }

    @Override
    public int getIconHeight() {
        return 12;
    }
}
