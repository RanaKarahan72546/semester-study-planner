package pl.vistula.planner;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class TaskService {
    private final TaskRepository repository;

    public TaskService(TaskRepository repository) { this.repository = repository; }
    public static LocalDate today() { return LocalDate.now(ZoneId.of("Europe/Warsaw")); }
    public static boolean overdue(Task task) {
        return task.getStatus() != Task.Status.DONE && task.getDueDate() != null
                && task.getDueDate().isBefore(today());
    }
    public List<Task> list(String query, Task.Status status, Task.Priority priority, Boolean overdueOnly) {
        String text = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        return repository.findAll().stream()
                .filter(task -> status == null || task.getStatus() == status)
                .filter(task -> priority == null || task.getPriority() == priority)
                .filter(task -> !Boolean.TRUE.equals(overdueOnly) || overdue(task))
                .filter(task -> (task.getTitle() + " " + task.getCourse() + " " + task.getNotes())
                        .toLowerCase(Locale.ROOT).contains(text))
                .sorted(Comparator.comparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Task::getId))
                .toList();
    }
    public Task find(long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Task not found"));
    }
    public Task create(TaskInput input) { return repository.save(new Task(input)); }
    public Task update(long id, TaskInput input) {
        Task task = find(id);
        task.update(input);
        return repository.save(task);
    }
    public void delete(long id) { repository.delete(find(id)); }
    public Map<String, Object> summary() {
        List<Task> tasks = repository.findAll();
        long done = tasks.stream().filter(task -> task.getStatus() == Task.Status.DONE).count();
        long late = tasks.stream().filter(TaskService::overdue).count();
        return Map.of("total", tasks.size(), "completed", done, "open", tasks.size() - done,
                "overdue", late, "today", today().toString(), "timeZone", "Europe/Warsaw");
    }
}
