package bookTrading;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.*;
import jade.lang.acl.*;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.*;

/**
 * Агент-покупатель книг
 * Лабораторная работа №2 - Торговля книгами
 *
 * Агент получает название книги для покупки как аргумент командной строки
 * и периодически ищет продавцов, предлагающих эту книгу.
 */
public class BookBuyerAgent extends Agent {

    // Название книги для покупки
    private String targetBookTitle;

    // Список известных агентов-продавцов
    private AID[] sellerAgents;

    @Override
    protected void setup() {
        System.out.println("Агент-покупатель " + getAID().getName() + " готов.");

        // Получаем название книги из аргументов командной строки
        Object[] args = getArguments();
        if (args != null && args.length > 0) {
            targetBookTitle = (String) args[0];
            System.out.println("Пытаюсь купить книгу: " + targetBookTitle);

            // Добавляем TickerBehaviour для периодического поиска продавцов
            addBehaviour(new TickerBehaviour(this, 60000) { // каждые 60 секунд
                @Override
                protected void onTick() {
                    System.out.println(getLocalName() + ": ищу продавцов книги '" + targetBookTitle + "'...");

                    // Обновляем список продавцов через "желтые страницы"
                    DFAgentDescription template = new DFAgentDescription();
                    ServiceDescription sd = new ServiceDescription();
                    sd.setType("book-selling");
                    template.addServices(sd);

                    try {
                        DFAgentDescription[] result = DFService.search(myAgent, template);
                        System.out.println(getLocalName() + ": найдено " + result.length + " продавцов.");

                        sellerAgents = new AID[result.length];
                        for (int i = 0; i < result.length; ++i) {
                            sellerAgents[i] = result[i].getName();
                        }
                    } catch (FIPAException fe) {
                        fe.printStackTrace();
                    }

                    // Добавляем поведение для выполнения запроса
                    if (sellerAgents != null && sellerAgents.length > 0) {
                        myAgent.addBehaviour(new RequestPerformer());
                    }
                }
            });
        } else {
            // Название книги не указано
            System.out.println("Не указано название книги!");
            doDelete();
        }
    }

    @Override
    protected void takeDown() {
        System.out.println("Агент-покупатель " + getAID().getName() + " завершает работу.");
    }

    /**
     * Внутренний класс RequestPerformer
     * Выполняет процесс переговоров с продавцами
     */
    private class RequestPerformer extends Behaviour {

        private AID bestSeller;     // Агент с лучшим предложением
        private int bestPrice;       // Лучшая цена
        private int repliesCnt = 0;  // Счетчик ответов
        private MessageTemplate mt;  // Шаблон для фильтрации сообщений
        private int step = 0;        // Текущий шаг переговоров

        @Override
        public void action() {
            switch (step) {
                case 0:
                    // Отправляем CFP всем продавцам
                    ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
                    for (int i = 0; i < sellerAgents.length; ++i) {
                        cfp.addReceiver(sellerAgents[i]);
                    }
                    cfp.setContent(targetBookTitle);
                    cfp.setConversationId("book-trade");
                    cfp.setReplyWith("cfp" + System.currentTimeMillis());
                    myAgent.send(cfp);

                    // Подготавливаем шаблон для получения ответов
                    mt = MessageTemplate.and(
                        MessageTemplate.MatchConversationId("book-trade"),
                        MessageTemplate.MatchInReplyTo(cfp.getReplyWith())
                    );
                    step = 1;
                    break;

                case 1:
                    // Получаем ответы от продавцов
                    ACLMessage reply = myAgent.receive(mt);
                    if (reply != null) {
                        if (reply.getPerformative() == ACLMessage.PROPOSE) {
                            // Получено предложение
                            int price = Integer.parseInt(reply.getContent());
                            if (bestSeller == null || price < bestPrice) {
                                bestPrice = price;
                                bestSeller = reply.getSender();
                            }
                        }
                        repliesCnt++;
                        if (repliesCnt >= sellerAgents.length) {
                            // Получены ответы от всех продавцов
                            step = 2;
                        }
                    } else {
                        block();
                    }
                    break;

                case 2:
                    // Отправляем заказ лучшему продавцу
                    if (bestSeller != null) {
                        ACLMessage order = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
                        order.addReceiver(bestSeller);
                        order.setContent(targetBookTitle);
                        order.setConversationId("book-trade");
                        order.setReplyWith("order" + System.currentTimeMillis());
                        myAgent.send(order);

                        System.out.println(getLocalName() + ": отправлен заказ агенту " +
                                         bestSeller.getLocalName() + " на книгу '" + targetBookTitle + "'");

                        // Подготавливаем шаблон для получения подтверждения
                        mt = MessageTemplate.and(
                            MessageTemplate.MatchConversationId("book-trade"),
                            MessageTemplate.MatchInReplyTo(order.getReplyWith())
                        );
                        step = 3;
                    } else {
                        System.out.println(getLocalName() + ": книга '" + targetBookTitle + "' не найдена у продавцов.");
                        step = 4;
                    }
                    break;

                case 3:
                    // Получаем подтверждение покупки
                    reply = myAgent.receive(mt);
                    if (reply != null) {
                        if (reply.getPerformative() == ACLMessage.INFORM) {
                            // Покупка совершена успешно
                            System.out.println("===========================================");
                            System.out.println(getLocalName() + ": книга '" + targetBookTitle +
                                             "' успешно куплена!");
                            System.out.println("Цена: " + bestPrice);
                            System.out.println("Продавец: " + bestSeller.getLocalName());
                            System.out.println("===========================================");
                            myAgent.doDelete();
                        } else {
                            // Покупка не удалась (книга уже продана)
                            System.out.println(getLocalName() + ": покупка не удалась - книга уже продана.");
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
            if (step == 2 && bestSeller == null) {
                System.out.println(getLocalName() + ": попытка не удалась. Буду пробовать снова...");
            }
            return ((step == 2 && bestSeller == null) || step == 4);
        }
    }
}
