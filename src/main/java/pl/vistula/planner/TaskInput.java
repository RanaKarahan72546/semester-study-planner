package pl.vistula.planner;

import java.time.LocalDate;
import jakarta.validation.constraints.*;

public record TaskInput(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 100) String course,
        @Size(max = 3000) String notes,
        LocalDate dueDate,
        @NotNull Task.Priority priority,
        @NotNull Task.Status status) {}
