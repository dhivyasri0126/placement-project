package com.careerpilot.resume;

import com.careerpilot.TestcontainersConfiguration;
import com.careerpilot.auth.entity.Role;
import com.careerpilot.auth.entity.User;
import com.careerpilot.auth.repository.RoleRepository;
import com.careerpilot.auth.repository.UserRepository;
import com.careerpilot.resume.entity.Resume;
import com.careerpilot.resume.repository.ResumeRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ResumeSecurityAndStorageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User createStudent(String email) {
        Role studentRole = roleRepository.findByName("STUDENT").orElseThrow();
        return userRepository.save(User.builder()
                .name("Student")
                .email(email)
                .password(passwordEncoder.encode("Password123"))
                .role(studentRole)
                .active(true)
                .build());
    }

    private byte[] createValidPdfBytes(String text) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(text);
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    @Test
    @WithMockUser(username = "spoof@example.com", roles = "STUDENT")
    void uploadSpoofedNonPdf_Returns400() throws Exception {
        createStudent("spoof@example.com");
        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "evil.pdf", "application/pdf", "NOT A REAL PDF".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/resumes").file(fakePdf))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void uploadListDownloadDelete_EnforcesOwnershipAndPersistsChecksum() throws Exception {
        createStudent("owner@example.com");
        createStudent("other@example.com");

        byte[] pdfBytes = createValidPdfBytes("Java Spring Boot PostgreSQL");
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "my_resume.pdf", "application/pdf", pdfBytes
        );

        // 1. Upload as owner
        mockMvc.perform(multipart("/api/v1/resumes").file(validPdf)
                        .with(user("owner@example.com").roles("STUDENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFilename").value("my_resume.pdf"))
                .andExpect(jsonPath("$.extractedTextStatus").value("COMPLETED"));

        Resume saved = resumeRepository.findAll().stream()
                .filter(r -> r.getOriginalFilename().equals("my_resume.pdf"))
                .findFirst()
                .orElseThrow();
        assertThat(saved.getChecksum()).hasSize(64);
        assertThat(saved.getExtractedText()).contains("Java Spring Boot PostgreSQL");

        // 2. List as owner
        mockMvc.perform(get("/api/v1/resumes")
                        .with(user("owner@example.com").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].originalFilename").value("my_resume.pdf"));

        // 3. Download as owner -> originalFilename in Content-Disposition
        mockMvc.perform(get("/api/v1/resumes/" + saved.getId() + "/download")
                        .with(user("owner@example.com").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"my_resume.pdf\""));

        // 4. Other student cannot download or delete -> 403 Forbidden
        mockMvc.perform(get("/api/v1/resumes/" + saved.getId() + "/download")
                        .with(user("other@example.com").roles("STUDENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/resumes/" + saved.getId())
                        .with(user("other@example.com").roles("STUDENT")))
                .andExpect(status().isForbidden());

        // 5. Owner can delete -> 204 No Content
        mockMvc.perform(delete("/api/v1/resumes/" + saved.getId())
                        .with(user("owner@example.com").roles("STUDENT")))
                .andExpect(status().isNoContent());
    }
}
