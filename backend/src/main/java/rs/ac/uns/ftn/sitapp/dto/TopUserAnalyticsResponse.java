package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TopUserAnalyticsResponse {

    private Long userId;
    private String username;
    private String firstName;
    private String lastName;
    private long messageCount;

}
