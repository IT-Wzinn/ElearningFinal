package vn.edu.demo.springlab.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import vn.edu.demo.springlab.report.ReportJob;
import vn.edu.demo.springlab.report.ReportJobService;
import vn.edu.demo.springlab.report.ReportRequest;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports", description = "Tao bao cao tu dong bang LLM va truy van bat dong bo")
public class ReportController {
    private final ReportJobService reportJobService;

    public ReportController(ReportJobService reportJobService) {
        this.reportJobService = reportJobService;
    }

    @PostMapping
    public ResponseEntity<ReportJob> submit(@RequestBody ReportRequest request) {
        ReportJob job = reportJobService.submit(request.prompt(), request.templateId());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(job.id())
                .toUri();
        return ResponseEntity.accepted().location(location).body(job);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReportJob> get(@PathVariable String id) {
        return reportJobService.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/templates")
    public List<String> templates() {
        return reportJobService.availableTemplates();
    }
}
