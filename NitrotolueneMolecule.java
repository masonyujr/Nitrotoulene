import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class NitrotolueneMolecule extends JPanel {

    private static class Atom {
        double x, y, z;
        char type; // 'C', 'H', 'N', 'O'

        Atom(double x, double y, double z, char type) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
        }

        boolean isCarbon()   { return type == 'C'; }
        boolean isHydrogen() { return type == 'H'; }
        boolean isNitrogen() { return type == 'N'; }
        boolean isOxygen()   { return type == 'O'; }
    }

    private ArrayList<Atom> atoms;
    private ArrayList<int[]> bonds;

    private volatile double angleY = 0.0;
    private volatile double angleX = 0.3;

    public NitrotolueneMolecule() {
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.BLACK);
        buildMolecule();
        startAnimationThread();
    }

    /**
     * Build p-nitrotoluene:
     * - benzene ring (6 carbons)
     * - CH3 substituent at carbon 0 (toluene part)
     * - NO2 substituent at carbon 3 (para to CH3)
     * This is schematic, not a precise 3D model.
     */
    private void buildMolecule() {
        atoms = new ArrayList<Atom>();
        bonds = new ArrayList<int[]>();

        // Benzene ring geometry in XY plane
        double ringRadius = 80.0;
        int ringCarbons = 6;

        // Create 6 ring carbons
        for (int i = 0; i < ringCarbons; i++) {
            double angle = 2.0 * Math.PI * i / ringCarbons - Math.PI / 2.0; // start at top
            double x = ringRadius * Math.cos(angle);
            double y = ringRadius * Math.sin(angle);
            double z = 0.0;
            atoms.add(new Atom(x, y, z, 'C'));
        }

        // Ring C-C bonds
        for (int i = 0; i < ringCarbons; i++) {
            int j = (i + 1) % ringCarbons;
            bonds.add(new int[]{i, j});
        }

        // Hydrogens on ring carbons, except where substituents attach
        // We'll put CH3 at C0, NO2 at C3 (para)
        double CHBond = 40.0;
        for (int i = 0; i < ringCarbons; i++) {
            if (i == 0 || i == 3) {
                continue; // substituents instead of H
            }
            Atom c = atoms.get(i);
            // Direction from ring center to C
            double dx = c.x;
            double dy = c.y;
            double len = Math.sqrt(dx * dx + dy * dy);
            if (len == 0) len = 1.0;
            dx /= len;
            dy /= len;

            double hx = c.x + dx * CHBond;
            double hy = c.y + dy * CHBond;
            double hz = 0.0;

            int hIndex = atoms.size();
            atoms.add(new Atom(hx, hy, hz, 'H'));
            bonds.add(new int[]{i, hIndex});
        }

        // CH3 substituent at carbon 0
        // Place CH3 carbon further out along the radial direction from center
        double C_C_substituent = 55.0;
        double C_H_methyl = 30.0;

        Atom c0 = atoms.get(0);
        double dx0 = c0.x;
        double dy0 = c0.y;
        double len0 = Math.sqrt(dx0 * dx0 + dy0 * dy0);
        if (len0 == 0) len0 = 1.0;
        dx0 /= len0;
        dy0 /= len0;

        double cxCH3 = c0.x + dx0 * C_C_substituent;
        double cyCH3 = c0.y + dy0 * C_C_substituent;
        double czCH3 = 0.0;

        int ch3Index = atoms.size();
        atoms.add(new Atom(cxCH3, cyCH3, czCH3, 'C'));
        bonds.add(new int[]{0, ch3Index}); // bond C0–C(CH3)

        // 3 hydrogens around CH3 carbon in the plane
        for (int k = 0; k < 3; k++) {
            double angle = 2.0 * Math.PI * k / 3.0;
            // perpendicular direction base (approximate trigonal)
            double px = -dy0 * Math.cos(angle) + dx0 * Math.sin(angle);
            double py = dx0 * Math.cos(angle) + dy0 * Math.sin(angle);
            double lenp = Math.sqrt(px * px + py * py);
            if (lenp == 0) lenp = 1.0;
            px /= lenp;
            py /= lenp;

            double hx = cxCH3 + px * C_H_methyl;
            double hy = cyCH3 + py * C_H_methyl;
            double hz = 0.0;

            int hIndex = atoms.size();
            atoms.add(new Atom(hx, hy, hz, 'H'));
            bonds.add(new int[]{ch3Index, hIndex});
        }

        // NO2 substituent at carbon 3 (para to C0)
        double C_N_distance = 55.0;
        double N_O_distance = 40.0;

        Atom c3 = atoms.get(3);
        double dx3 = c3.x;
        double dy3 = c3.y;
        double len3 = Math.sqrt(dx3 * dx3 + dy3 * dy3);
        if (len3 == 0) len3 = 1.0;
        dx3 /= len3;
        dy3 /= len3;

        double xN = c3.x + dx3 * C_N_distance;
        double yN = c3.y + dy3 * C_N_distance;
        double zN = 0.0;

        int nIndex = atoms.size();
        atoms.add(new Atom(xN, yN, zN, 'N'));
        bonds.add(new int[]{3, nIndex}); // C3–N

        // Two oxygens roughly in a V-shape around N, in the plane
        // Use perpendicular to radial direction for O positions
        double pxNO = -dy3;
        double pyNO = dx3;
        double lenpNO = Math.sqrt(pxNO * pxNO + pyNO * pyNO);
        if (lenpNO == 0) lenpNO = 1.0;
        pxNO /= lenpNO;
        pyNO /= lenpNO;

        // Oxygen 1
        double xO1 = xN + pxNO * N_O_distance;
        double yO1 = yN + pyNO * N_O_distance;
        double zO1 = 0.0;

        int o1Index = atoms.size();
        atoms.add(new Atom(xO1, yO1, zO1, 'O'));
        bonds.add(new int[]{nIndex, o1Index});

        // Oxygen 2 (opposite side)
        double xO2 = xN - pxNO * N_O_distance;
        double yO2 = yN - pyNO * N_O_distance;
        double zO2 = 0.0;

        int o2Index = atoms.size();
        atoms.add(new Atom(xO2, yO2, zO2, 'O'));
        bonds.add(new int[]{nIndex, o2Index});
    }

    private void startAnimationThread() {
        Thread animator = new Thread(new Runnable() {
            public void run() {
                while (true) {
                    angleY += 0.02;
                    angleX = 0.4 * Math.sin(angleY * 0.7);

                    repaint();

                    try {
                        Thread.sleep(30);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        });
        animator.setDaemon(true);
        animator.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        drawScene((Graphics2D) g);
    }

    private void drawScene(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, w, h);

        int n = atoms.size();
        if (n == 0) return;

        final double[] depth = new double[n]; // must be final for Java 7 comparator
        int[] sx = new int[n];
        int[] sy = new int[n];
        double[] scale = new double[n];

        double centerX = w / 2.0;
        double centerY = h / 2.0;

        double cosY = Math.cos(angleY);
        double sinY = Math.sin(angleY);
        double cosX = Math.cos(angleX);
        double sinX = Math.sin(angleX);

        double viewerDistance = 600.0;

        for (int i = 0; i < n; i++) {
            Atom a = atoms.get(i);

            double x = a.x;
            double y = a.y;
            double z = a.z;

            // rotate around Y
            double x1 = x * cosY + z * sinY;
            double z1 = -x * sinY + z * cosY;

            // rotate around X
            double y1 = y * cosX - z1 * sinX;
            double z2 = y * sinX + z1 * cosX;

            double s = viewerDistance / (viewerDistance + z2);
            int px = (int) Math.round(centerX + x1 * s);
            int py = (int) Math.round(centerY - y1 * s);

            sx[i] = px;
            sy[i] = py;
            depth[i] = z2;
            scale[i] = s;
        }

        // Draw bonds first
        g2.setStroke(new BasicStroke(2.0f));
        g2.setColor(new Color(140, 140, 140));
        for (int i = 0; i < bonds.size(); i++) {
            int[] b = bonds.get(i);
            int i1 = b[0];
            int i2 = b[1];
            g2.drawLine(sx[i1], sy[i1], sx[i2], sy[i2]);
        }

        // Depth sort atoms back to front
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            order[i] = Integer.valueOf(i);
        }
        Arrays.sort(order, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) {
                double za = depth[a.intValue()];
                double zb = depth[b.intValue()];
                return (za < zb) ? -1 : (za > zb ? 1 : 0);
            }
        });

        // Draw atoms
        for (int k = 0; k < n; k++) {
            int i = order[k].intValue();
            Atom atom = atoms.get(i);

            double s = scale[i];
            int baseRadius;
            Color baseColor;

            if (atom.isCarbon()) {
                baseRadius = 13;
                baseColor = new Color(30, 200, 30); // greenish
            } else if (atom.isHydrogen()) {
                baseRadius = 8;
                baseColor = new Color(220, 220, 220); // light gray
            } else if (atom.isNitrogen()) {
                baseRadius = 13;
                baseColor = new Color(60, 60, 230); // blue
            } else { // Oxygen
                baseRadius = 11;
                baseColor = new Color(220, 60, 60); // red
            }

            int r = (int) Math.max(4, Math.round(baseRadius * s));
            int px = sx[i];
            int py = sy[i];

            // simple shading
            double shade = 0.5 + 0.5 * (viewerDistance / (viewerDistance + depth[i]));
            if (shade > 1.0) shade = 1.0;
            if (shade < 0.3) shade = 0.3;

            int red   = (int) (baseColor.getRed()   * shade);
            int green = (int) (baseColor.getGreen() * shade);
            int blue  = (int) (baseColor.getBlue()  * shade);
            g2.setColor(new Color(red, green, blue));
            g2.fillOval(px - r, py - r, 2 * r, 2 * r);

            g2.setColor(Color.BLACK);
            g2.drawOval(px - r, py - r, 2 * r, 2 * r);
        }

        // Label
        g2.setColor(Color.WHITE);
        g2.drawString("p-Nitrotoluene (schematic) - Java 7 autorotation", 15, 20);
        g2.drawString("C atoms: green   H: gray   N: blue   O: red", 15, 38);
    }

    private static void createAndShowGUI() {
        JFrame frame = new JFrame("Nitrotoluene Molecule - Java 7 Autorotation");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(new NitrotolueneMolecule());
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                createAndShowGUI();
            }
        });
    }
}
