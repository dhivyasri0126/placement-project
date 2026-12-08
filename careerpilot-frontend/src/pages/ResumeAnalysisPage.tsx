import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/authContextStore';
import { apiClient } from '../api/client';
import { ResumeUpload } from '../components/ResumeUpload';
import {
  FileText,
  Upload,
  Download,
  CheckCircle2,
  AlertTriangle,
  Sparkles,
  User,
  Mail,
  GraduationCap,
  X,
  Loader2,
  RefreshCw,
} from 'lucide-react';

interface LatestResume {
  id: number;
  originalFilename?: string;
  fileName?: string;
  fileSizeBytes?: number;
  fileSize?: number;
  extractedTextStatus?: string;
  analysisStatus?: string;
  extractedTextSnippet?: string;
  createdAt?: string;
}

interface ResumeAnalysisData {
  id: number;
  resumeId: number;
  overallScore: number | null;
  skillsDetected: string[];
  missingCriticalSkills: string[];
  summary: string;
  feedback: string[];
  modelProvider?: string;
  modelName?: string;
  promptVersion?: string;
  status: string;
  updatedAt?: string;
}

interface StudentProfile {
  id: number;
  name: string;
  email: string;
  college?: string;
  department?: string;
  graduationYear?: number;
  targetCompanyName?: string | null;
  targetCompanyRoleName?: string | null;
}

export const ResumeAnalysisPage: React.FC = () => {
  const { user } = useAuth();
  const [resume, setResume] = useState<LatestResume | null>(null);
  const [analysis, setAnalysis] = useState<ResumeAnalysisData | null>(null);
  const [profile, setProfile] = useState<StudentProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [analyzing, setAnalyzing] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [showUploadModal, setShowUploadModal] = useState(false);
  const uploadDialogRef = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const dialog = uploadDialogRef.current;
    if (!dialog) return;
    if (showUploadModal && !dialog.open) {
      dialog.showModal();
    } else if (!showUploadModal && dialog.open) {
      dialog.close();
    }
  }, [showUploadModal]);

  const applyFetchedData = useCallback(async () => {
    const [resRes, profRes] = await Promise.allSettled([
      apiClient.get<LatestResume>('/resumes/latest'),
      apiClient.get<StudentProfile>('/students/me'),
    ]);

    let nextResume: LatestResume | null = null;
    let nextAnalysis: ResumeAnalysisData | null = null;

    if (resRes.status === 'fulfilled') {
      nextResume = resRes.value.data;
      if (nextResume.id) {
        try {
          const analysisRes = await apiClient.get<ResumeAnalysisData>(`/resumes/${nextResume.id}/analysis`);
          nextAnalysis = analysisRes.data;
        } catch {
          nextAnalysis = null;
        }
      }
    }

    return {
      profile: profRes.status === 'fulfilled' ? profRes.value.data : null,
      resume: nextResume,
      analysis: nextAnalysis,
    };
  }, []);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const data = await applyFetchedData();
      if (data.profile) setProfile(data.profile);
      setResume(data.resume);
      setAnalysis(data.analysis);
    } catch {
      setErrorMsg('Failed to load resume data. Please check your connection and try again.');
    } finally {
      setLoading(false);
    }
  }, [applyFetchedData]);

  useEffect(() => {
    let ignore = false;
    applyFetchedData()
      .then((data) => {
        if (!ignore) {
          if (data.profile) setProfile(data.profile);
          setResume(data.resume);
          setAnalysis(data.analysis);
        }
      })
      .catch(() => {
        if (!ignore) {
          setErrorMsg('Failed to load resume data. Please check your connection and try again.');
        }
      })
      .finally(() => {
        if (!ignore) {
          setLoading(false);
        }
      });
    return () => {
      ignore = true;
    };
  }, [applyFetchedData]);

  const handleAnalyze = async () => {
    if (!resume?.id) return;
    setAnalyzing(true);
    setErrorMsg(null);
    try {
      const response = await apiClient.post<ResumeAnalysisData>(`/resumes/${resume.id}/analyze`);
      setAnalysis(response.data);
      setResume((prev) => (prev ? { ...prev, analysisStatus: 'COMPLETED' } : prev));
    } catch (err: unknown) {
      const detail =
        (err as { response?: { data?: { detail?: string; message?: string } } })?.response?.data?.detail ||
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ||
        'AI analysis failed. Ensure the resume has extracted text and the AI provider is configured.';
      setErrorMsg(detail);
      setResume((prev) => (prev ? { ...prev, analysisStatus: 'FAILED' } : prev));
    } finally {
      setAnalyzing(false);
    }
  };

  const handleDownload = async () => {
    if (!resume?.id) return;
    setDownloading(true);
    setErrorMsg(null);
    try {
      const response = await apiClient.get(`/resumes/${resume.id}/download`, {
        responseType: 'blob',
      });
      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', resume.originalFilename || resume.fileName || 'resume.pdf');
      document.body.appendChild(link);
      link.click();
      link.parentNode?.removeChild(link);
      window.URL.revokeObjectURL(url);
    } catch {
      setErrorMsg('Could not download resume file. Please try again.');
    } finally {
      setDownloading(false);
    }
  };

  if (loading) {
    return (
      <div
        role="status"
        style={{
          display: 'flex',
          justifyContent: 'center',
          alignItems: 'center',
          minHeight: '60vh',
          gap: '0.75rem',
          color: 'var(--color-neutral-600, #52525B)',
        }}
      >
        <Loader2 size={22} className="animate-spin" aria-hidden="true" />
        <span>Loading resume analysis...</span>
      </div>
    );
  }

  const displayFilename = resume?.originalFilename || resume?.fileName || 'Uploaded Resume';
  const fileSizeBytes = resume?.fileSizeBytes ?? resume?.fileSize ?? 0;
  const formattedSize = fileSizeBytes > 0 ? `${(fileSizeBytes / 1024).toFixed(1)} KB` : 'Size unavailable';

  return (
    <div className="cp-container" style={{ margin: '1.5rem auto 3.5rem auto', maxWidth: '1100px' }}>
      <header
        style={{
          display: 'flex',
          flexWrap: 'wrap',
          justifyContent: 'space-between',
          alignItems: 'center',
          gap: '1rem',
          marginBottom: '1.5rem',
        }}
      >
        <div>
          <h1 style={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--color-neutral-900, #18181B)', margin: 0 }}>
            Resume Analysis
          </h1>
          <p style={{ fontSize: '0.875rem', color: 'var(--color-neutral-600, #52525B)', margin: '0.25rem 0 0 0' }}>
            Upload your PDF resume, inspect extracted text, and run structured AI evaluation against your target role.
          </p>
        </div>

        <div style={{ display: 'flex', gap: '0.625rem', flexWrap: 'wrap' }}>
          <button
            type="button"
            onClick={() => setShowUploadModal(true)}
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.4rem',
              padding: '0.5rem 0.875rem',
              borderRadius: 'var(--radius-md, 6px)',
              border: '1px solid var(--surface-divider, #E5E7EB)',
              backgroundColor: 'var(--surface-card, #FFFFFF)',
              color: 'var(--color-neutral-800, #27272A)',
              fontSize: '0.875rem',
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            <Upload size={15} aria-hidden="true" />
            {resume ? 'Upload New Version' : 'Upload Resume'}
          </button>

          {resume && (
            <button
              type="button"
              onClick={handleAnalyze}
              disabled={analyzing || resume.extractedTextStatus !== 'COMPLETED'}
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.4rem',
                padding: '0.5rem 1rem',
                borderRadius: 'var(--radius-md, 6px)',
                border: 'none',
                backgroundColor: '#00B2DA',
                color: '#FFFFFF',
                fontSize: '0.875rem',
                fontWeight: 600,
                cursor: analyzing ? 'not-allowed' : 'pointer',
                opacity: analyzing || resume.extractedTextStatus !== 'COMPLETED' ? 0.65 : 1,
              }}
            >
              {analyzing ? <Loader2 size={15} aria-hidden="true" /> : <Sparkles size={15} aria-hidden="true" />}
              {analyzing ? 'Analyzing...' : analysis ? 'Re-run AI Analysis' : 'Run AI Analysis'}
            </button>
          )}
        </div>
      </header>

      {errorMsg && (
        <div
          role="alert"
          style={{
            display: 'flex',
            alignItems: 'flex-start',
            gap: '0.625rem',
            padding: '0.875rem 1rem',
            marginBottom: '1.25rem',
            borderRadius: 'var(--radius-md, 8px)',
            backgroundColor: '#FEF2F2',
            border: '1px solid #FECACA',
            color: '#991B1B',
            fontSize: '0.875rem',
          }}
        >
          <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: '1px' }} aria-hidden="true" />
          <span>{errorMsg}</span>
        </div>
      )}

      {!resume ? (
        <div
          style={{
            backgroundColor: 'var(--surface-card, #FFFFFF)',
            border: '1px solid var(--surface-divider, #E5E7EB)',
            borderRadius: 'var(--radius-lg, 12px)',
            padding: '2.5rem 1.5rem',
            textAlign: 'center',
          }}
        >
          <FileText size={36} color="#00B2DA" style={{ margin: '0 auto 0.75rem auto' }} aria-hidden="true" />
          <h2 style={{ fontSize: '1.125rem', fontWeight: 700, margin: '0 0 0.5rem 0' }}>No resume uploaded yet</h2>
          <p style={{ fontSize: '0.875rem', color: 'var(--color-neutral-600, #52525B)', margin: '0 0 1.25rem 0' }}>
            Upload a PDF resume (max 5 MB) to extract text and generate an AI evaluation.
          </p>
          <button
            type="button"
            onClick={() => setShowUploadModal(true)}
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.4rem',
              padding: '0.55rem 1.1rem',
              borderRadius: 'var(--radius-md, 6px)',
              border: 'none',
              backgroundColor: '#00B2DA',
              color: '#FFFFFF',
              fontSize: '0.875rem',
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            <Upload size={16} aria-hidden="true" />
            Upload PDF Resume
          </button>
        </div>
      ) : (
        <div style={{ display: 'grid', gap: '1.25rem' }}>
          {/* Observed File & Profile Summary */}
          <section
            aria-label="Observed Resume Metadata"
            style={{
              backgroundColor: 'var(--surface-card, #FFFFFF)',
              border: '1px solid var(--surface-divider, #E5E7EB)',
              borderRadius: 'var(--radius-lg, 12px)',
              padding: '1.25rem',
              display: 'flex',
              flexWrap: 'wrap',
              justifyContent: 'space-between',
              alignItems: 'center',
              gap: '1rem',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.875rem' }}>
              <div
                style={{
                  width: '42px',
                  height: '42px',
                  borderRadius: 'var(--radius-md, 8px)',
                  backgroundColor: '#E0F7FA',
                  color: '#00838F',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                <FileText size={20} aria-hidden="true" />
              </div>
              <div>
                <div style={{ fontWeight: 600, fontSize: '0.95rem', color: 'var(--color-neutral-900, #18181B)' }}>
                  {displayFilename}
                </div>
                <div style={{ fontSize: '0.8125rem', color: 'var(--color-neutral-600, #52525B)' }}>
                  {formattedSize} • Text Extraction: <strong>{resume.extractedTextStatus || 'UNKNOWN'}</strong> • Analysis:{' '}
                  <strong>{resume.analysisStatus || 'NOT_ANALYZED'}</strong>
                </div>
              </div>
            </div>

            <button
              type="button"
              onClick={handleDownload}
              disabled={downloading}
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.4rem',
                padding: '0.45rem 0.875rem',
                borderRadius: 'var(--radius-md, 6px)',
                border: '1px solid var(--surface-divider, #E5E7EB)',
                backgroundColor: 'var(--surface-app-bg, #F8FAFC)',
                color: 'var(--color-neutral-800, #27272A)',
                fontSize: '0.8125rem',
                fontWeight: 600,
                cursor: downloading ? 'not-allowed' : 'pointer',
              }}
            >
              <Download size={14} aria-hidden="true" />
              {downloading ? 'Downloading...' : 'Download PDF'}
            </button>
          </section>

          {/* Student Context Card */}
          <section
            aria-label="Student Context"
            style={{
              backgroundColor: 'var(--surface-card, #FFFFFF)',
              border: '1px solid var(--surface-divider, #E5E7EB)',
              borderRadius: 'var(--radius-lg, 12px)',
              padding: '1.25rem',
              display: 'flex',
              flexWrap: 'wrap',
              gap: '1.5rem',
              fontSize: '0.875rem',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
              <User size={15} color="#00B2DA" aria-hidden="true" />
              <span>{profile?.name || user?.name || 'Student'}</span>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
              <Mail size={15} color="#00B2DA" aria-hidden="true" />
              <span>{profile?.email || user?.email}</span>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
              <GraduationCap size={15} color="#00B2DA" aria-hidden="true" />
              <span>
                {profile?.department || 'Department not set'}
                {profile?.graduationYear ? ` (${profile.graduationYear})` : ''}
              </span>
            </div>
            <div>
              Target:{' '}
              <strong>
                {profile?.targetCompanyName
                  ? `${profile.targetCompanyName}${profile.targetCompanyRoleName ? ` — ${profile.targetCompanyRoleName}` : ''}`
                  : 'Not selected'}
              </strong>{' '}
              (<Link to="/profile">Edit</Link>)
            </div>
          </section>

          {/* AI Evaluation Section */}
          <section
            aria-label="AI Resume Evaluation"
            style={{
              backgroundColor: 'var(--surface-card, #FFFFFF)',
              border: '1px solid var(--surface-divider, #E5E7EB)',
              borderRadius: 'var(--radius-lg, 12px)',
              padding: '1.5rem',
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem', flexWrap: 'wrap', gap: '0.5rem' }}>
              <h2 style={{ fontSize: '1.125rem', fontWeight: 700, margin: 0 }}>AI-Generated Evaluation</h2>
              {analysis?.modelProvider && (
                <span style={{ fontSize: '0.75rem', color: 'var(--color-neutral-500, #71717A)' }}>
                  Source: {analysis.modelProvider} ({analysis.modelName}) • {analysis.promptVersion}
                </span>
              )}
            </div>

            {!analysis ? (
              <div
                style={{
                  padding: '1.5rem',
                  borderRadius: 'var(--radius-md, 8px)',
                  backgroundColor: 'var(--surface-app-bg, #F8FAFC)',
                  border: '1px dashed var(--surface-divider, #CBD5E1)',
                  textAlign: 'center',
                }}
              >
                <p style={{ margin: '0 0 0.75rem 0', fontSize: '0.875rem', color: 'var(--color-neutral-700, #3F3F46)' }}>
                  {resume.extractedTextStatus === 'FAILED'
                    ? 'Text extraction failed for this PDF. Please upload a text-selectable PDF resume.'
                    : 'Resume score and AI evaluation are not available yet. Run AI analysis to evaluate this resume.'}
                </p>
                {resume.extractedTextStatus === 'COMPLETED' && (
                  <button
                    type="button"
                    onClick={handleAnalyze}
                    disabled={analyzing}
                    style={{
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: '0.4rem',
                      padding: '0.45rem 0.9rem',
                      borderRadius: 'var(--radius-md, 6px)',
                      border: 'none',
                      backgroundColor: '#00B2DA',
                      color: '#FFFFFF',
                      fontSize: '0.875rem',
                      fontWeight: 600,
                      cursor: analyzing ? 'not-allowed' : 'pointer',
                    }}
                  >
                    <RefreshCw size={14} aria-hidden="true" />
                    {analyzing ? 'Analyzing...' : 'Run AI Analysis'}
                  </button>
                )}
              </div>
            ) : (
              <div style={{ display: 'grid', gap: '1.25rem' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '1.25rem', flexWrap: 'wrap' }}>
                  <div
                    style={{
                      padding: '0.875rem 1.25rem',
                      borderRadius: 'var(--radius-md, 8px)',
                      backgroundColor: '#E0F7FA',
                      color: '#006064',
                    }}
                  >
                    <div style={{ fontSize: '0.75rem', fontWeight: 600, textTransform: 'uppercase' }}>Overall Score</div>
                    <div style={{ fontSize: '1.75rem', fontWeight: 800 }}>
                      {analysis.overallScore !== null ? `${analysis.overallScore}%` : 'Not available yet'}
                    </div>
                  </div>
                  <p style={{ flex: 1, minWidth: '240px', margin: 0, fontSize: '0.9rem', lineHeight: 1.6, color: 'var(--color-neutral-700, #3F3F46)' }}>
                    {analysis.summary}
                  </p>
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: '1rem' }}>
                  <div style={{ padding: '1rem', borderRadius: 'var(--radius-md, 8px)', border: '1px solid var(--surface-divider, #E5E7EB)' }}>
                    <h3 style={{ fontSize: '0.875rem', fontWeight: 700, margin: '0 0 0.625rem 0', display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                      <CheckCircle2 size={15} color="#16A34A" aria-hidden="true" />
                      Observed Skills ({analysis.skillsDetected.length})
                    </h3>
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
                      {analysis.skillsDetected.length > 0 ? (
                        analysis.skillsDetected.map((skill) => (
                          <span
                            key={skill}
                            style={{
                              fontSize: '0.75rem',
                              padding: '0.2rem 0.55rem',
                              borderRadius: '999px',
                              backgroundColor: '#ECFDF5',
                              color: '#065F46',
                              fontWeight: 600,
                            }}
                          >
                            {skill}
                          </span>
                        ))
                      ) : (
                        <span style={{ fontSize: '0.8125rem', color: 'var(--color-neutral-500, #71717A)' }}>None detected</span>
                      )}
                    </div>
                  </div>

                  <div style={{ padding: '1rem', borderRadius: 'var(--radius-md, 8px)', border: '1px solid var(--surface-divider, #E5E7EB)' }}>
                    <h3 style={{ fontSize: '0.875rem', fontWeight: 700, margin: '0 0 0.625rem 0', display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                      <AlertTriangle size={15} color="#D97706" aria-hidden="true" />
                      Missing Critical Skills ({analysis.missingCriticalSkills.length})
                    </h3>
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
                      {analysis.missingCriticalSkills.length > 0 ? (
                        analysis.missingCriticalSkills.map((skill) => (
                          <span
                            key={skill}
                            style={{
                              fontSize: '0.75rem',
                              padding: '0.2rem 0.55rem',
                              borderRadius: '999px',
                              backgroundColor: '#FFFBEB',
                              color: '#92400E',
                              fontWeight: 600,
                            }}
                          >
                            {skill}
                          </span>
                        ))
                      ) : (
                        <span style={{ fontSize: '0.8125rem', color: 'var(--color-neutral-500, #71717A)' }}>No critical gaps flagged</span>
                      )}
                    </div>
                  </div>
                </div>

                <div style={{ padding: '1rem', borderRadius: 'var(--radius-md, 8px)', border: '1px solid var(--surface-divider, #E5E7EB)' }}>
                  <h3 style={{ fontSize: '0.875rem', fontWeight: 700, margin: '0 0 0.5rem 0' }}>Recommended Improvements</h3>
                  <ul style={{ margin: 0, paddingLeft: '1.25rem', fontSize: '0.875rem', color: 'var(--color-neutral-700, #3F3F46)', lineHeight: 1.6 }}>
                    {analysis.feedback.map((item, idx) => (
                      <li key={idx}>{item}</li>
                    ))}
                  </ul>
                </div>
              </div>
            )}
          </section>

          {/* Extracted Text Snippet */}
          {resume.extractedTextSnippet && (
            <section
              aria-label="Extracted Text Preview"
              style={{
                backgroundColor: 'var(--surface-card, #FFFFFF)',
                border: '1px solid var(--surface-divider, #E5E7EB)',
                borderRadius: 'var(--radius-lg, 12px)',
                padding: '1.25rem',
              }}
            >
              <h2 style={{ fontSize: '0.95rem', fontWeight: 700, margin: '0 0 0.5rem 0' }}>
                Observed Extracted Text Preview
              </h2>
              <p style={{ margin: 0, fontSize: '0.8125rem', color: 'var(--color-neutral-600, #52525B)', whiteSpace: 'pre-wrap' }}>
                {resume.extractedTextSnippet}
              </p>
            </section>
          )}
        </div>
      )}

      {/* Upload Modal */}
      <dialog
        ref={uploadDialogRef}
        aria-label="Upload Resume PDF"
        onClose={() => setShowUploadModal(false)}
        style={{
          border: 'none',
          borderRadius: 'var(--radius-lg, 12px)',
          padding: '1.5rem',
          maxWidth: '520px',
          width: '92%',
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
          <h2 style={{ fontSize: '1.1rem', fontWeight: 700, margin: 0 }}>Upload PDF Resume</h2>
          <button
            type="button"
            onClick={() => setShowUploadModal(false)}
            aria-label="Close modal"
            style={{ background: 'transparent', border: 'none', cursor: 'pointer' }}
          >
            <X size={18} />
          </button>
        </div>
        <ResumeUpload
          onUploadSuccess={() => {
            setShowUploadModal(false);
            loadData();
          }}
        />
      </dialog>
    </div>
  );
};
