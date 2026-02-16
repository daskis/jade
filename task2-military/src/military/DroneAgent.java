package military;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.*;
import jade.lang.acl.*;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.*;

import java.util.*;

/**
 * Агент-дрон (Д).
 * Получает назначение от УУ обследовать определённый квадрат местности.
 * Патрулирует зону, обнаруживает ПВТ, передаёт данные УУ.
 * При достижении границы зоны передаёт наблюдение другому дрону.
 */
public class DroneAgent extends Agent {

    private int droneNumber;
    private int posX, posY;          // Текущая позиция
    private int zoneX1, zoneY1;      // Левый верхний угол зоны
    private int zoneX2, zoneY2;      // Правый нижний угол зоны
    private boolean zoneAssigned = false;

    // Направление патрулирования
    private int dirX = 1, dirY = 0;
    private boolean movingRight = true;

    private AID controlCenter = null;
    private AID battlefieldAgent = null;

    // Отслеживаемые ПВТ (по запросу от УУ)
    private Set<String> trackedVehicles = new HashSet<>();

    @Override
    protected void setup() {
        Object[] args = getArguments();
        if (args == null || args.length < 1) {
            System.out.println("Ошибка: не указан номер дрона!");
            doDelete();
            return;
        }

        droneNumber = Integer.parseInt(args[0].toString().trim());

        // Начальная позиция
        posX = droneNumber == 1 ? 0 : 7;
        posY = 0;

        System.out.println("Дрон " + droneNumber + " [" + getLocalName() + "] запущен. Позиция: (" + posX + ", " + posY + ")");

        // Регистрируемся в DF
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("drone");
        sd.setName("drone-" + droneNumber);
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        // Поиск УУ и поля боя
        addBehaviour(new WakerBehaviour(this, 2000) {
            @Override
            protected void onWake() {
                findControlCenter();
                findBattlefield();
                updateBattlefieldPosition();
            }
        });

        // Приём команд от УУ
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);
                ACLMessage msg = myAgent.receive(mt);
                if (msg != null) {
                    String content = msg.getContent();

                    if (content.startsWith("assign-zone:")) {
                        // Назначение зоны: "assign-zone:x1;y1;x2;y2"
                        String[] parts = content.substring(12).split(";");
                        zoneX1 = Integer.parseInt(parts[0]);
                        zoneY1 = Integer.parseInt(parts[1]);
                        zoneX2 = Integer.parseInt(parts[2]);
                        zoneY2 = Integer.parseInt(parts[3]);
                        zoneAssigned = true;

                        posX = zoneX1;
                        posY = zoneY1;

                        System.out.println(getLocalName() + ": получена зона наблюдения (" +
                                zoneX1 + "," + zoneY1 + ")-(" + zoneX2 + "," + zoneY2 + ")");

                        updateBattlefieldPosition();
                        updateBattlefieldZone();
                    } else if (content.startsWith("track:")) {
                        // Запрос на отслеживание ПВТ: "track:vehicleName;x;y"
                        String vehicleInfo = content.substring(6);
                        String vehicleName = vehicleInfo.split(";")[0];
                        trackedVehicles.add(vehicleName);
                        System.out.println(getLocalName() + ": принял наблюдение за " + vehicleName);
                    }
                } else {
                    block();
                }
            }
        });

        // Патрулирование зоны (каждые 2 секунды)
        addBehaviour(new TickerBehaviour(this, 2000) {
            @Override
            protected void onTick() {
                if (!zoneAssigned) return;

                // Перемещение дрона по зоне (змейкой)
                patrol();

                // Сканирование: ищем ПВТ в текущей области
                scanForVehicles();

                // Обновляем визуализацию
                updateBattlefieldPosition();
            }
        });
    }

    private void findControlCenter() {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("control-center");
        template.addServices(sd);
        try {
            DFAgentDescription[] result = DFService.search(this, template);
            if (result.length > 0) {
                controlCenter = result[0].getName();
            }
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }

    private void findBattlefield() {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("battlefield");
        template.addServices(sd);
        try {
            DFAgentDescription[] result = DFService.search(this, template);
            if (result.length > 0) {
                battlefieldAgent = result[0].getName();
            }
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }

    /**
     * Патрулирование зоны змейкой
     */
    private void patrol() {
        int nextX = posX + dirX;

        // Проверяем горизонтальные границы
        if (nextX > zoneX2 || nextX < zoneX1) {
            // Переходим на следующую строку
            dirX = -dirX;
            posY++;
            if (posY > zoneY2) {
                // Начинаем сначала
                posY = zoneY1;
                posX = (dirX > 0) ? zoneX1 : zoneX2;
            }
        } else {
            posX = nextX;
        }

        // System.out.println(getLocalName() + ": патрулирую (" + posX + ", " + posY + ")");
    }

    /**
     * Сканирование области вокруг дрона — ищем ПВТ
     */
    private void scanForVehicles() {
        // Запрашиваем позиции ПВТ через DF
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("vehicle");
        template.addServices(sd);

        try {
            DFAgentDescription[] vehicles = DFService.search(this, template);
            for (DFAgentDescription v : vehicles) {
                // Запрашиваем позицию у ПВТ
                ACLMessage query = new ACLMessage(ACLMessage.QUERY_IF);
                query.addReceiver(v.getName());
                query.setContent("position");
                query.setConversationId("scan-" + getLocalName());
                query.setReplyWith("scan" + System.currentTimeMillis() + v.getName().getLocalName());
                send(query);
            }
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        // Обрабатываем ответы о позициях
        addBehaviour(new OneShotBehaviour(this) {
            @Override
            public void action() {
                // Небольшая задержка для получения ответов
                myAgent.addBehaviour(new WakerBehaviour(myAgent, 500) {
                    @Override
                    protected void onWake() {
                        processVehicleResponses();
                    }
                });
            }
        });
    }

    /**
     * Обработка ответов от ПВТ
     */
    private void processVehicleResponses() {
        MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM_IF);
        ACLMessage msg;
        while ((msg = receive(mt)) != null) {
            String content = msg.getContent();
            if (content.startsWith("position:")) {
                String[] parts = content.substring(9).split(";");
                int vx = Integer.parseInt(parts[0]);
                int vy = Integer.parseInt(parts[1]);
                String vehicleName = msg.getSender().getLocalName();

                // Проверяем, находится ли ПВТ в зоне наблюдения
                boolean inZone = vx >= zoneX1 && vx <= zoneX2 && vy >= zoneY1 && vy <= zoneY2;

                // Расстояние до дрона (радиус обнаружения = 3 клетки)
                int dist = Math.abs(vx - posX) + Math.abs(vy - posY);

                if (inZone && dist <= 5) {
                    // Обнаружен ПВТ в зоне!
                    System.out.println(getLocalName() + ": ОБНАРУЖЕН " + vehicleName +
                            " в позиции (" + vx + ", " + vy + ")");

                    // Сообщаем УУ
                    if (controlCenter != null) {
                        ACLMessage report = new ACLMessage(ACLMessage.INFORM);
                        report.addReceiver(controlCenter);
                        report.setContent("detection:" + vehicleName + ";" + vx + ";" + vy);
                        send(report);
                    }

                    // Сообщаем на поле боя
                    if (battlefieldAgent != null) {
                        ACLMessage bfMsg = new ACLMessage(ACLMessage.INFORM);
                        bfMsg.addReceiver(battlefieldAgent);
                        bfMsg.setContent("detect:" + vehicleName + " в (" + vx + "," + vy + ")");
                        send(bfMsg);
                    }

                    // Проверяем, не у границы ли зоны ПВТ
                    if (isNearZoneBoundary(vx, vy)) {
                        // ПВТ у границы — передаём наблюдение через УУ
                        if (controlCenter != null) {
                            ACLMessage boundary = new ACLMessage(ACLMessage.INFORM);
                            boundary.addReceiver(controlCenter);
                            boundary.setContent("boundary:" + vehicleName + ";" + vx + ";" + vy);
                            send(boundary);
                            System.out.println(getLocalName() + ": " + vehicleName +
                                    " у границы зоны, передаю наблюдение через УУ");
                        }
                    }
                }
            }
        }
    }

    /**
     * Проверка, находится ли позиция у границы зоны наблюдения
     */
    private boolean isNearZoneBoundary(int x, int y) {
        return x <= zoneX1 + 1 || x >= zoneX2 - 1 || y <= zoneY1 + 1 || y >= zoneY2 - 1;
    }

    private void updateBattlefieldPosition() {
        if (battlefieldAgent != null) {
            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.addReceiver(battlefieldAgent);
            msg.setContent("pos:" + posX + ";" + posY);
            send(msg);
        }
    }

    private void updateBattlefieldZone() {
        if (battlefieldAgent != null) {
            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.addReceiver(battlefieldAgent);
            msg.setContent("zone:" + zoneX1 + ";" + zoneY1 + ";" + zoneX2 + ";" + zoneY2);
            send(msg);
        }
    }

    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        System.out.println("Дрон " + droneNumber + " завершает работу.");
    }
}
