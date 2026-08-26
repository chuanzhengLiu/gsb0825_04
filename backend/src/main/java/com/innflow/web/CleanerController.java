package com.innflow.web;

import com.innflow.domain.Cleaner;
import com.innflow.repository.CleanerRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cleaners")
public class CleanerController {

    private final CleanerRepository cleanerRepository;

    public CleanerController(CleanerRepository cleanerRepository) {
        this.cleanerRepository = cleanerRepository;
    }

    @GetMapping
    public List<Cleaner> list() {
        return cleanerRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<Cleaner> create(@Valid @RequestBody Cleaner cleaner) {
        cleaner.setId(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(cleanerRepository.save(cleaner));
    }

    @PutMapping("/{id}")
    public Cleaner update(@PathVariable Long id, @Valid @RequestBody Cleaner patch) {
        Cleaner c = cleanerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("保洁员不存在: id=" + id));
        c.setName(patch.getName());
        c.setPhone(patch.getPhone());
        c.setActive(patch.isActive());
        return cleanerRepository.save(c);
    }
}
