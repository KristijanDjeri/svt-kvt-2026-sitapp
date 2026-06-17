package rs.ac.uns.ftn.sitapp.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import rs.ac.uns.ftn.sitapp.model.enums.DeliveryStatus;

@Getter
@Setter
public class UpdateMessageStatusRequest {

    @NotNull
    private DeliveryStatus status;

}
