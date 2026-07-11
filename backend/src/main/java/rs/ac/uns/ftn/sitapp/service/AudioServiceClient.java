package rs.ac.uns.ftn.sitapp.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

        try {
            return uploadVoiceBytes(
                    audio.getBytes(),
                    audio.getOriginalFilename(),
                    audio.getContentType(),
                    durationSeconds,
                    conversationId,
                    allowedUserIds);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid audio file", ex);
        }
    }

    public AudioUploadResponse uploadVoiceBytes(
            byte[] audioBytes,
            String originalFilename,
            int durationSeconds,
            Long conversationId,
            List<Long> allowedUserIds) {
        return uploadVoiceBytes(
                audioBytes,
                originalFilename,
                "audio/webm",
                durationSeconds,
                conversationId,
                allowedUserIds);
    }

    public AudioUploadResponse uploadVoiceBytes(
            byte[] audioBytes,
            String originalFilename,
            String contentType,
            int durationSeconds,
            Long conversationId,
            List<Long> allowedUserIds) {
        if (audioBytes == null || audioBytes.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Audio file is required");
        }

        HttpHeaders fileHeaders = new HttpHeaders();
        fileHeaders.setContentType(resolveAudioContentType(contentType));

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new HttpEntity<>(toAudioResource(audioBytes, originalFilename), fileHeaders));
        body.add("duration_seconds", String.valueOf(durationSeconds));
        body.add("conversation_id", String.valueOf(conversationId));
        body.add("allowed_user_ids", allowedUserIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(",")));

        return postUpload(body);
    }

    public byte[] downloadAudio(String fileId) {
        try {
            byte[] data = restClient.get()
                    .uri(baseUrl + "/api/audio/" + fileId + "/internal")
                    .header("X-Internal-Secret", internalSecret)
                    .retrieve()
                    .body(byte[].class);

            if (data == null || data.length == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Audio download returned empty data");
            }

            return data;
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Audio download failed", ex);
        }
    }

    public void deleteAudio(String fileId) {
        try {
            performDelete(fileId);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Audio delete failed", ex);
        }
    }

    public void deleteAudioBestEffort(String fileId) {
        try {
            performDelete(fileId);
        } catch (Exception ignored) {
            // Message deletion must not depend on audio service availability.
        }
    }

    private void performDelete(String fileId) {
        if (fileId == null || fileId.isBlank()) {
            return;
        }

        restClient.delete()
                .uri(baseUrl + "/api/audio/" + fileId)
                .header("X-Internal-Secret", internalSecret)
                .retrieve()
                .toBodilessEntity();
    }

    private AudioUploadResponse postUpload(MultiValueMap<String, Object> body) {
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

    private MediaType resolveAudioContentType(String contentType) {
        if (contentType == null || contentType.isBlank() || contentType.equals(MediaType.APPLICATION_OCTET_STREAM_VALUE)) {
            return MediaType.parseMediaType("audio/webm");
        }
        // MediaRecorder often sends "audio/webm;codecs=opus" — strip parameters for the audio service.
        MediaType mediaType = MediaType.parseMediaType(contentType);
        return new MediaType(mediaType.getType(), mediaType.getSubtype());
    }

    private ByteArrayResource toAudioResource(byte[] audioBytes, String originalFilename) {
        return new ByteArrayResource(audioBytes) {
            @Override
            public String getFilename() {
                return originalFilename != null && !originalFilename.isBlank()
                        ? originalFilename
                        : "voice.webm";
            }
        };
    }

}
