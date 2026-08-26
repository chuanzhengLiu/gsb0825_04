package com.innflow.web;

import com.innflow.domain.IssueReport;
import com.innflow.service.IssueService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/issues")
public class IssueController {

    private final IssueService issueService;

    public IssueController(IssueService issueService) {
        this.issueService = issueService;
    }

    @GetMapping
    public List<IssueReport> list() {
        return issueService.findAll();
    }

    /** 保洁员拍照上报（multipart：roomId + description + 可选 photo）。 */
    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<IssueReport> report(@RequestParam Long roomId,
                                              @RequestParam(required = false) String reporter,
                                              @RequestParam String description,
                                              @RequestParam(required = false) MultipartFile photo) {
        IssueReport saved = issueService.report(roomId, reporter, description, photo);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/{id}/resolve")
    public IssueReport resolve(@PathVariable Long id) {
        return issueService.resolve(id);
    }
}
