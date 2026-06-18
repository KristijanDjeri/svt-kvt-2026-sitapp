package rs.ac.uns.ftn.sitapp.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AdminActionResponse;
import rs.ac.uns.ftn.sitapp.dto.PendingRegistrationResponse;
import rs.ac.uns.ftn.sitapp.service.AdminRegistrationService;

@RestController
@RequestMapping("/api/admin/registrations")
@RequiredArgsConstructor
public class AdminRegistrationController {

    private final AdminRegistrationService adminRegistrationService;

    @GetMapping
    public List<PendingRegistrationResponse> getPendingRegistrations() {
        return adminRegistrationService.getPendingRegistrations();
    }

    @PostMapping("/{id}/approve")
    public AdminActionResponse approveRegistration(@PathVariable Long id) {
        return adminRegistrationService.approveRegistration(id);
    }

    @PostMapping("/{id}/reject")
    public AdminActionResponse rejectRegistration(@PathVariable Long id) {
        return adminRegistrationService.rejectRegistration(id);
    }

}
