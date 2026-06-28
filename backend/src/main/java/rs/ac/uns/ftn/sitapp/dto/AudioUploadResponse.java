package rs.ac.uns.ftn.sitapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AudioUploadResponse {

    @JsonProperty("fileId")
    private String fileId;

    @JsonProperty("durationSeconds")
    private Integer durationSeconds;

}
