package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.entity.Role;
import com.gsips.gsips_api.service.interfaces.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Roles",
     description = "System roles — read-only for all authenticated users")
@RestController
@RequestMapping("/api/roles")
public class RoleController extends BaseController {

    @Autowired private RoleService roleService;

    @Operation(summary = "Get all roles")
    @GetMapping
    public ResponseEntity<List<Role>> getAll() {
        return ResponseEntity.ok(roleService.getAll());
    }

    @Operation(summary = "Get role by ID")
    @GetMapping("/{id}")
    public ResponseEntity<Role> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(roleService.getById(id));
    }

    @Operation(summary = "Get role by name")
    @GetMapping("/name/{name}")
    public ResponseEntity<Role> getByName(@PathVariable String name) {
        return ResponseEntity.ok(roleService.getByName(name));
    }
}
