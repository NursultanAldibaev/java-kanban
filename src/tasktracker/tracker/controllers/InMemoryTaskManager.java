package tracker.controllers;

import tracker.model.*;

import java.util.*;

/**
 * In-memory реализация TaskManager.
 * Управляет задачами, эпиками и подзадачами в памяти.
 * Обеспечивает создание, обновление, удаление и получение задач,
 * а также ведёт историю просмотра через HistoryManager.
 */
public class InMemoryTaskManager implements TaskManager {

    // Хранилище обычных задач: id -> Task
    private final Map<Integer, Task> tasks = new HashMap<>();
    
    // Хранилище эпиков: id -> Epic
    private final Map<Integer, Epic> epics = new HashMap<>();
    
    // Хранилище подзадач: id -> Subtask
    private final Map<Integer, Subtask> subtasks = new HashMap<>();
    
    // Менеджер истории просмотра задач
    private final HistoryManager historyManager = Managers.getDefaultHistory();

    // Счётчик для генерации уникальных идентификаторов задач
    private int nextId = 1;

    /**
     * Генерирует следующий уникальный id задачи.
     * @return уникальный идентификатор
     */
    private int generateId() {
        return nextId++;
    }

    // === Создание задач ===
    @Override
    public int createTask(Task task) {
        int id = generateId();
        task.setId(id);
        tasks.put(id, task);
        return id;
    }

    @Override
    public int createEpic(Epic epic) {
        int id = generateId();
        epic.setId(id);
        epics.put(id, epic);
        // Для нового эпика без подзадач статус — NEW
        updateEpicStatus(epic);
        return id;
    }

    @Override
    public int createSubtask(Subtask subtask) {
        int id = generateId();
        subtask.setId(id);
        subtasks.put(id, subtask);

        // Связываем подзадачу с эпиком
        Epic epic = epics.get(subtask.getEpicId());
        if (epic != null) {
            epic.addSubtaskId(id);
            updateEpicStatus(epic);
        }
        return id;
    }

    // === Обновление задач ===
    @Override
    public void updateTask(Task task) {
        if (tasks.containsKey(task.getId())) {
            tasks.put(task.getId(), task);
        }
    }

    @Override
    public void updateEpic(Epic epic) {
        if (epics.containsKey(epic.getId())) {
            Epic saved = epics.get(epic.getId());
            List<Integer> savedSubIds = saved.getSubtaskIds();

            // Обновляем эпик
            epics.put(epic.getId(), epic);

            // Если у нового эпика нет подзадач, восстанавливаем старые связи
            if (epic.getSubtaskIds().isEmpty() && !savedSubIds.isEmpty()) {
                epic.getSubtaskIds().addAll(savedSubIds);
            }
            updateEpicStatus(epic);
        }
    }

    @Override
    public void updateSubtask(Subtask subtask) {
        if (subtasks.containsKey(subtask.getId())) {
            subtasks.put(subtask.getId(), subtask);
            Epic epic = epics.get(subtask.getEpicId());
            if (epic != null) {
                updateEpicStatus(epic);
            }
        }
    }

    // === Удаление задач по id ===
    @Override
    public void deleteTaskById(int id) {
        tasks.remove(id);
        historyManager.remove(id);
    }

    @Override
    public void deleteEpicById(int id) {
        Epic epic = epics.remove(id);
        if (epic != null) {
            // Удаляем все подзадачи эпика
            for (Integer subId : new ArrayList<>(epic.getSubtaskIds())) {
                subtasks.remove(subId);
                historyManager.remove(subId);
            }
            historyManager.remove(id);
        }
    }

    @Override
    public void deleteSubtaskById(int id) {
        Subtask sub = subtasks.remove(id);
        if (sub != null) {
            Epic epic = epics.get(sub.getEpicId());
            if (epic != null) {
                epic.getSubtaskIds().remove((Integer) id);
                updateEpicStatus(epic);
            }
            historyManager.remove(id);
        }
    }

    // === Удаление всех задач ===
    @Override
    public void deleteTasks() {
        // Удаляем задачи из истории и очищаем хранилище
        for (Integer id : new ArrayList<>(tasks.keySet())) {
            historyManager.remove(id);
        }
        tasks.clear();
    }

    @Override
    public void deleteSubtasks() {
        for (Integer id : new ArrayList<>(subtasks.keySet())) {
            historyManager.remove(id);
        }
        // Очищаем связи в эпиках, т.к. подзадачи удалены
        for (Epic epic : epics.values()) {
            epic.clearSubtasks();
            updateEpicStatus(epic);
        }
        subtasks.clear();
    }

    @Override
    public void deleteEpics() {
        // Удаляем эпики и связанные подзадачи из истории и памяти
        for (Integer id : new ArrayList<>(epics.keySet())) {
            historyManager.remove(id);
        }
        for (Integer id : new ArrayList<>(subtasks.keySet())) {
            historyManager.remove(id);
        }
        epics.clear();
        subtasks.clear();
    }

    // === Получение списков задач ===
    @Override
    public List<Task> getAllTasks() {
        return new ArrayList<>(tasks.values());
    }

    @Override
    public List<Epic> getAllEpics() {
        return new ArrayList<>(epics.values());
    }

    @Override
    public List<Subtask> getAllSubtasks() {
        return new ArrayList<>(subtasks.values());
    }

    // === Получение задачи по id с добавлением в историю ===
    @Override
    public Task getTask(int id) {
        Task task = tasks.get(id);
        if (task != null) {
            historyManager.add(task);
        }
        return task;
    }

    @Override
    public Epic getEpic(int id) {
        Epic epic = epics.get(id);
        if (epic != null) {
            historyManager.add(epic);
        }
        return epic;
    }

    @Override
    public Subtask getSubtask(int id) {
        Subtask subtask = subtasks.get(id);
        if (subtask != null) {
            historyManager.add(subtask);
        }
        return subtask;
    }

    // Получение всех подзадач эпика
    @Override
    public List<Subtask> getEpicSubtasks(int epicId) {
        Epic epic = epics.get(epicId);
        List<Subtask> result = new ArrayList<>();
        if (epic != null) {
            for (Integer subId : epic.getSubtaskIds()) {
                Subtask s = subtasks.get(subId);
                if (s != null) result.add(s);
            }
        }
        return result;
    }

    // Получение истории просмотров задач
    @Override
    public List<Task> getHistory() {
        return historyManager.getHistory();
    }

    /**
     * Обновляет статус эпика в зависимости от статусов его подзадач:
     * - если подзадач нет — NEW
     * - если все DONE — DONE
     * - если все NEW — NEW
     * - иначе IN_PROGRESS
     * @param epic эпик для обновления статуса
     */
    private void updateEpicStatus(Epic epic) {
        List<Integer> subIds = epic.getSubtaskIds();
        if (subIds.isEmpty()) {
            epic.setStatus(Status.NEW);
            return;
        }

        int newCount = 0;
        int doneCount = 0;
        int total = 0;

        for (Integer id : subIds) {
            Subtask s = subtasks.get(id);
            if (s == null) continue;
            total++;
            if (s.getStatus() == Status.NEW) newCount++;
            else if (s.getStatus() == Status.DONE) doneCount++;
        }

        if (total == 0) {
            epic.setStatus(Status.NEW);
            return;
        }

        if (doneCount == total) {
            epic.setStatus(Status.DONE);
        } else if (newCount == total) {
            epic.setStatus(Status.NEW);
        } else {
            epic.setStatus(Status.IN_PROGRESS);
        }
    }
}
