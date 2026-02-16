package bookTrading;

import jade.core.Agent;
import jade.core.behaviours.*;
import jade.lang.acl.*;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.*;

import java.util.*;

/**
 * Агент-продавец книг
 * Лабораторная работа №2 - Торговля книгами
 *
 * Агент-продавец ожидает запросы от покупателей и обрабатывает их.
 * Публикует свои сервисы через DF (Directory Facilitator).
 */
public class BookSellerAgent extends Agent {

    // Каталог книг для продажи (название -> цена)
    private Hashtable<String, Integer> catalogue;

    // GUI для управления каталогом
    private BookSellerGui myGui;

    @Override
    protected void setup() {
        // Создаем каталог
        catalogue = new Hashtable<>();

        // Создаем и показываем GUI
        myGui = new BookSellerGui(this);
        myGui.showGui();

        // Регистрируем сервис продажи книг в "желтых страницах"
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("book-selling");
        sd.setName("JADE-book-trading");
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        // Добавляем поведение для обработки запросов на предложение
        addBehaviour(new OfferRequestsServer());

        // Добавляем поведение для обработки заказов на покупку
        addBehaviour(new PurchaseOrdersServer());

        System.out.println("Агент-продавец " + getAID().getName() + " готов.");
    }

    @Override
    protected void takeDown() {
        // Отменяем регистрацию в "желтых страницах"
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        // Закрываем GUI
        if (myGui != null) {
            myGui.dispose();
        }

        System.out.println("Агент-продавец " + getAID().getName() + " завершает работу.");
    }

    /**
     * Вызывается из GUI для добавления книги в каталог
     */
    public void updateCatalogue(final String title, final int price) {
        addBehaviour(new OneShotBehaviour() {
            @Override
            public void action() {
                catalogue.put(title, Integer.valueOf(price));
                System.out.println(getLocalName() + ": добавлена книга '" + title + "' по цене " + price);
            }
        });
    }

    /**
     * Внутренний класс OfferRequestsServer
     * Обрабатывает запросы CFP от покупателей
     */
    private class OfferRequestsServer extends CyclicBehaviour {
        @Override
        public void action() {
            // Шаблон для выбора только CFP сообщений
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
            ACLMessage msg = myAgent.receive(mt);

            if (msg != null) {
                // CFP сообщение получено, обрабатываем его
                String title = msg.getContent();
                ACLMessage reply = msg.createReply();

                Integer price = catalogue.get(title);
                if (price != null) {
                    // Книга есть в каталоге, возвращаем цену
                    reply.setPerformative(ACLMessage.PROPOSE);
                    reply.setContent(String.valueOf(price.intValue()));
                    System.out.println(getLocalName() + ": предлагаю книгу '" + title + "' за " + price);
                } else {
                    // Книги нет в каталоге
                    reply.setPerformative(ACLMessage.REFUSE);
                    reply.setContent("not-available");
                    System.out.println(getLocalName() + ": книга '" + title + "' отсутствует");
                }
                myAgent.send(reply);
            } else {
                block();
            }
        }
    }

    /**
     * Внутренний класс PurchaseOrdersServer
     * Обрабатывает заказы на покупку ACCEPT_PROPOSAL от покупателей
     */
    private class PurchaseOrdersServer extends CyclicBehaviour {
        @Override
        public void action() {
            // Шаблон для выбора только ACCEPT_PROPOSAL сообщений
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.ACCEPT_PROPOSAL);
            ACLMessage msg = myAgent.receive(mt);

            if (msg != null) {
                // Заказ на покупку получен
                String title = msg.getContent();
                ACLMessage reply = msg.createReply();

                Integer price = catalogue.remove(title);
                if (price != null) {
                    // Книга продана
                    reply.setPerformative(ACLMessage.INFORM);
                    System.out.println(getLocalName() + ": книга '" + title + "' продана агенту " +
                                     msg.getSender().getLocalName() + " за " + price);
                } else {
                    // Книга уже продана кому-то другому
                    reply.setPerformative(ACLMessage.FAILURE);
                    reply.setContent("not-available");
                    System.out.println(getLocalName() + ": книга '" + title + "' уже продана");
                }
                myAgent.send(reply);
            } else {
                block();
            }
        }
    }
}
