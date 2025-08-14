package tracker.controllers;

import tracker.model.Task;
import java.util.*;

/**
 * Реализация менеджера истории задач на основе двусвязного списка.
 * Поддерживает добавление, удаление и получение истории просмотра задач.
 * 
 * Используется связный список для хранения порядка задач,
 * а также хеш-таблица для быстрого доступа и удаления по id.
 */
public class InMemoryHistoryManager implements HistoryManager {

    /**
     * Вложенный класс — узел двусвязного списка,
     * содержащий задачу и ссылки на соседние узлы.
     */
    private static class Node {
        Task task;
        Node prev;
        Node next;

        Node(Node prev, Task task, Node next) {
            this.prev = prev;
            this.task = task;
            this.next = next;
        }
    }

    // Отображение: id задачи -> узел в двусвязном списке
    private final Map<Integer, Node> nodeMap = new HashMap<>();

    // Голова (первый) узел списка — самая старая задача в истории
    private Node head;

    // Хвост (последний) узел списка — самая свежая задача в истории
    private Node tail;

    /**
     * Добавляет задачу в историю просмотров.
     * Если задача уже есть в истории, то сначала удаляет старую запись,
     * чтобы не допустить дубликатов и обновить порядок.
     * @param task задача для добавления
     */
    @Override
    public void add(Task task) {
        if (task == null) return;

        // Удаляем старую запись, если есть
        remove(task.getId());

        // Добавляем задачу в конец списка (как самую новую)
        linkLast(task);

        // Обновляем отображение id -> узел
        nodeMap.put(task.getId(), tail);
    }

    /**
     * Удаляет задачу из истории по её идентификатору.
     * @param id идентификатор задачи для удаления
     */
    @Override
    public void remove(int id) {
        Node node = nodeMap.remove(id);
        if (node != null) {
            removeNode(node);
        }
    }

    /**
     * Возвращает список задач из истории в порядке просмотра (от старых к новым).
     * @return список задач истории
     */
    @Override
    public List<Task> getHistory() {
        return getTasks();
    }

    // === Приватные методы работы с двусвязным списком ===

    /**
     * Добавляет новую задачу в конец двусвязного списка.
     * @param task задача для добавления
     */
    private void linkLast(Task task) {
        Node newNode = new Node(tail, task, null);
        if (tail != null) {
            tail.next = newNode;
        } else {
            // Если список был пуст, новый узел становится головой
            head = newNode;
        }
        tail = newNode;
    }

    /**
     * Удаляет узел из двусвязного списка,
     * корректируя ссылки соседних узлов.
     * @param node узел для удаления
     */
    private void removeNode(Node node) {
        Node prev = node.prev;
        Node next = node.next;

        if (prev != null) {
            prev.next = next;
        } else {
            // Если удаляемый узел — голова списка, сдвигаем голову
            head = next;
        }

        if (next != null) {
            next.prev = prev;
        } else {
            // Если удаляемый узел — хвост списка, сдвигаем хвост
            tail = prev;
        }
    }

    /**
     * Собирает и возвращает список задач из двусвязного списка,
     * начиная с головы (самой старой задачи) к хвосту (самой новой).
     * @return список задач истории
     */
    private List<Task> getTasks() {
        List<Task> tasks = new ArrayList<>();
        Node current = head;
        while (current != null) {
            tasks.add(current.task);
            current = current.next;
        }
        return tasks;
    }
}
