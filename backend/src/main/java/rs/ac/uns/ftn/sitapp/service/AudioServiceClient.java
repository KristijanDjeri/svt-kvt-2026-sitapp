package rs.ac.uns.ftn.sitapp.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AudioUploadResponse;

@Service
@RequiredArgsConstructor
public class AudioServiceClient {

    private final RestClient restClient;

    @Value("${sitapp.audio-service.base-url}")
    private String baseUrl;

    @Value("${sitapp.audio-service.internal-secret}")
    private String internalSecret;

    public AudioUploadResponse uploadVoiceMessage(
            MultipartFile audio,
            int durationSeconds,
            Long conversationId,
            List<Long> allowedUserIds) {
        if (audio == null || audio.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Audio file is required");
        }

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", toAudioResource(audio));
        body.add("duration_seconds", durationSeconds);
        body.add("conversation_id", conversationId);
        body.add("allowed_user_ids", allowedUserIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(",")));

        try {
            AudioUploadResponse response = restClient.post()
                    .uri(baseUrl + "/api/audio/upload")
                    .header("X-Internal-Secret", internalSecret)
                    .body(body)
                    .retrieve()
                    .body(AudioUploadResponse.class);

            if (response == null || response.getFileId() == null || response.getFileId().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Audio service returned invalid response");
            }

            return response;
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Audio upload failed", ex);
        }
    }

    private ByteArrayResource toAudioResource(MultipartFile audio) {
        try {
            return new ByteArrayResource(audio.getBytes()) {
                @Override
                public String getFilename() {
                    String originalFilename = audio.getOriginalFilename();
                    return originalFilename != null && !originalFilename.isBlank()
                            ? originalFilename
                            : "voice.webm";
                }
            };
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid audio file", ex);
        }
    }

}
