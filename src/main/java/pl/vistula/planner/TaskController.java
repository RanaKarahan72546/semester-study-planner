package pl.vistula.planner;

import java.net.URI;
import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final TaskService service;

    public TaskController(TaskService service) { this.service = service; }
    @GetMapping
    public List<Task> all(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Task.Status status,
                         @RequestParam(required = false) Task.Priority priority,
                         @RequestParam(required = false) Boolean overdue) {
        return service.list(q, status, priority, overdue);
    }
    @GetMapping("/summary")
    public Map<String, Object> summary() { return service.summary(); }
    @GetMapping("/{id}")
    public Task one(@PathVariable long id) { return service.find(id); }
    @PostMapping
    public ResponseEntity<Task> create(@Valid @RequestBody TaskInput input) {
        Task saved = service.create(input);
        return ResponseEntity.created(URI.create("/api/tasks/" + saved.getId())).body(saved);
    }
    @PutMapping("/{id}")
    public Task update(@PathVariable long id, @Valid @RequestBody TaskInput input) {
        return service.update(id, input);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
