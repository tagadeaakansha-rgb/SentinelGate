package com.apilimit.controller;

import com.apilimit.service.ClientManagementService;
import com.apilimit.service.ClientManagementService.ClientCreateRequest;
import com.apilimit.service.ClientManagementService.ClientSummaryDto;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {

    private final ClientManagementService clientService;

    public ClientController(ClientManagementService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public List<ClientSummaryDto> listClients() {
        return clientService.listClients();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientSummaryDto createClient(@Valid @RequestBody ClientCreateRequest request) {
        return clientService.createClient(request);
    }

    @PutMapping("/{id}")
    public ClientSummaryDto updateClient(@PathVariable Long id, @Valid @RequestBody ClientCreateRequest request) {
        return clientService.updateClient(id, request);
    }

    @PatchMapping("/{id}/status")
    public ClientSummaryDto setStatus(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return clientService.setClientStatus(id, active);
    }

    @PostMapping("/{id}/reset-quota")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetQuota(@PathVariable Long id) {
        clientService.resetClientQuota(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClient(@PathVariable Long id) {
        clientService.deleteClient(id);
    }
}
