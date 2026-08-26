package com.innflow.service;

import com.innflow.common.ApiException;
import com.innflow.entity.ChecklistTemplate;
import com.innflow.repository.ChecklistTemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChecklistService {

    private final ChecklistTemplateRepository templateRepository;

    public ChecklistService(ChecklistTemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    public List<ChecklistTemplate> listTemplates() {
        return templateRepository.findAll();
    }

    @Transactional
    public ChecklistTemplate saveTemplate(ChecklistTemplate template) {
        if (template.getName() == null || template.getName().isBlank()) {
            throw ApiException.badRequest("检查项名称不能为空");
        }
        if (template.getRequired() == null) {
            template.setRequired(true);
        }
        if (template.getActive() == null) {
            template.setActive(true);
        }
        if (template.getSortOrder() == null) {
            template.setSortOrder(0);
        }
        return templateRepository.save(template);
    }

    @Transactional
    public void deleteTemplate(Long id) {
        ChecklistTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("检查项不存在"));
        t.setActive(false);
        templateRepository.save(t);
    }
}
