package pl.vistula.planner;

import java.time.LocalDate;
import jakarta.persistence.*;

@Entity
@Table(name = "study_tasks")
public class Task {
    public enum Priority { LOW, MEDIUM, HIGH }
    public enum Status { TODO, IN_PROGRESS, DONE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false, length = 100)
    private String course;
    @Column(nullable = false, length = 3000)
    private String notes;
    private LocalDate dueDate;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Priority priority;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Status status;

    protected Task() {}
    public Task(TaskInput input) { update(input); }
    public void update(TaskInput input) {
        title = input.title().strip();
        course = input.course().strip();
        notes = input.notes() == null ? "" : input.notes().strip();
        dueDate = input.dueDate();
        priority = input.priority();
        status = input.status();
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getCourse() { return course; }
    public String getNotes() { return notes; }
    public LocalDate getDueDate() { return dueDate; }
    public Priority getPriority() { return priority; }
    public Status getStatus() { return status; }
}
