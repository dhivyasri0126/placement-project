package com.careerpilot.resume;

import com.careerpilot.TestcontainersConfiguration;
import com.careerpilot.ai.provider.AiCompletionResponse;
import com.careerpilot.ai.provider.AiProviderRouter;
import com.careerpilot.ai.repository.AiRequestLogRepository;
import com.careerpilot.auth.entity.Role;
import com.careerpilot.auth.entity.User;
import com.careerpilot.auth.repository.RoleRepository;
import com.careerpilot.auth.repository.UserRepository;
import com.careerpilot.resume.entity.Resume;
import com.careerpilot.resume.repository.ResumeAnalysisRepository;
import com.careerpilot.resume.repository.ResumeRepository;
import com.careerpilot.student.entity.Student;
import com.careerpilot.student.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ResumeAnalysisIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private ResumeAnalysisRepository resumeAnalysisRepository;

    @Autowired
    private AiRequestLogRepository aiRequestLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private AiProviderRouter aiProviderRouter;

    private Resume createStudentWithResume(String email) {
        Role studentRole = roleRepository.findByName("STUDENT").orElseThrow();
        User user = userRepository.save(User.builder()
                .name("Student")
                .email(email)
                .password(passwordEncoder.encode("Password123"))
                .role(studentRole)
                .active(true)
                .build());
        Student student = studentRepository.save(Student.builder().user(user).build());
        return resumeRepository.save(Resume.builder()
                .student(student)
                .objectKey("test-key-" + email + ".pdf")
                .originalFilename("resume.pdf")
                .contentType("application/pdf")
                .fileSizeBytes(1024L)
                .extractedText("Experienced in Java, Spring Boot, PostgreSQL.")
                .extractedTextStatus("COMPLETED")
                .analysisStatus("NOT_ANALYZED")
                .build());
    }

    @Test
    void analyzeAndGetAnalysis_PersistsStructuredResultAndProvenance_AndEnforcesOwnership() throws Exception {
        Resume resume = createStudentWithResume("analyst@example.com");
        createStudentWithResume("intruder@example.com");

        when(aiProviderRouter.route(any())).thenReturn(AiCompletionResponse.builder()
                .provider("openrouter")
                .model("openai/gpt-4o-mini")
                .content("""
                        {
                          "overallScore": 86,
                          "skillsDetected": ["Java", "Spring Boot", "PostgreSQL"],
                          "missingCriticalSkills": ["System Design Basics"],
                          "summary": "Solid Java backend profile.",
                          "feedback": ["Add system design project details."]
                        }
                        """)
                .promptTokens(120)
                .completionTokens(60)
                .totalTokens(180)
                .latencyMs(350)
                .build());

        mockMvc.perform(post("/api/v1/resumes/" + resume.getId() + "/analyze")
                        .with(user("analyst@example.com").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(86.0))
                .andExpect(jsonPath("$.modelProvider").value("openrouter"))
                .andExpect(jsonPath("$.modelName").value("openai/gpt-4o-mini"))
                .andExpect(jsonPath("$.promptVersion").value("resume-analysis-v1"))
                .andExpect(jsonPath("$.skillsDetected[0]").value("Java"));

        assertThat(resumeAnalysisRepository.findByResumeId(resume.getId())).isPresent();
        assertThat(aiRequestLogRepository.findAll()).isNotEmpty();

        // Owner can fetch analysis
        mockMvc.perform(get("/api/v1/resumes/" + resume.getId() + "/analysis")
                        .with(user("analyst@example.com").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(86.0));

        // Another student is blocked with 403
        mockMvc.perform(get("/api/v1/resumes/" + resume.getId() + "/analysis")
                        .with(user("intruder@example.com").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void analyze_InvalidAiOutput_MarksFailedAndDoesNotPersistAnalysis() throws Exception {
        Resume resume = createStudentWithResume("badai@example.com");

        when(aiProviderRouter.route(any())).thenReturn(AiCompletionResponse.builder()
                .provider("groq")
                .model("llama-3.3-70b-versatile")
                .content("{\"invalid\": true}")
                .latencyMs(100)
                .build());

        mockMvc.perform(post("/api/v1/resumes/" + resume.getId() + "/analyze")
                        .with(user("badai@example.com").roles("STUDENT")))
                .andExpect(status().isInternalServerError());

        Resume updated = resumeRepository.findById(resume.getId()).orElseThrow();
        assertThat(updated.getAnalysisStatus()).isEqualTo("FAILED");
        assertThat(resumeAnalysisRepository.findByResumeId(resume.getId())).isEmpty();
    }
}
