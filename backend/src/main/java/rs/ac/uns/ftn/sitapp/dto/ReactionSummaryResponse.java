package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ReactionSummaryResponse {

    private String emoji;
    private long count;
    private boolean reactedByCurrentUser;

}
