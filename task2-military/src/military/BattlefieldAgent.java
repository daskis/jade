package military;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.*;
import jade.lang.acl.*;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Агент-поле боя (графический интерфейс).
 * Отображает сетку с позициями дронов и ПВТ.
 * Принимает обновления позиций от других агентов через ACL-сообщения.
 */
public class BattlefieldAgent extends Agent {

    public static final int GRID_SIZE = 15;
    public static final int CELL_SIZE = 45;

    // Хранение позиций: agentName -> "x;y"
    private ConcurrentHashMap<String, int[]> positions = new ConcurrentHashMap<>();
    // Хранение зон наблюдения дронов: droneName -> "x1;y1;x2;y2"
    private ConcurrentHashMap<String, int[]> droneZones = new ConcurrentHashMap<>();

    private BattlefieldPanel panel;
    private JFrame frame;
    private JTextArea logArea;

    @Override
    protected void setup() {
        System.out.println("Агент поля боя [" + getLocalName() + "] запущен.");

        // Регистрируемся в DF
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("battlefield");
        sd.setName("battlefield-display");
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        // Создаём GUI
        SwingUtilities.invokeLater(() -> createGui());

        // Принимаем обновления позиций
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
                ACLMessage msg = myAgent.receive(mt);
                if (msg != null) {
                    String content = msg.getContent();
                    String sender = msg.getSender().getLocalName();

                    if (content.startsWith("pos:")) {
                        // Обновление позиции: "pos:x;y"
                        String[] parts = content.substring(4).split(";");
                        int x = Integer.parseInt(parts[0]);
                        int y = Integer.parseInt(parts[1]);
                        positions.put(sender, new int[]{x, y});
                        addLog(sender + " -> позиция (" + x + ", " + y + ")");
                    } else if (content.startsWith("zone:")) {
                        // Обновление зоны наблюдения дрона: "zone:x1;y1;x2;y2"
                        String[] parts = content.substring(5).split(";");
                        int x1 = Integer.parseInt(parts[0]);
                        int y1 = Integer.parseInt(parts[1]);
                        int x2 = Integer.parseInt(parts[2]);
                        int y2 = Integer.parseInt(parts[3]);
                        droneZones.put(sender, new int[]{x1, y1, x2, y2});
                    } else if (content.startsWith("detect:")) {
                        // Обнаружение ПВТ: "detect:vehicleName;x;y"
                        addLog("[ОБНАРУЖЕНИЕ] " + sender + ": " + content.substring(7));
                    } else if (content.startsWith("report:")) {
                        addLog("[РАПОРТ УУ] " + content.substring(7));
                    } else if (content.startsWith("handover:")) {
                        addLog("[ПЕРЕДАЧА] " + sender + " -> " + content.substring(9));
                    }

                    if (panel != null) {
                        panel.repaint();
                    }
                } else {
                    block();
                }
            }
        });
    }

    private void createGui() {
        frame = new JFrame("Военная техника — Поле боя " + GRID_SIZE + "x" + GRID_SIZE);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                doDelete();
            }
        });

        panel = new BattlefieldPanel();
        panel.setPreferredSize(new Dimension(GRID_SIZE * CELL_SIZE + 1, GRID_SIZE * CELL_SIZE + 1));

        logArea = new JTextArea(8, 40);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane scrollPane = new JScrollPane(logArea);

        // Легенда
        JPanel legendPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        legendPanel.add(createLegendItem(new Color(0, 100, 0), "ПВТ (техника)"));
        legendPanel.add(createLegendItem(Color.BLUE, "Дрон"));
        legendPanel.add(createLegendItem(new Color(200, 200, 255, 80), "Зона наблюдения"));

        frame.setLayout(new BorderLayout());
        frame.add(legendPanel, BorderLayout.NORTH);
        frame.add(panel, BorderLayout.CENTER);
        frame.add(scrollPane, BorderLayout.SOUTH);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JLabel createLegendItem(Color color, String text) {
        JLabel label = new JLabel("■ " + text);
        label.setForeground(color.getAlpha() < 255 ? new Color(100, 100, 200) : color);
        label.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
        return label;
    }

    private void addLog(String message) {
        if (logArea != null) {
            SwingUtilities.invokeLater(() -> {
                logArea.append(message + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            });
        }
    }

    /**
     * Панель отрисовки поля боя
     */
    private class BattlefieldPanel extends JPanel {

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Фон
            g2.setColor(new Color(220, 230, 210));
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Сетка
            g2.setColor(new Color(180, 190, 170));
            for (int i = 0; i <= GRID_SIZE; i++) {
                g2.drawLine(i * CELL_SIZE, 0, i * CELL_SIZE, GRID_SIZE * CELL_SIZE);
                g2.drawLine(0, i * CELL_SIZE, GRID_SIZE * CELL_SIZE, i * CELL_SIZE);
            }

            // Номера ячеек
            g2.setColor(new Color(150, 160, 140));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
            for (int x = 0; x < GRID_SIZE; x++) {
                for (int y = 0; y < GRID_SIZE; y++) {
                    g2.drawString(x + "," + y, x * CELL_SIZE + 2, y * CELL_SIZE + 10);
                }
            }

            // Зоны наблюдения дронов
            for (var entry : droneZones.entrySet()) {
                int[] zone = entry.getValue();
                int zx = zone[0] * CELL_SIZE;
                int zy = zone[1] * CELL_SIZE;
                int zw = (zone[2] - zone[0] + 1) * CELL_SIZE;
                int zh = (zone[3] - zone[1] + 1) * CELL_SIZE;
                g2.setColor(new Color(100, 100, 255, 40));
                g2.fillRect(zx, zy, zw, zh);
                g2.setColor(new Color(100, 100, 255, 100));
                g2.drawRect(zx, zy, zw, zh);
            }

            // Отрисовка агентов
            for (var entry : positions.entrySet()) {
                String name = entry.getKey();
                int[] pos = entry.getValue();
                int px = pos[0] * CELL_SIZE + CELL_SIZE / 2;
                int py = pos[1] * CELL_SIZE + CELL_SIZE / 2;

                if (name.startsWith("vehicle")) {
                    // ПВТ — зелёный квадрат
                    g2.setColor(new Color(0, 100, 0));
                    g2.fillRect(px - 12, py - 12, 24, 24);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                    g2.drawString("ПВТ", px - 11, py + 4);
                } else if (name.startsWith("drone")) {
                    // Дрон — синий круг
                    g2.setColor(Color.BLUE);
                    g2.fillOval(px - 10, py - 10, 20, 20);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 9));
                    String label = name.replace("drone", "Д");
                    g2.drawString(label, px - 6, py + 4);
                }

                // Подпись имени
                g2.setColor(Color.BLACK);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
                g2.drawString(name, px - 15, py + 20);
            }
        }
    }

    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        if (frame != null) {
            SwingUtilities.invokeLater(() -> frame.dispose());
        }
        System.out.println("Агент поля боя завершает работу.");
    }
}
