package com.example.harness;

import java.util.ArrayList;
import java.util.List;

public class TaskState {

    public String id;
    public String version;
    public String mode;
    public String status = "RUNNING";
    public String tickets = "";
    public String draft = "";
    public String error = "";
    public int attempt = 0;

    // History and task state are separate ideas, even though both live here.
    public List<String> history = new ArrayList<String>();
    public List<String> steps = new ArrayList<String>();

    public TaskState(String id, String version, String mode) {

        this.id = id;
        this.version = version;
        this.mode = mode;
    }
}
