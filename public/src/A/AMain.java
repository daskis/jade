package A;

import jade.core.Agent;
import jade.core.AID;
import jade.domain.AMSService;
import jade.domain.FIPAAgentManagement.*;
import jade.core.behaviours.*;
import jade.lang.acl.*;

/**
 * Агент A - отправляет сообщения всем агентам и обрабатывает ответы
 * Лабораторная работа №1 (часть 1) - Ping-Pong
 */
public class AMain extends Agent {

    @Override
    protected void setup() {
        System.out.println("Привет! Агент " + getAID().getName() + " готов.");

        // Добавляем циклическое поведение для приема сообщений
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                ACLMessage msg = receive();
                if (msg != null) {
                    System.out.println(" – " + myAgent.getLocalName() + " received: " + msg.getContent());
                }
                // Блокируем поведение, пока в очереди сообщений не появится хотя бы одно сообщение
                block();
            }
        });

        // Отправляем сообщения всем агентам на платформе
        addBehaviour(new OneShotBehaviour(this) {
            @Override
            public void action() {
                AMSAgentDescription[] agents = null;
                try {
                    SearchConstraints c = new SearchConstraints();
                    c.setMaxResults(Long.valueOf(-1));
                    agents = AMSService.search(myAgent, new AMSAgentDescription(), c);
                } catch (Exception e) {
                    System.out.println("Problem searching AMS: " + e);
                    e.printStackTrace();
                    return;
                }

                // Отправляем сообщение каждому найденному агенту
                for (int i = 0; i < agents.length; i++) {
                    AID agentID = agents[i].getName();
                    // Не отправляем сообщение самому себе и системным агентам
                    if (!agentID.equals(myAgent.getAID()) &&
                        !agentID.getLocalName().equals("ams") &&
                        !agentID.getLocalName().equals("df")) {

                        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
                        msg.addReceiver(agentID);
                        msg.setLanguage("English");
                        msg.setContent("Ping");
                        send(msg);
                        System.out.println(myAgent.getLocalName() + " отправил 'Ping' агенту " + agentID.getLocalName());
                    }
                }
            }
        });
    }

    @Override
    protected void takeDown() {
        System.out.println("Агент " + getAID().getName() + " завершает работу.");
    }
}
