package pl.vistula.planner;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public class InfoController {
    @GetMapping("/api/info")
    public Map<String, Object> info() {
        return Map.of("applicationName", "Study Planner", "version", "1.0.0",
                "teamStudentIds", List.of("72546", "74062"));
    }
}
