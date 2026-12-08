package com.careerpilot.resume.service;

import com.careerpilot.ai.dto.ResumeAnalysisAiResult;
import com.careerpilot.ai.service.AiApplicationService;
import com.careerpilot.auth.entity.User;
import com.careerpilot.auth.repository.UserRepository;
import com.careerpilot.company.entity.CompanyRoleSkillRequirement;
import com.careerpilot.resume.dto.ResumeAnalysisDto;
import com.careerpilot.resume.dto.ResumeDto;
import com.careerpilot.resume.entity.Resume;
import com.careerpilot.resume.entity.ResumeAnalysis;
import com.careerpilot.resume.repository.ResumeAnalysisRepository;
import com.careerpilot.resume.repository.ResumeRepository;
import com.careerpilot.shared.exception.ResourceNotFoundException;
import com.careerpilot.student.entity.Student;
import com.careerpilot.student.repository.StudentRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ObjectStoragePort objectStoragePort;
    private final PdfTextExtractorService pdfTextExtractorService;
    private final AiApplicationService aiApplicationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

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

    @Transactional(noRollbackFor = RuntimeException.class)
    public ResumeAnalysisDto analyzeResume(Long userId, Long resumeId) {
        Resume resume = findOwnedResume(userId, resumeId);
        if (!"COMPLETED".equals(resume.getExtractedTextStatus()) || resume.getExtractedText() == null || resume.getExtractedText().isBlank()) {
            throw new IllegalArgumentException("Resume text extraction must be completed before running AI analysis");
        }

        Student student = resume.getStudent();
        String targetCompany = student.getTargetCompany() != null ? student.getTargetCompany().getName() : null;
        String targetRole = student.getTargetCompanyRole() != null ? student.getTargetCompanyRole().getName() : null;
        String requiredSkills = student.getTargetCompanyRole() != null
                ? student.getTargetCompanyRole().getSkillRequirements().stream()
                .map(CompanyRoleSkillRequirement::getSkillName)
                .collect(java.util.stream.Collectors.joining(", "))
                : null;

        resume.setAnalysisStatus("IN_PROGRESS");
        resumeRepository.save(resume);

        try {
            ResumeAnalysisAiResult aiResult = aiApplicationService.analyzeResume(
                    userId,
                    resume.getExtractedText(),
                    targetCompany,
                    targetRole,
                    requiredSkills
            );

            ResumeAnalysis analysis = resumeAnalysisRepository.findByResumeId(resume.getId())
                    .orElseGet(() -> ResumeAnalysis.builder().resume(resume).build());

            analysis.setOverallScore(aiResult.getOverallScore());
            analysis.setSkillsDetected(writeJsonArray(aiResult.getSkillsDetected()));
            analysis.setMissingCriticalSkills(writeJsonArray(aiResult.getMissingCriticalSkills()));
            analysis.setSummary(aiResult.getSummary());
            analysis.setFeedback(writeJsonArray(aiResult.getFeedback()));
            analysis.setModelProvider(aiResult.getProvider());
            analysis.setModelName(aiResult.getModel());
            analysis.setPromptVersion(aiResult.getPromptVersion());
            analysis.setStatus("COMPLETED");
            analysis.setStructuredResult(aiResult.getRawStructuredJson());

            ResumeAnalysis savedAnalysis = resumeAnalysisRepository.save(analysis);
            resume.setAnalysisStatus("COMPLETED");
            resumeRepository.save(resume);

            return mapToAnalysisDto(savedAnalysis);
        } catch (RuntimeException ex) {
            resume.setAnalysisStatus("FAILED");
            resumeRepository.save(resume);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public ResumeAnalysisDto getResumeAnalysis(Long userId, Long resumeId) {
        Resume resume = findOwnedResume(userId, resumeId);
        ResumeAnalysis analysis = resumeAnalysisRepository.findByResumeId(resume.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume analysis not found for resume: " + resumeId));
        return mapToAnalysisDto(analysis);
    }

    private String writeJsonArray(List<String> items) {
        try {
            return objectMapper.writeValueAsString(items != null ? items : List.of());
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> readJsonArray(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of(json);
        }
    }

    private ResumeAnalysisDto mapToAnalysisDto(ResumeAnalysis analysis) {
        return ResumeAnalysisDto.builder()
                .id(analysis.getId())
                .resumeId(analysis.getResume().getId())
                .overallScore(analysis.getOverallScore())
                .skillsDetected(readJsonArray(analysis.getSkillsDetected()))
                .missingCriticalSkills(readJsonArray(analysis.getMissingCriticalSkills()))
                .summary(analysis.getSummary())
                .feedback(readJsonArray(analysis.getFeedback()))
                .modelProvider(analysis.getModelProvider())
                .modelName(analysis.getModelName())
                .promptVersion(analysis.getPromptVersion())
                .status(analysis.getStatus())
                .createdAt(analysis.getCreatedAt())
                .updatedAt(analysis.getUpdatedAt())
                .build();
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
