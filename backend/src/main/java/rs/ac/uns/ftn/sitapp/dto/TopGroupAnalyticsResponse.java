package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TopGroupAnalyticsResponse {

    private Long groupId;
    private String name;
    private long messageCount;

}
