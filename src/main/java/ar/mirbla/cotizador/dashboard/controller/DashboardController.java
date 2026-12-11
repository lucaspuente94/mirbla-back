package ar.mirbla.cotizador.dashboard.controller;

import ar.mirbla.cotizador.dashboard.dto.DashboardDto;
import ar.mirbla.cotizador.dashboard.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/dashboard")
@PreAuthorize("hasAnyRole('TECNICO', 'COMERCIAL', 'ADMIN')")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardDto dashboard(Principal principal) {
        return dashboardService.paraUsuario(principal.getName());
    }
}
