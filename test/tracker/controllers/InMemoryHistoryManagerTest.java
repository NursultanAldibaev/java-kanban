package tracker.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tracker.model.Task;
import tracker.model.Status;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryHistoryManagerTest {

    private HistoryManager historyManager;

    @BeforeEach
    void setUp() {
        historyManager = Managers.getDefaultHistory();
    }

    @Test
    void shouldAddTaskToHistory() {
        Task task = new Task("History Test", "Testing history add", Status.NEW);
        task.setId(1); // обязательно уникальный id для HistoryManager
        historyManager.add(task);

        List<Task> history = historyManager.getHistory();

        assertNotNull(history, "История не должна быть null.");
        assertEquals(1, history.size(), "История должна содержать одну задачу.");
        assertEquals(task.getName(), history.get(0).getName(), "Неверная задача в истории.");
    }

    @Test
    void shouldNotContainDuplicates_and_moveToEndOnReAdd() {
        Task t1 = new Task("T1", "d1", Status.NEW);
        Task t2 = new Task("T2", "d2", Status.NEW);

        t1.setId(1);
        t2.setId(2);

        historyManager.add(t1);
        historyManager.add(t2);
        // повторный просмотр t1 — должен удалить старую позицию и поставить t1 в конец
        historyManager.add(t1);

        List<Task> history = historyManager.getHistory();
        assertEquals(2, history.size(), "Не должно быть дубликатов в истории.");
        assertEquals(2, history.get(0).getId(), "Первым должен быть t2.");
        assertEquals(1, history.get(1).getId(), "Последним должен быть t1 (последний просмотр).");
    }

    @Test
    void removeShouldDeleteFromHistory() {
        Task t1 = new Task("T1", "d1", Status.NEW);
        Task t2 = new Task("T2", "d2", Status.NEW);

        t1.setId(1);
        t2.setId(2);

        historyManager.add(t1);
        historyManager.add(t2);

        historyManager.remove(1); // удаляем t1

        List<Task> history = historyManager.getHistory();
        assertEquals(1, history.size());
        assertEquals(2, history.get(0).getId());
    }

    @Test
    void orderShouldBePreservedForManyElements() {
        // создаём 20 задач, добавляем их в порядке 1..20
        for (int i = 1; i <= 20; i++) {
            Task t = new Task("Task " + i, "desc", Status.NEW);
            t.setId(i);
            historyManager.add(t);
        }

        List<Task> history = historyManager.getHistory();
        assertEquals(20, history.size());
        assertEquals(1, history.get(0).getId());
        assertEquals(20, history.get(19).getId());

        // доступ к задаче 5 — должен переместить её в конец
        Task task5 = new Task("Task 5", "desc", Status.NEW);
        task5.setId(5);
        historyManager.add(task5);

        List<Task> historyAfter = historyManager.getHistory();
        assertEquals(20, historyAfter.size());
        assertEquals(2, historyAfter.get(0).getId(), "Теперь первым должен быть id=2 (1 был перемещён).");
        assertEquals(5, historyAfter.get(19).getId(), "Последним должен быть id=5 (последний просмотр).");
    }
}
