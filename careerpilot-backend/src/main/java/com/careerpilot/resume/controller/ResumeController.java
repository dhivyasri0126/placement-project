package com.careerpilot.resume.controller;

import com.careerpilot.auth.entity.User;
import com.careerpilot.auth.repository.UserRepository;
import com.careerpilot.resume.dto.ResumeAnalysisDto;
import com.careerpilot.resume.dto.ResumeDto;
import com.careerpilot.resume.service.ResumeService;
import com.careerpilot.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;
    private final UserRepository userRepository;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ResumeDto> uploadResume(
            Authentication authentication,
            @RequestParam("file") MultipartFile file) {
        User user = getUserFromAuth(authentication);
        ResumeDto response = resumeService.uploadResume(user.getId(), file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<ResumeDto>> getAllResumes(Authentication authentication) {
        User user = getUserFromAuth(authentication);
        return ResponseEntity.ok(resumeService.getAllResumes(user.getId()));
    }

    @GetMapping("/latest")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ResumeDto> getLatestResume(Authentication authentication) {
        User user = getUserFromAuth(authentication);
        return ResponseEntity.ok(resumeService.getLatestResume(user.getId()));
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Resource> downloadResume(
            Authentication authentication,
            @PathVariable Long id) {
        User user = getUserFromAuth(authentication);
        ResumeService.ResumeDownload download = resumeService.loadResumeForDownload(user.getId(), id);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + download.originalFilename() + "\"")
                .body(download.resource());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Void> deleteResume(
            Authentication authentication,
            @PathVariable Long id) {
        User user = getUserFromAuth(authentication);
        resumeService.deleteResume(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/analyze")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ResumeAnalysisDto> analyzeResume(
            Authentication authentication,
            @PathVariable Long id) {
        User user = getUserFromAuth(authentication);
        return ResponseEntity.ok(resumeService.analyzeResume(user.getId(), id));
    }

    @GetMapping("/{id}/analysis")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ResumeAnalysisDto> getResumeAnalysis(
            Authentication authentication,
            @PathVariable Long id) {
        User user = getUserFromAuth(authentication);
        return ResponseEntity.ok(resumeService.getResumeAnalysis(user.getId(), id));
    }

    private User getUserFromAuth(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
