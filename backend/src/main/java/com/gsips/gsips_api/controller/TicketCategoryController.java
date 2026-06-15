package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.CreateTicketCategoryDTO;
import com.gsips.gsips_api.entity.TicketCategory;
import com.gsips.gsips_api.service.interfaces.TicketCategoryService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ticket-categories")
@CrossOrigin(origins = "http://localhost:4200")
public class TicketCategoryController {

    @Autowired private TicketCategoryService categoryService;

    // POST /api/ticket-categories  (admin)
    @PostMapping
    public ResponseEntity<TicketCategory> create(@RequestBody @Valid CreateTicketCategoryDTO dto) {
        return ResponseEntity.status(201).body(categoryService.create(dto));
    }

    // GET /api/ticket-categories
    @GetMapping
    public ResponseEntity<List<TicketCategory>> getAll() {
        return ResponseEntity.ok(categoryService.getAll());
    }

    // GET /api/ticket-categories/{id}
    @GetMapping("/{id}")
    public ResponseEntity<TicketCategory> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(categoryService.getById(id));
    }
}
