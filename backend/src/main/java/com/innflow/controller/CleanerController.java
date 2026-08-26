package com.innflow.controller;

import com.innflow.common.Result;
import com.innflow.entity.Cleaner;
import com.innflow.repository.CleanerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cleaners")
@RequiredArgsConstructor
public class CleanerController {

    private final CleanerRepository cleanerRepository;

    @GetMapping
    public Result<List<Cleaner>> list() {
        return Result.success(cleanerRepository.findAll());
    }

    @PostMapping
    public Result<Cleaner> create(@RequestBody Cleaner cleaner) {
        cleaner.setId(null);
        return Result.success(cleanerRepository.save(cleaner));
    }

    @PutMapping("/{id}")
    public Result<Cleaner> update(@PathVariable Long id, @RequestBody Cleaner cleaner) {
        cleaner.setId(id);
        return Result.success(cleanerRepository.save(cleaner));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        cleanerRepository.deleteById(id);
        return Result.success();
    }
}
