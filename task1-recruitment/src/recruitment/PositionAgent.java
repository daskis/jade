package recruitment;

import jade.core.Agent;
import jade.core.behaviours.*;
import jade.lang.acl.*;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.*;

/**
 * Агент-должность.
 * Регистрируется в DF, принимает заявки от претендентов (CFP),
 * оценивает соответствие и отвечает PROPOSE (с оценкой) или REFUSE.
 * При получении ACCEPT_PROPOSAL назначает претендента на должность.
 *
 * Параметры: номер, требуемый рейтинг, ограничение по возрасту, оклад
 */
public class PositionAgent extends Agent {

    private int positionNumber;
    private int requiredRating;
    private int ageLimit;
    private int salary;
    private boolean filled = false;
    private String assignedApplicant = null;

    @Override
    protected void setup() {
        Object[] args = getArguments();
        if (args == null || args.length < 4) {
            System.out.println("Ошибка: не указаны параметры должности!");
            doDelete();
            return;
        }

        positionNumber = Integer.parseInt(args[0].toString().trim());
        requiredRating = Integer.parseInt(args[1].toString().trim());
        ageLimit = Integer.parseInt(args[2].toString().trim());
        salary = Integer.parseInt(args[3].toString().trim());

        System.out.println("Должность " + positionNumber + " [" + getLocalName() + "] готова. " +
                "Требования: рейтинг>=" + requiredRating + ", возраст<=" + ageLimit + ", оклад=" + salary);

        // Регистрируемся в DF как "hiring"
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("hiring");
        sd.setName("position-" + positionNumber);
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        // Обработка запросов CFP от претендентов
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
                ACLMessage msg = myAgent.receive(mt);
                if (msg != null) {
                    ACLMessage reply = msg.createReply();

                    if (filled) {
                        reply.setPerformative(ACLMessage.REFUSE);
                        reply.setContent("filled");
                        System.out.println(getLocalName() + ": должность уже занята, отказ " + msg.getSender().getLocalName());
                    } else {
                        // Парсим данные претендента: "рейтинг;возраст"
                        String[] parts = msg.getContent().split(";");
                        int applicantRating = Integer.parseInt(parts[0].trim());
                        int applicantAge = Integer.parseInt(parts[1].trim());

                        if (applicantRating >= requiredRating && applicantAge <= ageLimit) {
                            // Претендент подходит — отправляем оценку (оклад)
                            reply.setPerformative(ACLMessage.PROPOSE);
                            reply.setContent(String.valueOf(salary));
                            System.out.println(getLocalName() + ": претендент " + msg.getSender().getLocalName() +
                                    " подходит (рейтинг=" + applicantRating + ", возраст=" + applicantAge +
                                    "), предлагаю оклад " + salary);
                        } else {
                            reply.setPerformative(ACLMessage.REFUSE);
                            String reason = "";
                            if (applicantRating < requiredRating) reason += "рейтинг(" + applicantRating + "<" + requiredRating + ")";
                            if (applicantAge > ageLimit) {
                                if (!reason.isEmpty()) reason += ", ";
                                reason += "возраст(" + applicantAge + ">" + ageLimit + ")";
                            }
                            reply.setContent("not-qualified:" + reason);
                            System.out.println(getLocalName() + ": претендент " + msg.getSender().getLocalName() +
                                    " не подходит — " + reason);
                        }
                    }
                    myAgent.send(reply);
                } else {
                    block();
                }
            }
        });

        // Обработка ACCEPT_PROPOSAL — назначение на должность
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.ACCEPT_PROPOSAL);
                ACLMessage msg = myAgent.receive(mt);
                if (msg != null) {
                    ACLMessage reply = msg.createReply();
                    if (!filled) {
                        filled = true;
                        assignedApplicant = msg.getSender().getLocalName();
                        reply.setPerformative(ACLMessage.INFORM);
                        reply.setContent("hired:" + salary);
                        System.out.println("=== " + getLocalName() + ": претендент " + assignedApplicant +
                                " НАЗНАЧЕН на должность " + positionNumber + " с окладом " + salary + " ===");
                    } else {
                        reply.setPerformative(ACLMessage.FAILURE);
                        reply.setContent("already-filled");
                        System.out.println(getLocalName() + ": должность уже занята " + assignedApplicant +
                                ", отказ " + msg.getSender().getLocalName());
                    }
                    myAgent.send(reply);
                } else {
                    block();
                }
            }
        });
    }

    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        if (filled) {
            System.out.println("Должность " + positionNumber + " [" + getLocalName() + "]: занята претендентом " + assignedApplicant);
        } else {
            System.out.println("Должность " + positionNumber + " [" + getLocalName() + "]: осталась вакантной");
        }
    }
}
