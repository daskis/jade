package B;

import jade.core.Agent;
import jade.core.behaviours.*;
import jade.lang.acl.*;

/**
 * Агент B - принимает сообщения и отвечает на них
 * Лабораторная работа №1 (часть 1) - Ping-Pong
 */
public class BClass extends Agent {

    @Override
    protected void setup() {
        System.out.println("Привет! Агент " + getAID().getName() + " готов.");

        // Добавляем циклическое поведение для приема сообщений и отправки ответов
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                ACLMessage msg = receive();
                if (msg != null) {
                    System.out.println(" – " + myAgent.getLocalName() + " received: " + msg.getContent());

                    // Создаем ответное сообщение
                    ACLMessage reply = msg.createReply();
                    reply.setPerformative(ACLMessage.INFORM);
                    reply.setContent("Pong");
                    send(reply);
                    System.out.println(myAgent.getLocalName() + " отправил 'Pong' агенту " + msg.getSender().getLocalName());
                }
                // Блокируем поведение до появления нового сообщения
                block();
            }
        });
    }

    @Override
    protected void takeDown() {
        System.out.println("Агент " + getAID().getName() + " завершает работу.");
    }
}
