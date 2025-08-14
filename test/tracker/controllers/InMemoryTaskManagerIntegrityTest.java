package tracker.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tracker.model.Epic;
import tracker.model.Subtask;
import tracker.model.Task;
import tracker.model.Status;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryTaskManagerIntegrityTest {

    private TaskManager taskManager;

    @BeforeEach
    void setUp() {
        taskManager = Managers.getDefault();
    }

    @Test
    void deletingSubtaskShouldRemoveIdFromEpic() {
        Epic epic = new Epic("Epic", "desc");
        int epicId = taskManager.createEpic(epic);

        Subtask s = new Subtask("sub", "d", Status.NEW, epicId);
        int subId = taskManager.createSubtask(s);

        List<Subtask> subtasksBefore = taskManager.getEpicSubtasks(epicId);
        assertTrue(subtasksBefore.stream().anyMatch(x -> x.getId() == subId), "Подзадача должна быть в эпике перед удалением");

        taskManager.deleteSubtaskById(subId);

        List<Subtask> subtasksAfter = taskManager.getEpicSubtasks(epicId);
        assertFalse(subtasksAfter.stream().anyMatch(x -> x.getId() == subId), "После удаления id не должен оставаться в эпике");
    }

    @Test
    void deletingEpicShouldRemoveSubtasksAndTheirHistoryEntries() {
        Epic epic = new Epic("Epic2", "desc");
        int epicId = taskManager.createEpic(epic);

        Subtask s1 = new Subtask("s1", "d1", Status.NEW, epicId);
        Subtask s2 = new Subtask("s2", "d2", Status.NEW, epicId);

        int s1Id = taskManager.createSubtask(s1);
        int s2Id = taskManager.createSubtask(s2);

        // Добавим их в историю через get вызовы
        taskManager.getEpic(epicId);
        taskManager.getSubtask(s1Id);
        taskManager.getSubtask(s2Id);

        // Удаляем эпик
        taskManager.deleteEpicById(epicId);

        // убедимся, что эпик и подзадачи удалены из менеджера
        List<Epic> epics = taskManager.getAllEpics();
        assertFalse(epics.stream().anyMatch(e -> e.getId() == epicId), "Эпик должен быть удалён");

        List<Subtask> allSubtasks = taskManager.getAllSubtasks();
        assertFalse(allSubtasks.stream().anyMatch(st -> st.getId() == s1Id || st.getId() == s2Id), "Подзадачи эпика должны быть удалены");

        // и что их нет в истории
        List<Task> history = taskManager.getHistory();
        assertFalse(history.stream().anyMatch(t -> t.getId() == epicId || t.getId() == s1Id || t.getId() == s2Id),
                "Эпик и его подзадачи не должны оставаться в истории после удаления эпика");
    }

    @Test
    void modifyingTaskViaSetterAffectsStoredInstance_currentBehavior() {
        Task task = new Task("Original", "orig", Status.NEW);
        int id = taskManager.createTask(task);

        // Меняем локальный объект через сеттер — т.к. менеджер хранит ссылку, изменения видны внутри менеджера
        task.setName("Changed");
        Task saved = taskManager.getTask(id);
        assertEquals("Changed", saved.getName(), "Менеджер хранит ссылку на объект — изменение через сеттер видно в менеджере");

        // Рекомендация: если такое поведение нежелательно — хранить defensive copy при добавлении/обновлении
    }

    @Test
    void deletingTaskRemovesItFromHistory() {
        Task task = new Task("ToDelete", "desc", Status.NEW);
        int id = taskManager.createTask(task);
        taskManager.getTask(id); // добавили в историю

        taskManager.deleteTaskById(id);

        List<Task> history = taskManager.getHistory();
        assertFalse(history.stream().anyMatch(t -> t.getId() == id), "Удалённая задача не должна присутствовать в истории");
    }
}
