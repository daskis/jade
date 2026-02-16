package recruitment;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.*;
import jade.lang.acl.*;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.*;

/**
 * Агент-претендент на должность.
 * Ищет доступные должности через DF, отправляет свои характеристики (CFP),
 * получает предложения (PROPOSE) и выбирает лучшее (максимальный оклад).
 *
 * Параметры: номер, рейтинг, возраст
 */
public class ApplicantAgent extends Agent {

    private int applicantNumber;
    private int rating;
    private int age;
    private boolean hired = false;
    private String hiredPosition = null;
    private int hiredSalary = 0;

    @Override
    protected void setup() {
        Object[] args = getArguments();
        if (args == null || args.length < 3) {
            System.out.println("Ошибка: не указаны параметры претендента!");
            doDelete();
            return;
        }

        applicantNumber = Integer.parseInt(args[0].toString().trim());
        rating = Integer.parseInt(args[1].toString().trim());
        age = Integer.parseInt(args[2].toString().trim());

        System.out.println("Претендент " + applicantNumber + " [" + getLocalName() + "] готов. " +
                "Характеристики: рейтинг=" + rating + ", возраст=" + age);

        // Задержка перед началом поиска, чтобы все должности успели зарегистрироваться
        addBehaviour(new WakerBehaviour(this, 3000) {
            @Override
            protected void onWake() {
                // Запускаем поиск должностей
                myAgent.addBehaviour(new JobSearchBehaviour(myAgent, 5000));
            }
        });
    }

    /**
     * Периодический поиск должностей и переговоры
     */
    private class JobSearchBehaviour extends TickerBehaviour {

        public JobSearchBehaviour(Agent a, long period) {
            super(a, period);
        }

        @Override
        protected void onTick() {
            if (hired) {
                stop();
                return;
            }

            System.out.println(getLocalName() + ": ищу вакантные должности...");

            // Поиск должностей через DF
            DFAgentDescription template = new DFAgentDescription();
            ServiceDescription sd = new ServiceDescription();
            sd.setType("hiring");
            template.addServices(sd);

            try {
                DFAgentDescription[] result = DFService.search(myAgent, template);
                if (result.length == 0) {
                    System.out.println(getLocalName() + ": вакантных должностей не найдено.");
                    return;
                }

                System.out.println(getLocalName() + ": найдено " + result.length + " должностей. Отправляю заявки...");

                AID[] positions = new AID[result.length];
                for (int i = 0; i < result.length; i++) {
                    positions[i] = result[i].getName();
                }

                // Запускаем переговоры
                myAgent.addBehaviour(new NegotiationBehaviour(positions));

            } catch (FIPAException fe) {
                fe.printStackTrace();
            }
        }
    }

    /**
     * Поведение переговоров с должностями (многошаговое)
     */
    private class NegotiationBehaviour extends Behaviour {

        private AID[] positions;
        private AID bestPosition = null;
        private int bestSalary = 0;
        private int repliesCount = 0;
        private int step = 0;
        private MessageTemplate mt;

        public NegotiationBehaviour(AID[] positions) {
            this.positions = positions;
        }

        @Override
        public void action() {
            if (hired) {
                step = 4;
                return;
            }

            switch (step) {
                case 0:
                    // Отправляем CFP со своими характеристиками всем должностям
                    ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
                    for (AID position : positions) {
                        cfp.addReceiver(position);
                    }
                    cfp.setContent(rating + ";" + age);
                    cfp.setConversationId("recruitment-" + getLocalName());
                    cfp.setReplyWith("cfp" + System.currentTimeMillis());
                    myAgent.send(cfp);

                    mt = MessageTemplate.and(
                            MessageTemplate.MatchConversationId("recruitment-" + getLocalName()),
                            MessageTemplate.MatchInReplyTo(cfp.getReplyWith())
                    );
                    step = 1;
                    break;

                case 1:
                    // Собираем ответы
                    ACLMessage reply = myAgent.receive(mt);
                    if (reply != null) {
                        if (reply.getPerformative() == ACLMessage.PROPOSE) {
                            int offeredSalary = Integer.parseInt(reply.getContent());
                            System.out.println(getLocalName() + ": получено предложение от " +
                                    reply.getSender().getLocalName() + " — оклад " + offeredSalary);
                            if (bestPosition == null || offeredSalary > bestSalary) {
                                bestSalary = offeredSalary;
                                bestPosition = reply.getSender();
                            }
                        } else {
                            System.out.println(getLocalName() + ": отказ от " +
                                    reply.getSender().getLocalName() + " — " + reply.getContent());
                        }
                        repliesCount++;
                        if (repliesCount >= positions.length) {
                            step = 2;
                        }
                    } else {
                        block();
                    }
                    break;

                case 2:
                    // Принимаем лучшее предложение
                    if (bestPosition != null) {
                        ACLMessage accept = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
                        accept.addReceiver(bestPosition);
                        accept.setContent(getLocalName());
                        accept.setConversationId("recruitment-" + getLocalName());
                        accept.setReplyWith("accept" + System.currentTimeMillis());
                        myAgent.send(accept);

                        System.out.println(getLocalName() + ": принимаю предложение от " +
                                bestPosition.getLocalName() + " (оклад " + bestSalary + ")");

                        mt = MessageTemplate.and(
                                MessageTemplate.MatchConversationId("recruitment-" + getLocalName()),
                                MessageTemplate.MatchInReplyTo(accept.getReplyWith())
                        );
                        step = 3;
                    } else {
                        System.out.println(getLocalName() + ": ни одна должность не подходит в этом раунде.");
                        step = 4;
                    }
                    break;

                case 3:
                    // Получаем подтверждение назначения
                    reply = myAgent.receive(mt);
                    if (reply != null) {
                        if (reply.getPerformative() == ACLMessage.INFORM) {
                            hired = true;
                            hiredPosition = bestPosition.getLocalName();
                            hiredSalary = bestSalary;
                            System.out.println("***********************************************");
                            System.out.println(getLocalName() + ": НАЗНАЧЕН на " + hiredPosition +
                                    " с окладом " + hiredSalary + "!");
                            System.out.println("***********************************************");
                        } else {
                            System.out.println(getLocalName() + ": должность " +
                                    bestPosition.getLocalName() + " уже занята, буду искать дальше...");
                        }
                        step = 4;
                    } else {
                        block();
                    }
                    break;
            }
        }

        @Override
        public boolean done() {
            return step == 4;
        }
    }

    @Override
    protected void takeDown() {
        if (hired) {
            System.out.println("Претендент " + applicantNumber + " [" + getLocalName() +
                    "]: назначен на " + hiredPosition + " (оклад " + hiredSalary + ")");
        } else {
            System.out.println("Претендент " + applicantNumber + " [" + getLocalName() +
                    "]: НЕ ПОЛУЧИЛ должность");
        }
    }
}
