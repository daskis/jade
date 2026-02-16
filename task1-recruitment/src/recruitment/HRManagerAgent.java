package recruitment;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.*;
import jade.lang.acl.*;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.*;

/**
 * Агент HR-менеджер.
 * Координирует процесс подбора кадров, периодически проверяет состояние
 * и выводит итоговый отчёт после завершения всех назначений.
 */
public class HRManagerAgent extends Agent {

    @Override
    protected void setup() {
        System.out.println("==============================================");
        System.out.println("HR-менеджер [" + getLocalName() + "] запущен.");
        System.out.println("Начинаю мониторинг процесса подбора кадров...");
        System.out.println("==============================================");
        System.out.println();
        System.out.println("Данные задачи (Вариант 5):");
        System.out.println("------------------------------------------");
        System.out.println("Должности:");
        System.out.println("  1: рейтинг>=850, возраст<=35, оклад=10000");
        System.out.println("  2: рейтинг>=900, возраст<=40, оклад=12000");
        System.out.println("  3: рейтинг>=1000, возраст<=40, оклад=15000");
        System.out.println("  4: рейтинг>=700, возраст<=45, оклад=7500");
        System.out.println("  5: рейтинг>=770, возраст<=50, оклад=8000");
        System.out.println("------------------------------------------");
        System.out.println("Претенденты:");
        System.out.println("  1: рейтинг=800, возраст=33");
        System.out.println("  2: рейтинг=720, возраст=42");
        System.out.println("  3: рейтинг=1100, возраст=38");
        System.out.println("  4: рейтинг=850, возраст=46");
        System.out.println("  5: рейтинг=920, возраст=35");
        System.out.println("  6: рейтинг=800, возраст=44");
        System.out.println("------------------------------------------");
        System.out.println();

        // Периодически проверяем статус (каждые 30 секунд)
        addBehaviour(new TickerBehaviour(this, 30000) {
            private int checkCount = 0;

            @Override
            protected void onTick() {
                checkCount++;
                System.out.println("\n[HR-менеджер] Проверка статуса #" + checkCount + "...");

                // Проверяем количество заполненных должностей
                DFAgentDescription template = new DFAgentDescription();
                ServiceDescription sd = new ServiceDescription();
                sd.setType("hiring");
                template.addServices(sd);

                try {
                    DFAgentDescription[] result = DFService.search(myAgent, template);
                    System.out.println("[HR-менеджер] Должностей зарегистрировано в DF: " + result.length);
                } catch (FIPAException fe) {
                    fe.printStackTrace();
                }
            }
        });
    }

    @Override
    protected void takeDown() {
        System.out.println("\n==============================================");
        System.out.println("HR-менеджер завершает работу.");
        System.out.println("==============================================");
    }
}
