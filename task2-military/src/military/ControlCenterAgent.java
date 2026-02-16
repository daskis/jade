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
 * Агент Узел Управления (УУ).
 * Назначает дронам зоны наблюдения, получает отчёты от дронов
 * об обнаружении ПВТ и формирует общую картину обстановки.
 */
public class ControlCenterAgent extends Agent {

    // Зоны наблюдения для дронов (прямоугольные области на сетке)
    private static final int[][] DRONE_ZONES = {
            {0, 0, 7, 7},     // Дрон 1: левая верхняя четверть
            {7, 0, 14, 7},    // Дрон 2: правая верхняя четверть
    };

    // Последние данные от дронов: droneName -> список обнаруженных ПВТ
    private Map<String, List<String>> droneReports = new HashMap<>();
    private AID battlefieldAgent = null;

    @Override
    protected void setup() {
        System.out.println("==============================================");
        System.out.println("Узел управления [" + getLocalName() + "] запущен.");
        System.out.println("==============================================");

        // Регистрируемся в DF
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("control-center");
        sd.setName("military-control");
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        // Ждём запуска всех агентов, затем назначаем зоны
        addBehaviour(new WakerBehaviour(this, 3000) {
            @Override
            protected void onWake() {
                findBattlefield();
                assignDroneZones();
            }
        });

        // Приём отчётов от дронов
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
                ACLMessage msg = myAgent.receive(mt);
                if (msg != null) {
                    String content = msg.getContent();
                    String sender = msg.getSender().getLocalName();

                    if (content.startsWith("detection:")) {
                        // Отчёт об обнаружении ПВТ: "detection:vehicleName;x;y"
                        String data = content.substring(10);
                        droneReports.computeIfAbsent(sender, k -> new ArrayList<>()).add(data);
                        System.out.println("[УУ] Получен отчёт от " + sender + ": обнаружен " + data);
                    } else if (content.startsWith("handover:")) {
                        // Передача наблюдения: "handover:fromDrone;toDrone;vehicleName"
                        System.out.println("[УУ] Передача наблюдения: " + content.substring(9));
                    } else if (content.startsWith("boundary:")) {
                        // Дрон у границы зоны, нужна передача
                        String vehicleInfo = content.substring(9);
                        System.out.println("[УУ] " + sender + " сообщает: ПВТ у границы зоны — " + vehicleInfo);
                        handleBoundaryReport(sender, vehicleInfo);
                    }
                } else {
                    block();
                }
            }
        });

        // Периодический сводный отчёт (каждые 10 секунд)
        addBehaviour(new TickerBehaviour(this, 10000) {
            @Override
            protected void onTick() {
                printSummaryReport();
            }
        });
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
     * Назначить дронам зоны наблюдения
     */
    private void assignDroneZones() {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("drone");
        template.addServices(sd);

        try {
            DFAgentDescription[] drones = DFService.search(this, template);
            System.out.println("[УУ] Найдено дронов: " + drones.length);

            for (int i = 0; i < drones.length && i < DRONE_ZONES.length; i++) {
                AID drone = drones[i].getName();
                int[] zone = DRONE_ZONES[i];
                String zoneStr = zone[0] + ";" + zone[1] + ";" + zone[2] + ";" + zone[3];

                ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
                msg.addReceiver(drone);
                msg.setContent("assign-zone:" + zoneStr);
                msg.setConversationId("zone-assignment");
                send(msg);

                System.out.println("[УУ] Назначена зона дрону " + drone.getLocalName() +
                        ": (" + zone[0] + "," + zone[1] + ")-(" + zone[2] + "," + zone[3] + ")");
            }
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }

    /**
     * Обработка сообщения о ПВТ у границы зоны дрона —
     * передаём задачу наблюдения другому дрону.
     */
    private void handleBoundaryReport(String fromDrone, String vehicleInfo) {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType("drone");
        template.addServices(sd);

        try {
            DFAgentDescription[] drones = DFService.search(this, template);
            for (DFAgentDescription d : drones) {
                if (!d.getName().getLocalName().equals(fromDrone)) {
                    // Передаём задачу наблюдения другому дрону
                    ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
                    msg.addReceiver(d.getName());
                    msg.setContent("track:" + vehicleInfo);
                    msg.setConversationId("tracking");
                    send(msg);

                    System.out.println("[УУ] Передача наблюдения за " + vehicleInfo +
                            " от " + fromDrone + " к " + d.getName().getLocalName());

                    // Уведомляем поле боя
                    if (battlefieldAgent != null) {
                        ACLMessage bfMsg = new ACLMessage(ACLMessage.INFORM);
                        bfMsg.addReceiver(battlefieldAgent);
                        bfMsg.setContent("handover:" + fromDrone + " -> " + d.getName().getLocalName() + " (" + vehicleInfo + ")");
                        send(bfMsg);
                    }
                    break;
                }
            }
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }

    /**
     * Вывод сводного отчёта
     */
    private void printSummaryReport() {
        System.out.println("\n========== СВОДНЫЙ ОТЧЁТ УУ ==========");
        if (droneReports.isEmpty()) {
            System.out.println("  Данных от дронов пока нет.");
        } else {
            for (var entry : droneReports.entrySet()) {
                System.out.println("  " + entry.getKey() + ": обнаружений — " + entry.getValue().size());
                for (String report : entry.getValue()) {
                    System.out.println("    -> " + report);
                }
            }
        }
        System.out.println("=======================================\n");

        // Отправляем отчёт на поле боя
        if (battlefieldAgent != null) {
            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.addReceiver(battlefieldAgent);
            int totalDetections = droneReports.values().stream().mapToInt(List::size).sum();
            msg.setContent("report:Всего обнаружений ПВТ: " + totalDetections);
            send(msg);
        }

        // Очищаем после отчёта
        droneReports.clear();
    }

    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        System.out.println("Узел управления завершает работу.");
    }
}
