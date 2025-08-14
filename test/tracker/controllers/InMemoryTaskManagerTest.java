package tracker.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tracker.model.Epic;
import tracker.model.Status;
import tracker.model.Subtask;
import tracker.model.Task;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryTaskManagerTest {

    private TaskManager taskManager;

    @BeforeEach
    void setUp() {
        taskManager = Managers.getDefault();
    }

    @Test
    void shouldAddNewTask() {
        Task task = new Task("Test task", "Test description", Status.NEW);
        int taskId = taskManager.createTask(task);

        Task savedTask = taskManager.getTask(taskId);

        assertNotNull(savedTask, "Задача не найдена.");
        assertEquals(task.getName(), savedTask.getName(), "Названия задач не совпадают.");
        assertEquals(task.getDescription(), savedTask.getDescription(), "Описания задач не совпадают.");
        assertEquals(task.getStatus(), savedTask.getStatus(), "Статусы задач не совпадают.");
    }

    @Test
    void shouldStoreTasksInHistory() {
        Task task = new Task("History task", "Tracked task", Status.NEW);
        int id = taskManager.createTask(task);

        taskManager.getTask(id); // Добавляем задачу в историю

        List<Task> history = taskManager.getHistory();
        assertEquals(1, history.size(), "История должна содержать одну задачу.");
        assertEquals(task.getName(), history.get(0).getName(), "Неверная задача в истории.");
    }

    @Test
    void shouldNotHaveDuplicateTasksInHistory() {
        Task task = new Task("Duplicate test", "Check duplicates", Status.NEW);
        int id = taskManager.createTask(task);

        taskManager.getTask(id);
        taskManager.getTask(id);
        taskManager.getTask(id);

        List<Task> history = taskManager.getHistory();
        assertEquals(1, history.size(), "История не должна содержать дубликатов.");
    }

    @Test
    void shouldRemoveTaskFromHistoryWhenDeleted() {
        Task task = new Task("Delete test", "Delete from history", Status.NEW);
        int id = taskManager.createTask(task);

        taskManager.getTask(id); // Добавить в историю
        taskManager.deleteTask(id); // Удалить задачу

        List<Task> history = taskManager.getHistory();
        assertTrue(history.isEmpty(), "История должна быть пустой после удаления задачи.");
    }

    @Test
    void shouldUpdateEpicAfterSubtaskDeletion() {
        Epic epic = new Epic("Epic test", "Epic for subtask test", Status.NEW);
        int epicId = taskManager.createEpic(epic);

        Subtask subtask = new Subtask("Subtask test", "Subtask description", Status.NEW, epicId);
        int subtaskId = taskManager.createSubtask(subtask);

        Epic savedEpic = taskManager.getEpic(epicId);
        assertTrue(savedEpic.getSubtaskIds().contains(subtaskId), "Эпик должен содержать ID подзадачи.");

        taskManager.deleteSubtask(subtaskId);

        savedEpic = taskManager.getEpic(epicId);
        assertFalse(savedEpic.getSubtaskIds().contains(subtaskId), "Эпик не должен содержать удаленный ID подзадачи.");
    }
}
