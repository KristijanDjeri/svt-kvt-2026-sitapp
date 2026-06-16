package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;

@Getter
@AllArgsConstructor
public class RegisterResponse {

    private Long id;
    private String username;
    private RegistrationStatus registrationStatus;
    private String message;

}
