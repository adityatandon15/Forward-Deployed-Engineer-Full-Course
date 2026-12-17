package com.example.harness;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HarnessController {

    private final HarnessService harness;

    public HarnessController(HarnessService harness) {

        this.harness = harness;
    }

    @PostMapping("/run")
    public TaskState run(@RequestParam String version,
                         @RequestParam(defaultValue = "normal") String mode) {

        return harness.run(version, mode);
    }

    @GetMapping("/task/{id}")
    public TaskState getTask(@PathVariable String id) {

        return harness.getTask(id);
    }
}
