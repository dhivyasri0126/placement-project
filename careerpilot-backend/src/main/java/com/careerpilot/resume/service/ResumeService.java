package com.careerpilot.resume.service;

import com.careerpilot.auth.entity.User;
import com.careerpilot.auth.repository.UserRepository;
import com.careerpilot.resume.dto.ResumeDto;
import com.careerpilot.resume.entity.Resume;
import com.careerpilot.resume.repository.ResumeRepository;
import com.careerpilot.shared.exception.ResourceNotFoundException;
import com.careerpilot.student.entity.Student;
import com.careerpilot.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final byte[] PDF_MAGIC_BYTES = new byte[]{'%', 'P', 'D', 'F', '-'};

    private final ResumeRepository resumeRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ObjectStoragePort objectStoragePort;
    private final PdfTextExtractorService pdfTextExtractorService;

    public record ResumeDownload(Resource resource, String originalFilename) {}

    @Transactional
    public ResumeDto uploadResume(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.equalsIgnoreCase("application/pdf")) {
            throw new IllegalArgumentException("Only PDF resume files are accepted. Provided type: " + contentType);
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Resume file size exceeds maximum limit of 5MB");
        }

        validatePdfMagicBytes(file);
        String checksum = computeSha256(file);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        Student student = studentRepository.findByUserId(userId)
                .orElseGet(() -> studentRepository.save(Student.builder().user(user).build()));

        String objectKey = objectStoragePort.storeFile(file);

        String extractedText = "";
        String extractedStatus = "COMPLETED";
        try {
            extractedText = pdfTextExtractorService.extractTextFromPdf(file.getInputStream());
        } catch (Exception e) {
            log.error("Text extraction failed for file {}", objectKey, e);
            extractedStatus = "FAILED";
        }

        String safeFilename = sanitizeFilename(file.getOriginalFilename());

        Resume resume = Resume.builder()
                .student(student)
                .objectKey(objectKey)
                .originalFilename(safeFilename)
                .contentType(contentType)
                .fileSizeBytes(file.getSize())
                .checksum(checksum)
                .extractedText(extractedText)
                .extractedTextStatus(extractedStatus)
                .analysisStatus("NOT_ANALYZED")
                .build();

        Resume saved = resumeRepository.save(resume);
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ResumeDto> getAllResumes(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for user: " + userId));

        return resumeRepository.findByStudentIdOrderByCreatedAtDesc(student.getId())
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeDto getLatestResume(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for user: " + userId));

        Resume resume = resumeRepository.findFirstByStudentIdOrderByCreatedAtDesc(student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No uploaded resume found for student"));

        return mapToDto(resume);
    }

    @Transactional(readOnly = true)
    public Resource loadResumeAsResource(Long userId, Long resumeId) {
        return loadResumeForDownload(userId, resumeId).resource();
    }

    @Transactional(readOnly = true)
    public ResumeDownload loadResumeForDownload(Long userId, Long resumeId) {
        Resume resume = findOwnedResume(userId, resumeId);
        Resource resource = objectStoragePort.loadAsResource(resume.getObjectKey());
        return new ResumeDownload(resource, resume.getOriginalFilename());
    }

    @Transactional
    public void deleteResume(Long userId, Long resumeId) {
        Resume resume = findOwnedResume(userId, resumeId);
        String objectKey = resume.getObjectKey();
        resumeRepository.delete(resume);
        objectStoragePort.deleteFile(objectKey);
    }

    private Resume findOwnedResume(Long userId, Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        if (!resume.getStudent().getUser().getId().equals(userId)) {
            throw new SecurityException("Unauthorized access to resume file");
        }
        return resume;
    }

    private void validatePdfMagicBytes(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[PDF_MAGIC_BYTES.length];
            int read = is.read(header);
            if (read < PDF_MAGIC_BYTES.length) {
                throw new IllegalArgumentException("Uploaded file is not a valid PDF");
            }
            for (int i = 0; i < PDF_MAGIC_BYTES.length; i++) {
                if (header[i] != PDF_MAGIC_BYTES[i]) {
                    throw new IllegalArgumentException("Uploaded file is not a valid PDF (invalid header)");
                }
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read uploaded file", e);
        }
    }

    private String computeSha256(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException | IOException e) {
            throw new IllegalStateException("Failed to compute file checksum", e);
        }
    }

    private String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "resume.pdf";
        }
        return originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private ResumeDto mapToDto(Resume resume) {
        String snippet = resume.getExtractedText();
        if (snippet != null && snippet.length() > 200) {
            snippet = snippet.substring(0, 200) + "...";
        }

        return ResumeDto.builder()
                .id(resume.getId())
                .studentId(resume.getStudent().getId())
                .objectKey(resume.getObjectKey())
                .originalFilename(resume.getOriginalFilename())
                .contentType(resume.getContentType())
                .fileSizeBytes(resume.getFileSizeBytes())
                .extractedTextStatus(resume.getExtractedTextStatus())
                .analysisStatus(resume.getAnalysisStatus())
                .extractedTextSnippet(snippet)
                .createdAt(resume.getCreatedAt())
                .build();
    }
}
