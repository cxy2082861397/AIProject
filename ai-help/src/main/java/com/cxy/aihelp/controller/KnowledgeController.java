package com.cxy.aihelp.controller;

import com.cxy.aihelp.knowledge.KnowledgeFileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/knowledge/files")
public class KnowledgeController {
    private final KnowledgeFileService service;

    public KnowledgeController(KnowledgeFileService service) {
        this.service = service;
    }

    @GetMapping
    public KnowledgeFileService.Page list(@RequestParam(defaultValue = "") String name,
                                          @RequestParam(defaultValue = "1") int page) {
        return service.list(name, page);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeFileService.FileInfo upload(@RequestParam("file") MultipartFile file) {
        return service.upload(file);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }
}
