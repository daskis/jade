package military;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.*;
import jade.lang.acl.*;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.*;

import java.util.Random;

/**
 * Агент передвижной военной техники (ПВТ).
 * Перемещается по полю, меняя позицию на соседнюю клетку.
 * Отвечает на запросы позиции от дронов.
 */
public class VehicleAgent extends Agent {

    private int vehicleNumber;
    private int posX, posY;
    private Random random = new Random();
    private AID battlefieldAgent = null;

    // Возможные направления: вверх, вниз, влево, вправо
    private static final int[][] DIRECTIONS = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

    @Override
    protected void setup() {
        Object[] args = getArguments();
        if (args == null || args.length < 1) {
            System.out.println("Ошибка: не указан номер ПВТ!");
            doDelete();
            return;
        }

        vehicleNumber = Integer.parseInt(args[0].toString().trim());

        // Начальная позиция (случайная в пределах поля)
        posX = random.nextInt(BattlefieldAgent.GRID_SIZE);
        posY = random.nextInt(BattlefieldAgent.GRID_SIZE);

        System.out.println("ПВТ " + vehicleNumber + " [" + getLocalName() + "] запущена. Позиция: (" + posX + ", " + posY + ")");

        // Регистрируемся в DF
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("vehicle");
        sd.setName("vehicle-" + vehicleNumber);
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        // Поиск агента поля боя
        addBehaviour(new WakerBehaviour(this, 2000) {
            @Override
            protected void onWake() {
                findBattlefield();
                updateBattlefieldPosition();
            }
        });

        // Периодическое перемещение (каждые 3 секунды)
        addBehaviour(new TickerBehaviour(this, 3000) {
            @Override
            protected void onTick() {
                move();
                updateBattlefieldPosition();
            }
        });

        // Ответы на запросы позиции от дронов
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.QUERY_IF);
                ACLMessage msg = myAgent.receive(mt);
                if (msg != null) {
                    if ("position".equals(msg.getContent())) {
                        ACLMessage reply = msg.createReply();
                        reply.setPerformative(ACLMessage.INFORM_IF);
                        reply.setContent("position:" + posX + ";" + posY);
                        myAgent.send(reply);
                    }
                } else {
                    block();
                }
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
     * Перемещение на соседнюю клетку
     */
    private void move() {
        // Выбираем случайное направление
        int[] dir = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
        int newX = posX + dir[0];
        int newY = posY + dir[1];

        // Проверяем границы поля
        if (newX >= 0 && newX < BattlefieldAgent.GRID_SIZE &&
            newY >= 0 && newY < BattlefieldAgent.GRID_SIZE) {
            posX = newX;
            posY = newY;
        }
        // Если выходит за границы — остаёмся на месте

        // System.out.println(getLocalName() + ": перемещение в (" + posX + ", " + posY + ")");
    }

    private void updateBattlefieldPosition() {
        if (battlefieldAgent != null) {
            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.addReceiver(battlefieldAgent);
            msg.setContent("pos:" + posX + ";" + posY);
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
        System.out.println("ПВТ " + vehicleNumber + " завершает работу.");
    }
}
