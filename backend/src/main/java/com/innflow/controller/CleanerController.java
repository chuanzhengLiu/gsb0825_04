package com.innflow.controller;

import com.innflow.exception.NotFoundException;
import com.innflow.model.Cleaner;
import com.innflow.model.CleaningTask;
import com.innflow.model.TaskStatus;
import com.innflow.repository.CleanerRepository;
import com.innflow.repository.CleaningTaskRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cleaners")
public class CleanerController {

    private final CleanerRepository cleanerRepository;
    private final CleaningTaskRepository taskRepository;

    public CleanerController(CleanerRepository cleanerRepository, CleaningTaskRepository taskRepository) {
        this.cleanerRepository = cleanerRepository;
        this.taskRepository = taskRepository;
    }

    @GetMapping
    public List<Cleaner> list() {
        return cleanerRepository.findAll();
    }

    @PostMapping
    public Cleaner create(@Valid @RequestBody Cleaner cleaner) {
        cleaner.setId(null);
        return cleanerRepository.save(cleaner);
    }

    @PutMapping("/{id}")
    public Cleaner update(@PathVariable Long id, @Valid @RequestBody Cleaner req) {
        Cleaner cleaner = cleanerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("保洁员不存在"));
        cleaner.setName(req.getName());
        cleaner.setPhone(req.getPhone());
        cleaner.setActive(req.isActive());
        return cleanerRepository.save(cleaner);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void delete(@PathVariable Long id) {
        if (!cleanerRepository.existsById(id)) {
            throw new NotFoundException("保洁员不存在");
        }
        List<CleaningTask> tasks = taskRepository.findAll((root, query, cb) ->
                cb.equal(root.get("cleaner").get("id"), id));
        for (CleaningTask task : tasks) {
            task.setCleaner(null);
            if (task.getStatus() == TaskStatus.ASSIGNED) {
                task.setStatus(TaskStatus.PENDING);
            }
        }
        taskRepository.saveAll(tasks);
        cleanerRepository.deleteById(id);
    }
}
