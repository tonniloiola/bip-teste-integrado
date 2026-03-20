package com.example.backend.controller;

import com.example.backend.dto.BeneficioDTO;
import com.example.backend.service.BeneficioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/beneficios")
@CrossOrigin(origins = "*")
@Tag(name = "Benefícios", description = "CRUD completo + transferências")
public class BeneficioController {

    private final BeneficioService service;

    public BeneficioController(BeneficioService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar todos os benefícios")
    public ResponseEntity<List<BeneficioDTO.Response>> listAll() {
        return ResponseEntity.ok(
            service.findAll().stream().map(BeneficioService::toResponse).toList()
        );
    }

    @GetMapping("/ativos")
    @Operation(summary = "Listar apenas benefícios ativos")
    public ResponseEntity<List<BeneficioDTO.Response>> listAtivos() {
        return ResponseEntity.ok(
            service.findAtivos().stream().map(BeneficioService::toResponse).toList()
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar benefício por ID")
    public ResponseEntity<BeneficioDTO.Response> getById(@PathVariable Long id) {
        return ResponseEntity.ok(BeneficioService.toResponse(service.findById(id)));
    }

    @PostMapping
    @Operation(summary = "Criar novo benefício")
    public ResponseEntity<BeneficioDTO.Response> create(@Valid @RequestBody BeneficioDTO.CreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(BeneficioService.toResponse(service.create(req)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar benefício")
    public ResponseEntity<BeneficioDTO.Response> update(
            @PathVariable Long id,
            @Valid @RequestBody BeneficioDTO.UpdateRequest req) {
        return ResponseEntity.ok(BeneficioService.toResponse(service.update(id, req)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remover benefício")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/transfer")
    @Operation(summary = "Transferir valor entre benefícios",
               description = "Transfere saldo de um benefício para outro com validação, locking e rollback")
    public ResponseEntity<Void> transfer(@Valid @RequestBody BeneficioDTO.TransferRequest req) {
        service.transfer(req.fromId(), req.toId(), req.amount());
        return ResponseEntity.noContent().build();
    }
}
