package com.innflow.controller;

import com.innflow.common.Result;
import com.innflow.entity.ChecklistItem;
import com.innflow.entity.ChecklistTemplate;
import com.innflow.repository.ChecklistItemRepository;
import com.innflow.repository.ChecklistTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/checklist-templates")
@RequiredArgsConstructor
public class ChecklistTemplateController {

    private final ChecklistTemplateRepository templateRepository;
    private final ChecklistItemRepository itemRepository;

    @GetMapping
    public Result<List<ChecklistTemplate>> list() {
        return Result.success(templateRepository.findAll());
    }

    @PostMapping
    public Result<ChecklistTemplate> create(@RequestBody ChecklistTemplate template) {
        template.setId(null);
        return Result.success(templateRepository.save(template));
    }

    @PutMapping("/{id}")
    public Result<ChecklistTemplate> update(@PathVariable Long id, @RequestBody ChecklistTemplate template) {
        template.setId(id);
        return Result.success(templateRepository.save(template));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        templateRepository.deleteById(id);
        return Result.success();
    }

    @GetMapping("/{id}/items")
    public Result<List<ChecklistItem>> items(@PathVariable Long id) {
        return Result.success(itemRepository.findByTemplateIdOrderBySortOrderAsc(id));
    }

    @PostMapping("/{id}/items")
    public Result<ChecklistItem> addItem(@PathVariable Long id, @RequestBody ChecklistItem item) {
        item.setId(null);
        item.setTemplateId(id);
        return Result.success(itemRepository.save(item));
    }

    @PutMapping("/items/{itemId}")
    public Result<ChecklistItem> updateItem(@PathVariable Long itemId, @RequestBody ChecklistItem item) {
        item.setId(itemId);
        return Result.success(itemRepository.save(item));
    }

    @DeleteMapping("/items/{itemId}")
    public Result<Void> deleteItem(@PathVariable Long itemId) {
        itemRepository.deleteById(itemId);
        return Result.success();
    }
}
